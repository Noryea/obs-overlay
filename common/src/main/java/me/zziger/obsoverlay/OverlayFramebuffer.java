package me.zziger.obsoverlay;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;

/** Draw the private GUI straight onto a GPU copy of the finished public image. */
final class OverlayFramebuffer extends RenderTarget implements AutoCloseable {
    OverlayFramebuffer() {
        super("OBS Overlay Display", true);
    }

    static boolean usable(GpuTextureView view, int width, int height) {
        return width > 0 && height > 0 && view != null && !view.isClosed() && !view.texture().isClosed()
                && view.getWidth(0) == width && view.getHeight(0) == height;
    }

    void copyScene(OverlayFrame.Surface scene) {
        if (!usable(getColorTextureView(), scene.width(), scene.height())
                || !usable(getDepthTextureView(), scene.width(), scene.height())) {
            resize(scene.width(), scene.height());
        }
        var encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.copyTextureToTexture(scene.color().texture(), getColorTexture(), 0, 0, 0, 0, 0, width, height);
        encoder.clearDepthTexture(getDepthTexture(), 1.0);
    }

    @Override
    public void close() {
        destroyBuffers();
    }
}
