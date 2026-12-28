package me.zziger.obsoverlay.component.type;

import me.zziger.obsoverlay.OBSOverlayConfig;
import me.zziger.obsoverlay.component.IOverlayComponent;
import me.zziger.obsoverlay.component.OverlayComponentRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;

public abstract class DefaultOverlayComponent implements IOverlayComponent {
    private final String id;
    private final boolean canAutoHide;
    private final boolean defaultOverlay;

    public DefaultOverlayComponent(Identifier id, boolean defaultOverlay, boolean canAutoHide) {
        this.id = id.toLanguageKey();
        this.canAutoHide = canAutoHide;
        this.defaultOverlay = defaultOverlay;
    }

    @Override
    public boolean canAutoHide() {
        return canAutoHide;
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public boolean isOverlayEnabledDefault() {
        return defaultOverlay;
    }

    @Override
    public boolean isOverlayEnabled() {
        return OBSOverlayConfig.get().overlayComponents.getOrDefault(getId(), defaultOverlay);
    }

    @Override
    public void setOverlayEnabled(boolean value) {
        OBSOverlayConfig.get().overlayComponents.put(getId(), value);
    }

    @Override
    public boolean isAutoHideEnabled() {
        return canAutoHide && OBSOverlayConfig.get().autoHideComponents.getOrDefault(getId(), true);
    }

    @Override
    public void setAutoHideEnabled(boolean value) {
        if (!canAutoHide) return;
        OBSOverlayConfig.get().autoHideComponents.put(getId(), value);
    }

    @Override
    public boolean isHidden() {
        if (!this.isAutoHideEnabled()) return false;

        Screen currentScreen = Minecraft.getInstance().screen;
        return currentScreen != null && !OverlayComponentRegistry.ignoredScreens.contains(currentScreen.getClass());
    }
}
