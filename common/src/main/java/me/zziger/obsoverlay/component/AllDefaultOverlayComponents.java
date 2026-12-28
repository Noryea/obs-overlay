package me.zziger.obsoverlay.component;

import me.zziger.obsoverlay.OBSOverlay;
import me.zziger.obsoverlay.component.type.HUDOverlayComponent;
import me.zziger.obsoverlay.component.type.WorldOverlayComponent;

import java.util.List;

public class AllDefaultOverlayComponents {
    public static IOverlayComponent debugMenu =     new HUDOverlayComponent(OBSOverlay.id("debug_menu"), true, false);
    public static IOverlayComponent chat =          new HUDOverlayComponent(OBSOverlay.id("chat"), false, true);
    public static IOverlayComponent chatBar =       new HUDOverlayComponent(OBSOverlay.id("chat_bar"), false, false);
    public static IOverlayComponent playerList =    new HUDOverlayComponent(OBSOverlay.id("player_list"), false, false);
    public static IOverlayComponent subtitles =     new HUDOverlayComponent(OBSOverlay.id("subtitles"), false, true);
    public static IOverlayComponent scoreboards =   new HUDOverlayComponent(OBSOverlay.id("scoreboards"), false, true);
    public static IOverlayComponent actionbar =     new HUDOverlayComponent(OBSOverlay.id("actionbar"), false, true);
    public static IOverlayComponent titleSubtitle = new HUDOverlayComponent(OBSOverlay.id("title_subtitle"), false, true);
    public static IOverlayComponent effects =       new HUDOverlayComponent(OBSOverlay.id("effects"), false, true);
    public static IOverlayComponent mainHud =       new HUDOverlayComponent(OBSOverlay.id("main_hud"), false, true);
    public static final IOverlayComponent nameTag = new WorldOverlayComponent(OBSOverlay.id("name_tag"));
    public static final IOverlayComponent signText = new WorldOverlayComponent(OBSOverlay.id("sign_text"));
    public static final IOverlayComponent itemFrameMap = new WorldOverlayComponent(OBSOverlay.id("item_frame_map"));
    public static final IOverlayComponent beaconBeam = new WorldOverlayComponent(OBSOverlay.id("beacon_beam"));
    public static final IOverlayComponent bannerCanvas = new WorldOverlayComponent(OBSOverlay.id("banner_canvas"));
    public static final List<IOverlayComponent> WORLD = List.of(nameTag, signText, itemFrameMap, beaconBeam, bannerCanvas);

    public static void init() {
        OverlayComponentRegistry.registerComponents(debugMenu, chat, chatBar, playerList, subtitles, scoreboards, actionbar,
                titleSubtitle, effects, mainHud);
        WORLD.forEach(OverlayComponentRegistry::registerComponent);
    }
}
