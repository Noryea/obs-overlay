package me.zziger.obsoverlay;

import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.WinError;
import com.sun.jna.platform.win32.WinNT;
import me.zziger.obsoverlay.OverlayFrame.Surface;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFWNativeWin32;

/** Gate presentation and, if needed, request a fresh capture for this game process only. */
final class ObsCaptureGuard implements AutoCloseable {
    // OBS shared/obs-hook-config/graphics-hook-info.h, version 1.8, pack(8).
    private static final int TYPE = 8, WINDOW = 12, WIDTH = 20, HEIGHT = 24;
    private static final int MAP_ID = 40, FLIP = 48, CAPTURE_OVERLAY = 66;
    private static final long PID = ProcessHandle.current().pid();
    private final String keepAlive = "CaptureHook_KeepAlive" + PID;
    private Pointer info;
    private long checkedAt, waitingSince;
    private int preparedMap;
    private Surface paused;
    private boolean requested;
    private Status warning;

    enum Status { READY, TRANSITION, LATE_CAPTURE, CAPTURE_OVERLAYS, UNSUPPORTED }

    static Status check(Pointer info, long hwnd, int width, int height) {
        if (info == null || hwnd == 0 || width <= 0 || height <= 0 || info.getInt(0) == 0) return Status.TRANSITION;
        if (info.getInt(0) != 1 || info.getInt(4) < 8) return Status.UNSUPPORTED;
        if (info.getByte(CAPTURE_OVERLAY) != 0) return Status.CAPTURE_OVERLAYS;
        int map = info.getInt(MAP_ID);
        if (map == 0 || info.getInt(WINDOW) != (int) hwnd || info.getInt(WIDTH) != width
                || info.getInt(HEIGHT) != height || info.getInt(MAP_ID) != map) return Status.TRANSITION;
        // OBS OpenGL publishes a flipped image. DXGI on hybrid GPUs can take over
        // after resize and capture the local image *after* our WGL callback.
        if (info.getByte(FLIP) != 0) return Status.READY;
        return info.getInt(TYPE) == 1 ? Status.LATE_CAPTURE : Status.UNSUPPORTED;
    }

    /** Called before SwapBuffers, while only the public image is on screen. */
    boolean prepare(Surface scene) {
        long now = System.nanoTime();
        if (info == null || now - checkedAt >= 250_000_000L) {
            checkedAt = now;
            if (!active()) {
                close();
                return true;
            }
            if (info == null) info = openInfo();
        }

        long hwnd = GLFWNativeWin32.glfwGetWin32Window(scene.window());
        preparedMap = info == null ? 0 : info.getInt(MAP_ID);
        Status status = check(info, hwnd, scene.width(), scene.height());
        if (status == Status.READY) {
            paused = null;
            warning = null;
            return true;
        }
        if (!scene.equals(paused)) {
            paused = scene;
            waitingSince = now;
            requested = false;
        }
        // Debounce dragging. Fullscreen already has a fixed size. Never loop on a broken source.
        if (!requested && status == Status.LATE_CAPTURE && (scene.fullscreen() || now - waitingSince >= 150_000_000L)
                && info.getInt(MAP_ID) == preparedMap && active()) {
            requested = true;
            requestRefresh();
        }
        if (warning != status && (status == Status.CAPTURE_OVERLAYS || now - waitingSince >= 3_000_000_000L)) {
            warning = status;
            OBSOverlay.LOGGER.warn("Private overlays paused while OBS Game Capture is unsafe ({})", status);
            String key = status == Status.CAPTURE_OVERLAYS ? "obs_overlay.capture_overlays" : "obs_overlay.capture_pending";
            OverlayUtils.showToast(Component.literal("OBS Overlay"), Component.translatable(key));
        }
        return false;
    }

    boolean unchanged(Surface scene) {
        // Attaching between the clean blit and SwapBuffers must not authorize a local image.
        if (info == null) return !active();
        if (!active()) {
            close();
            return false;
        }
        return info.getInt(MAP_ID) == preparedMap && check(info,
                GLFWNativeWin32.glfwGetWin32Window(scene.window()), scene.width(), scene.height()) == Status.READY;
    }

    // The OBS hook releases its capture texture and signals its own restart on the
    // next OpenGL swap. No source settings, shared fields or recording state are edited.
    private void requestRefresh() {
        var kernel = Kernel32.INSTANCE;
        var event = kernel.OpenEvent(WinNT.EVENT_MODIFY_STATE, false, "CaptureHook_Stop" + PID);
        if (event == null) return;
        try {
            if (!kernel.SetEvent(event)) OBSOverlay.LOGGER.warn("OBS capture refresh request failed");
        } finally {
            kernel.CloseHandle(event);
        }
    }

    private boolean active() {
        var handle = Kernel32.INSTANCE.OpenMutex(WinNT.SYNCHRONIZE, false, keepAlive);
        if (handle == null) {
            int error = Native.getLastError();
            if (error == WinError.ERROR_FILE_NOT_FOUND) return false;
            throw new IllegalStateException("Cannot verify OBS capture session (" + error + ")");
        }
        Kernel32.INSTANCE.CloseHandle(handle);
        return true;
    }

    private Pointer openInfo() {
        var kernel = Kernel32.INSTANCE;
        var handle = kernel.OpenFileMapping(WinNT.FILE_MAP_READ, false, "CaptureHook_HookInfo" + PID);
        if (handle == null) return null;
        try {
            return kernel.MapViewOfFile(handle, WinNT.FILE_MAP_READ, 0, 0, 68);
        } finally {
            kernel.CloseHandle(handle);
        }
    }

    @Override
    public void close() {
        if (info != null) Kernel32.INSTANCE.UnmapViewOfFile(info);
        info = null;
        paused = null;
        warning = null;
    }
}
