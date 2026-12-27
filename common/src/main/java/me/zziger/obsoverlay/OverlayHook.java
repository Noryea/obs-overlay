package me.zziger.obsoverlay;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sun.jna.Function;
import com.sun.jna.Native;
import com.sun.jna.Platform;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.PointerByReference;
import me.zziger.obsoverlay.error.OverlayHookException;
import me.zziger.obsoverlay.modules.Kernel32;
import me.zziger.obsoverlay.modules.MinHook;
import org.lwjgl.opengl.WGL;

import java.io.IOException;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

public final class OverlayHook {
    private static final Dispatcher DISPATCHER = new Dispatcher();
    // JNA holds callbacks weakly. The trampoline and its callback must outlive all renderers.
    private static final MinHook.wglSwapBuffers CALLBACK = OverlayHook::onSwap;
    private static volatile MinHook.wglSwapBuffers original;
    private static MinHook library;
    private static boolean installed;

    private OverlayHook() {}

    @FunctionalInterface
    public interface Handler {
        void run();
    }

    public static void subscribe(Handler handler) {
        DISPATCHER.handlers.addIfAbsent(Objects.requireNonNull(handler));
    }

    public static void unsubscribe(Handler handler) {
        DISPATCHER.handlers.remove(handler);
    }

    public static synchronized MinHook getMinHook() {
        if (library != null) return library;
        if (!Platform.isWindows() || !Platform.isIntel()) {
            throw new OverlayHookException("OBS Overlay requires x86 or x64 Windows");
        }
        String file = Platform.is64Bit() ? "/lib/MinHook.x64.dll" : "/lib/MinHook.x86.dll";
        try {
            var dll = Native.extractFromResourcePath(file, OverlayHook.class.getClassLoader());
            if (dll == null) throw new OverlayHookException("JNA library extraction is disabled");
            library = Native.load(dll.getAbsolutePath(), MinHook.class);
            return library;
        } catch (IOException e) {
            throw new OverlayHookException("Unable to extract " + file, e);
        }
    }

    public static synchronized void init() {
        if (installed) return;
        MinHook library = getMinHook();
        Pointer module = Kernel32.INSTANCE.GetModuleHandleA("opengl32.dll");
        if (module == null) throw new OverlayHookException("OpenGL is not loaded");
        Pointer proc = Kernel32.INSTANCE.GetProcAddress(module, "wglSwapBuffers");
        if (proc == null) throw new OverlayHookException("wglSwapBuffers is unavailable");

        int status = library.MH_Initialize();
        if (status != MinHook.MH_ERROR_ALREADY_INITIALIZED) check("MH_Initialize", status);

        PointerByReference reference = new PointerByReference();
        check("MH_CreateHook", library.MH_CreateHook(proc, CALLBACK, reference));
        try {
            Pointer trampoline = reference.getValue();
            if (trampoline == null) throw new OverlayHookException("Missing original wglSwapBuffers");
            Function swap = Function.getFunction(trampoline, Function.ALT_CONVENTION);
            // A callback can arrive as soon as the hook is enabled.
            original = dc -> swap.invokeInt(new Object[]{dc}) != 0;
            check("MH_EnableHook", library.MH_EnableHook(proc));
            installed = true;
        } finally {
            if (!installed) {
                int removal = library.MH_RemoveHook(proc);
                if (removal != MinHook.MH_OK) OBSOverlay.LOGGER.warn("MH_RemoveHook failed ({})", removal);
            }
        }
    }

    private static void check(String name, int status) {
        if (status != MinHook.MH_OK) throw new OverlayHookException(name + " failed (" + status + ")");
    }

    private static boolean onSwap(Pointer dc) {
        boolean draw = false;
        try {
            draw = dc != null && RenderSystem.isOnRenderThread() && Pointer.nativeValue(dc) == WGL.wglGetCurrentDC();
        } catch (Throwable failure) {
            DISPATCHER.logOnce(failure);
        }
        try {
            return draw ? DISPATCHER.swap(dc, original) : original.callback(dc);
        } catch (Throwable failure) {
            DISPATCHER.logOnce(failure);
            return false;
        }
    }

    static final class Dispatcher {
        final CopyOnWriteArrayList<Handler> handlers = new CopyOnWriteArrayList<>();
        private final ThreadLocal<Boolean> active = ThreadLocal.withInitial(() -> false);
        private final AtomicBoolean logged = new AtomicBoolean();

        boolean swap(Pointer dc, MinHook.wglSwapBuffers swap) {
            if (active.get() || handlers.isEmpty()) return swap.callback(dc);
            active.set(true);
            try {
                for (Handler handler : handlers) {
                    try {
                        handler.run();
                    } catch (Throwable failure) {
                        logOnce(failure);
                    }
                }
                // Even an empty, invalidated or failed overlay must advance the game's swap.
                return swap.callback(dc);
            } finally {
                active.set(false);
            }
        }

        private void logOnce(Throwable failure) {
            if (logged.compareAndSet(false, true)) OBSOverlay.LOGGER.error("Overlay swap failed", failure);
        }
    }
}
