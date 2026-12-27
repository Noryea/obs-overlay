package me.zziger.obsoverlay;

import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.state.GuiRenderState;

/** Implemented by each loader's GameRenderer mixin. The caller owns the returned renderer. */
public interface OverlayGuiFactory {
    GuiRenderer obs_overlay$createGuiRenderer(GuiRenderState state);
}
