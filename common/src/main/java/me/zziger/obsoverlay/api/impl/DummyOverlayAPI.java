package me.zziger.obsoverlay.api.impl;

import me.zziger.obsoverlay.DummyGuiGraphics;
import me.zziger.obsoverlay.api.IOverlayAPI;
import me.zziger.obsoverlay.component.IOverlayComponent;
import net.minecraft.client.gui.GuiGraphics;

/** Until the renderer is ready, suppress only the components the user marked private. */
public class DummyOverlayAPI implements IOverlayAPI {
    @Override
    public GuiGraphics getGuiGraphics(IOverlayComponent component, GuiGraphics original) {
        return component.isOverlayEnabled() ? DummyGuiGraphics.INSTANCE : original;
    }
}
