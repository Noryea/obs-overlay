package me.zziger.obsoverlay;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;

/** Owned local attachment pair. No GPU readback or shared depth writes. */
final class OverlayFramebuffer extends RenderTarget implements AutoCloseable {
    OverlayFramebuffer() {
        this(true);
    }

    OverlayFramebuffer(boolean depth) {
        super("OBS Overlay Display", depth);
    }

    static boolean usable(GpuTextureView view, int width, int height) {
        return width > 0 && height > 0 && view != null && !view.isClosed() && !view.texture().isClosed()
                && view.getWidth(0) == width && view.getHeight(0) == height;
    }

    void ensureSize(int width, int height) {
        if (!usable(getColorTextureView(), width, height)
                || (useDepth && !usable(getDepthTextureView(), width, height))) {
            resize(width, height);
        }
    }

    void copyColor(GpuTextureView source) {
        ensureSize(source.getWidth(0), source.getHeight(0));
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(
                source.texture(), getColorTexture(), 0, 0, 0, 0, 0, width, height);
    }

    void clearDepth() {
        RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(getDepthTexture(), 1.0);
    }

    @Override
    public void close() {
        destroyBuffers();
    }
}
