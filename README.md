<img src="fabric/src/main/resources/assets/obs_overlay/icon.png" alt="Logo" height="128" />

# OBS Overlay
#### Hide things from OBS stream by making them an overlay.
**[Modrinth &nearr;](https://modrinth.com/mod/obs-overlay)** • **[CurseForge &nearr;](https://www.curseforge.com/minecraft/mc-mods/obs-overlay)** • **[Got an issue?](../../issues/new)**
<br><br>
<br/>

![Preview](.github/preview.png)

## Installation

This mod is **client-only**.\
At the moment only **Windows** is supported.

### Dependencies

- Cloth Config API
- Architectury API
- Fabric API (Fabric only)
- Mod Menu (Optional, Fabric only)

## Features

On Minecraft 1.21.11 you can hide the HUD components and screens below. World elements
such as name tags, signs, maps, chests, banners and beacon beams remain visible.

### HUD elements

- Debug menu (F3)
- Chat (excluding input bar)
- Chat input bar
- Player list (TAB)
- Subtitles (accessibility)
- Scoreboard
- Title and Subtitle from /title
- Actionbar from /title
- Effect display
- Main HUD (health, hunger, armor, experience, hotbar)

Additionally this mod lets you hide any combination of the following *screens*:

- Survival inventory
- Creative inventory
- Pause menu
- Command block screen
- Any HandledScreen by it's ID (e.g. `minecraft:anvil`, `minecraft:furnace`)
- All ingame screens

By default only Debug menu (F3) is hidden.

> [!WARNING]
> Use **Game Capture** in OBS with **Capture third-party overlays** turned off.
> Display Capture, Window Capture and screenshots may include the HUD.
> Before streaming, enable the test icon and confirm it appears in the game and stays out of
> the OBS preview. Repeat this check after changing capture sources, resolution or fullscreen mode.
> Verify the actual HUD components you use, especially if OBS was already capturing at startup.
>
> On some hybrid GPUs, resizing or switching to fullscreen can move OBS capture from OpenGL
> to a later Direct3D pass that includes the local HUD. OBS Overlay pauses private draws and
> requests a new capture texture for this game. The HUD returns when the OpenGL capture
> matches the game window. OBS may briefly show a black frame while reconnecting.
> If the HUD stays hidden locally, check the Game Capture settings and the game log.
> If the overlay fails to initialize, check the game log and restart the client.
>
> **I am not responsible for any confidential information accidentally shown on stream.**

## Usage

Mod settings can be accessed by:
- Clicking `Settings` -> `Video Settings` -> `OBS Overlay settings`
- Opening mod settings through ModMenu (Fabric only)
- Opening mod settings through Mods menu (Forge only)

![Settings](.github/settings.png)

## API

If you want to add support for your own HUD components you can use API provided by this mod.\
Check [API documentation](API.md) for more information.

## License

[MIT](LICENSE)
