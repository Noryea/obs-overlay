# API Documentation

## Installation

This mod is uploaded to Modrinth Maven. You can add it to your project by adding the following to your `build.gradle`:

```gradle
repositories {
    maven {
        name = "Modrinth"
        url = "https://api.modrinth.com/maven"
    }
}

dependencies {
    modImplementation "maven.modrinth:obs-overlay:${project.obs_overlay_version}"
}
```

## Usage

Use `OBSOverlay.getAPI()` for drawing and `OverlayComponentRegistry` for registration.

### Drawing to an overlay

During GUI extraction, ask for the graphics object for your component on each draw.

```java
GuiGraphics target = OBSOverlay.getAPI().getGuiGraphics(component, graphics);
target.drawString(font, "Private HUD", 8, 8, 0xFFFFFFFF);
```

For content that must always be private, use `OBSOverlay.getAPI().getOverlayGuiGraphics()`.
The API suppresses private draws when the overlay is unavailable. Keep the returned
`GuiGraphics` local to the current frame and draw only through it.

### Adding your own HUD components to settings

You can extend list of components that are displayed in mod settings.\
To achieve that you can use `OverlayComponentRegistry.registerComponents` method.

Extend `DefaultOverlayComponent` to use the mod's configuration or implement `IOverlayComponent` to manage settings yourself.

You will also need to define `obs_overlay.component.your_component_id` and `obs_overlay.component.your_component_id.tooltip` localization keys.

See [ChatHudMixin](common/src/main/java/me/zziger/obsoverlay/mixin/components/ChatHudMixin.java) and [DefaultOverlayComponent](common/src/main/java/me/zziger/obsoverlay/component/type/DefaultOverlayComponent.java).

### Adding your own overlayable screens to settings

You can extend list of screens that are displayed in mod settings.\
To achieve that you can call `OverlayComponentRegistry.addHideableScreen` method.

Screen's state will be stored in OBS Overlay config.

### Adding your own non-fullscreen screens

By default, this mod automatically hides most components when any screen except for Chat is opened.\
You can add your own Screen that will also be excluded from this check by calling `OverlayComponentRegistry.addIgnoredScreen` method.
