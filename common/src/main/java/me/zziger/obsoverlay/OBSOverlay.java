package me.zziger.obsoverlay;

import me.zziger.obsoverlay.api.IOverlayAPI;
import me.zziger.obsoverlay.api.impl.DummyOverlayAPI;
import me.zziger.obsoverlay.api.impl.NormalOverlayAPI;
import me.zziger.obsoverlay.component.AllDefaultOverlayComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class OBSOverlay {
    public static final String MOD_ID = "obs_overlay";
    public static final Logger LOGGER = LoggerFactory.getLogger("obs_overlay");

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    private static final IOverlayAPI FALLBACK = new DummyOverlayAPI();
    private static OverlayRenderer renderer;
    private static IOverlayAPI api = FALLBACK;

    public static boolean getIsInitialized() {
        return renderer != null;
    }

    /**
     * Get this on each draw. The fallback suppresses private HUDs during startup or a render failure.
     * @return API instance
     */
    public static IOverlayAPI getAPI() {
        return api;
    }

    /**
     * This method can return internal renderer instance, null if not initialized
     * If possible, better use {@link #getAPI()} instead.
     * @return Internal renderer instance, or null if renderer is not initialized
     */
    @Nullable
    public static OverlayRenderer getRenderer() {
        return renderer;
    }

    public static void init() {
        OBSOverlayConfig.init();
        AllDefaultOverlayComponents.init();
    }

    public static void initRender() {
        if (renderer != null) return;
        try {
            renderer = new OverlayRenderer();
            api = new NormalOverlayAPI(renderer);
        } catch (Throwable e) {
            closeRender();
            LOGGER.error("Failed to initialize OBS Overlay render", e);
            warnUnavailable();
        }
    }

    static void warnUnavailable() {
        try {
            OverlayUtils.showToast(Component.literal("OBS Overlay"), Component.translatable("obs_overlay.unavailable"));
        } catch (RuntimeException e) {
            LOGGER.warn("Could not display the overlay warning", e);
        }
    }

    public static void closeRender() {
        OverlayRenderer current = renderer;
        renderer = null;
        api = FALLBACK;
        if (current != null) current.close();
    }
}
