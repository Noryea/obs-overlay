package me.zziger.obsoverlay;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.state.GuiRenderState;

/** Only this state can redirect a GuiRenderer draw. */
public final class OverlayGuiState extends GuiRenderState {
    private RenderTarget target;
    private boolean hasElements;
    private boolean targetUsed;

    boolean hasContent() {
        // Ask vanilla for accepted submissions. Its element list includes direct blits
        // and glyphs, and already excludes fully clipped submissions.
        if (!getItemModelIdentities().isEmpty()) return true;
        hasElements = false;
        forEachElement(element -> hasElements = true, TraverseRange.ALL);
        if (!hasElements) forEachText(text -> hasElements = true);
        if (!hasElements) forEachPictureInPicture(picture -> hasElements = true);
        return hasElements;
    }

    public RenderTarget drawTarget() {
        if (target == null) throw new IllegalStateException("Overlay draw outside its render pass");
        targetUsed = true;
        return target;
    }

    boolean render(GuiRenderer renderer, GpuBufferSlice fog, RenderTarget destination) {
        if (target != null) throw new IllegalStateException("Recursive overlay GUI pass");
        targetUsed = false;
        target = destination;
        try {
            renderer.render(fog);
            renderer.incrementFrameNumber();
            return targetUsed;
        } finally {
            target = null;
        }
    }
}
