package me.zziger.obsoverlay;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import me.zziger.obsoverlay.component.IOverlayComponent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.io.Closeable;

public final class OverlayRenderer implements Closeable {
    private final OverlayHook.Handler swapHandler = this::renderFrame;
    private final OverlayGuiState gui = new OverlayGuiState();
    private final OverlayFramebuffer display = new OverlayFramebuffer();
    private final WorldOverlay world = new WorldOverlay(display);
    private final OverlayFrame frame = new OverlayFrame();
    private final ObsCaptureGuard capture = new ObsCaptureGuard();
    private final int[] width = new int[1], height = new int[1];
    private GuiGraphics graphics;
    private OverlayGuiFactory owner;
    private FogRenderer fog;
    private GuiRenderer renderer;
    private GpuTextureView lastCleanScene;
    private long retryAfter;
    private boolean closed;

    OverlayRenderer() {
        RenderSystem.assertOnRenderThread();
        OverlayHook.init();
        OverlayHook.subscribe(swapHandler);
    }

    public GuiRenderState getOverlayGuiState() {
        return gui;
    }

    public GuiGraphics getGuiGraphics() {
        return graphics != null ? graphics : DummyGuiGraphics.INSTANCE;
    }

    public GuiGraphics getGuiGraphics(IOverlayComponent component, GuiGraphics original) {
        if (!component.isOverlayEnabled()) return original;
        return component.isHidden() ? DummyGuiGraphics.INSTANCE : getGuiGraphics();
    }

    public void discardFrame() {
        world.discard();
        frame.begin(null);
        graphics = null;
    }

    /** A resource generation can change without changing any window dimension. */
    public void invalidateResources() {
        if (!closed) resetRenderer();
    }

    WorldOverlay world() {
        return frame.building() == null ? null : world;
    }

    public void beginFrame(OverlayGuiFactory factory, FogRenderer fog) {
        discardFrame();
        if (closed || (retryAfter != 0 && System.nanoTime() - retryAfter < 0)) return;
        try {
            if (owner != factory) {
                resetRenderer();
                owner = factory;
            }
            var surface = OverlayFrame.Surface.current();
            if (surface == null) return;
            this.fog = fog;
            frame.begin(surface);
            world.begin(surface);
        } catch (Throwable failure) {
            failFrame(failure);
        }
    }

    public void beginGui() {
        if (frame.building() == null) return;
        try {
            var client = Minecraft.getInstance();
            var window = client.getWindow();
            gui.reset();
            graphics = new GuiGraphics(client, gui, (int) client.mouseHandler.getScaledXPos(window),
                    (int) client.mouseHandler.getScaledYPos(window));
            if (OBSOverlayConfig.get().showTestIcon) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace("icon/checkmark"), 0, 0, 16, 16);
            }
        } catch (Throwable failure) {
            failFrame(failure);
        }
    }

    /** The public image has already been blitted. Only the private copy is modified here. */
    public void prepareDisplay() {
        lastCleanScene = null;
        var scene = frame.building();
        if (scene == null) return;
        try {
            boolean hasGui = graphics != null && gui.hasContent();
            boolean hasWorld = world.finish(hasGui);
            if ((!hasWorld && !hasGui) || !scene.equals(OverlayFrame.Surface.current())
                    || !world.current() || !scene.modeApplied() || !capture.prepare(scene)) return;
            if (hasGui) {
                try (GlDrawScope ignored = new GlDrawScope()) {
                    if (renderer == null) renderer = owner.obs_overlay$createGuiRenderer(gui);
                    if (!hasWorld) display.copyColor(scene.color());
                    display.clearDepth();
                    try (RenderTargetScope scope = new RenderTargetScope(display, true)) {
                        if (!gui.render(renderer, fog.getBuffer(FogRenderer.FogMode.NONE), display) && !hasWorld) return;
                    }
                }
            }
            frame.commit(scene);
        } catch (Throwable failure) {
            failFrame(failure);
        }
    }

    /** Fullscreen changes may issue an extra swap with no game blit in between. */
    public void beforeWindowSwap(Window window) {
        if (lastCleanScene == null || window != Minecraft.getInstance().getWindow()
                || GLFW.glfwGetCurrentContext() != window.handle()) return;
        try {
            var main = Minecraft.getInstance().getMainRenderTarget();
            if (main != null && main.getColorTextureView() == lastCleanScene && !lastCleanScene.isClosed()) {
                main.blitToScreen();
            } else {
                GlDrawScope.clearBackBuffer();
            }
            lastCleanScene = null;
        } catch (Throwable failure) {
            failFrame(failure);
        }
    }

    private void renderFrame() {
        var scene = frame.consume();
        if (scene == null) return;
        try {
            // GLFW polls events between the public blit and this callback.
            long window = scene.window();
            if (GLFW.glfwGetCurrentContext() != window || !scene.equals(OverlayFrame.Surface.current())) return;
            GLFW.glfwGetFramebufferSize(window, width, height);
            if (width[0] != scene.width() || height[0] != scene.height()
                    || !world.current() || !scene.modeApplied() || !capture.unchanged(scene)) return;
            lastCleanScene = scene.color();
            display.blitToScreen();
            retryAfter = 0;
        } catch (Throwable failure) {
            failFrame(failure);
        }
    }

    private void failFrame(Throwable failure) {
        resetRenderer();
        if (retryAfter == 0) {
            OBSOverlay.LOGGER.error("Overlay drawing failed. Private content suppressed until recovery", failure);
            OBSOverlay.warnUnavailable();
        }
        retryAfter = System.nanoTime() + 2_000_000_000L;
    }

    private void resetRenderer() {
        discardFrame();
        try {
            if (renderer != null) renderer.close();
        } catch (Exception e) {
            OBSOverlay.LOGGER.warn("Failed to close overlay renderer", e);
        } finally {
            renderer = null;
            try {
                world.close();
            } catch (Exception e) {
                OBSOverlay.LOGGER.warn("Failed to close world overlay resources", e);
            } finally {
                display.close();
            }
        }
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        OverlayHook.unsubscribe(swapHandler);
        lastCleanScene = null;
        capture.close();
        resetRenderer();
    }
}
