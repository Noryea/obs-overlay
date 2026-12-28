<img src="fabric/src/main/resources/assets/obs_overlay/icon.png" alt="Logo" height="128" />

# OBS Overlay
#### Keep selected HUD, screen and world details visible to you and out of OBS Game Capture.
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

### World elements

Minecraft 1.21.11 has five independent privacy settings for the world. Each is off by
default. They follow normal in-game visibility, including distance and occlusion.

| Setting | Hidden from OBS | Still visible in OBS |
| --- | --- | --- |
| Name tags | Player and entity names, sneaking names, below-name scores and custom item names shown when you aim at a frame | Sidebar scores and the player list, unless hidden separately |
| Sign text | Both sides of standing, wall and hanging signs, including glowing text | Boards, supports and the sign editor |
| Framed maps | Map images, markers and printed labels in regular and glow item frames | Frame backings, maps in hand and the cartography screen |
| Beacon beams | The inner beam and outer glow of active beacons, including colored sections | Beacon blocks and the blocks beneath them |
| Banner canvases | The cloth, base color and patterns of standing and wall banners | Poles, crossbars, banners held as items and shield patterns |

To hide a renamed framed map and its hover label, enable both **Framed maps** and
**Name tags**. An invisible item frame leaves the scene behind it visible.

The world settings work independently of the HUD. They use extra GPU memory while
active, especially with Improved Transparency. **World filters may be incompatible
with shader packs.** Use Iris with shader packs disabled.

At startup the mod adds missing world settings to `overlayComponents` in
`config/obs_overlay.json` and keeps your existing choices.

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

### Screens

- Survival inventory
- Creative inventory
- Pause menu
- Command block screen
- Any handled screen by its ID (e.g. `minecraft:anvil`, `minecraft:furnace`)
- All ingame screens

On a fresh install only the debug menu (F3) is hidden. If an older configuration hid
standing or sneaking names, the single **Name tags** switch starts enabled.

> [!WARNING]
> Use **Game Capture** in OBS with **Capture third-party overlays** turned off.
> Display Capture, Window Capture and screenshots may include private content.
> Before streaming, enable the test icon and confirm it appears in the game and stays out of
> the OBS preview. Repeat this check after changing capture sources, resolution or fullscreen mode.
> Check each enabled world setting in the preview with a visible example in the game.
> A test icon alone cannot verify world rendering.
>
> On some hybrid GPUs, resizing or switching to fullscreen can move OBS capture from OpenGL
> to a later Direct3D pass that includes local overlays. OBS Overlay pauses private draws and
> requests a new capture texture for this game. The selected content returns locally when OpenGL capture
> matches the game window. OBS may briefly show a black frame while reconnecting.
> If content stays hidden locally, check the Game Capture settings and the game log.
> If the overlay fails to initialize, check the game log and restart the client.
>
> **I am not responsible for any confidential information accidentally shown on stream.**

## Usage

Mod settings can be accessed by:
- Clicking `Settings` -> `Video Settings` -> `OBS Overlay settings`
- Opening mod settings through ModMenu (Fabric only)
- Opening mod settings through the Mods menu (NeoForge only)

![Settings](.github/settings.png)

## API

If you want to add support for your own HUD components you can use API provided by this mod.\
Check [API documentation](API.md) for more information.

## License

[MIT](LICENSE)
