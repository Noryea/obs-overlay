package me.zziger.obsoverlay;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Only a successfully rendered, still-current frame may be consumed by a single swap. */
final class OverlayFrame {
    record Surface(long window, int width, int height, int scale, boolean fullscreen, GpuTextureView color) {
        boolean modeApplied() {
            return fullscreen == (GLFW.glfwGetWindowMonitor(window) != 0);
        }

        static Surface current() {
            var client = Minecraft.getInstance();
            var main = client.getMainRenderTarget();
            Window w = client.getWindow();
            if (main == null || w.isMinimized() || w.isIconified() || w.handle() == 0
                    || !OverlayFramebuffer.usable(main.getColorTextureView(), w.getWidth(), w.getHeight())) return null;
            return new Surface(w.handle(), w.getWidth(), w.getHeight(), w.getGuiScale(), w.isFullscreen(),
                    main.getColorTextureView());
        }
    }

    private Surface building, ready;

    void begin(Surface surface) {
        building = surface;
        ready = null;
    }

    Surface building() {
        return building;
    }

    void commit(Surface rendered) {
        if (rendered != null && rendered == building) {
            ready = rendered;
            building = null;
        }
    }

    Surface consume() {
        Surface result = ready;
        ready = null;
        return result;
    }
}
