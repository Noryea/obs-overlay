package me.zziger.obsoverlay;

import com.mojang.blaze3d.opengl.GlStateManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL30;

/**
 * Blaze3D passes change the viewport, scissor box and fixed-function state, and finish
 * with FBO 0 bound. Restore through GlStateManager so its cache agrees with the driver.
 * Only used when there is actual HUD work. No texture readback or GPU fence is needed.
 */
final class GlDrawScope implements AutoCloseable {
    private final int readTarget = GlStateManager.getFrameBuffer(GL30.GL_READ_FRAMEBUFFER);
    private final int drawTarget = GlStateManager.getFrameBuffer(GL30.GL_DRAW_FRAMEBUFFER);
    private final int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
    private final int[] viewport = new int[4];
    private final int[] clip = new int[4];
    private final int[] colorMask = new int[4];
    private final boolean scissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
    private final boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
    private final boolean depthWrite = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
    private final int depthFunc = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
    private final boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
    private final boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
    private final int srcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
    private final int dstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
    private final int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
    private final int dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);

    GlDrawScope() {
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, clip);
        GL11.glGetIntegerv(GL11.GL_COLOR_WRITEMASK, colorMask);
    }

    static void clearBackBuffer() {
        try (GlDrawScope ignored = new GlDrawScope()) {
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, 0);
            GlStateManager._disableScissorTest();
            GlStateManager._colorMask(true, true, true, true);
            GL30.glClearBufferfv(GL11.GL_COLOR, 0, new float[]{0, 0, 0, 1});
        }
    }

    @Override
    public void close() {
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, readTarget);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, drawTarget);
        GlStateManager._activeTexture(activeTexture);
        GlStateManager._viewport(viewport[0], viewport[1], viewport[2], viewport[3]);
        GlStateManager._scissorBox(clip[0], clip[1], clip[2], clip[3]);
        if (scissor) GlStateManager._enableScissorTest();
        else GlStateManager._disableScissorTest();
        GlStateManager._colorMask(colorMask[0] != 0, colorMask[1] != 0, colorMask[2] != 0, colorMask[3] != 0);
        GlStateManager._depthMask(depthWrite);
        GlStateManager._depthFunc(depthFunc);
        if (depth) GlStateManager._enableDepthTest();
        else GlStateManager._disableDepthTest();
        if (cull) GlStateManager._enableCull();
        else GlStateManager._disableCull();
        GlStateManager._blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
        if (blend) GlStateManager._enableBlend();
        else GlStateManager._disableBlend();
    }
}
