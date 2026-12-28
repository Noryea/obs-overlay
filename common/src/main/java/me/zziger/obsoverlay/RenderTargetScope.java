package me.zziger.obsoverlay;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.ScissorState;
import com.mojang.blaze3d.textures.GpuTextureView;

/** Save the caller's state per invocation. Vanilla's projection backup is a single shared slot. */
final class RenderTargetScope implements AutoCloseable {
    private final GpuTextureView color = RenderSystem.outputColorTextureOverride;
    private final GpuTextureView depth = RenderSystem.outputDepthTextureOverride;
    private final GpuBufferSlice projection = RenderSystem.getProjectionMatrixBuffer();
    private final ProjectionType projectionType = RenderSystem.getProjectionType();
    private final GpuBufferSlice lights = RenderSystem.getShaderLights();
    private final GpuBufferSlice fog = RenderSystem.getShaderFog();
    private final ScissorState scissor = new ScissorState();

    RenderTargetScope(OverlayFramebuffer framebuffer, boolean gui) {
        ScissorState previous = RenderSystem.getScissorStateForRenderTypeDraws();
        if (previous.enabled()) {
            scissor.enable(previous.x(), previous.y(), previous.width(), previous.height());
        }
        RenderSystem.getModelViewStack().pushMatrix();
        RenderSystem.outputColorTextureOverride = framebuffer.getColorTextureView();
        RenderSystem.outputDepthTextureOverride = framebuffer.getDepthTextureView();
        if (gui) RenderSystem.disableScissorForRenderTypeDraws();
    }

    @Override
    public void close() {
        RenderSystem.outputColorTextureOverride = color;
        RenderSystem.outputDepthTextureOverride = depth;
        RenderSystem.setProjectionMatrix(projection, projectionType);
        RenderSystem.setShaderLights(lights);
        RenderSystem.setShaderFog(fog);
        if (scissor.enabled()) {
            RenderSystem.enableScissorForRenderTypeDraws(scissor.x(), scissor.y(), scissor.width(), scissor.height());
        } else {
            RenderSystem.disableScissorForRenderTypeDraws();
        }
        RenderSystem.getModelViewStack().popMatrix();
    }
}
