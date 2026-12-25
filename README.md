<div align="center">

<img src="shared/resources/assets/frostfall/icon.png" width="128" alt="Frostfall icon">

# Frostfall

**A cozy winter for your whole Minecraft client.**
Snow on every menu, an aurora main menu, Christmas lights, frost, cosmetics and an advent calendar.

Fabric · Minecraft **1.21.11** and **26.4.x** · client-side · purely cosmetic

made by **neko aka 3jjq**

</div>

![Winter main menu](docs/main-menu.jpg)

## Features

### Menus
- **Menu Snow**: layered parallax snow on every screen. Wind gusts push it, your mouse blows it away, and it piles up on buttons until you hover or click them.
- **Winter Main Menu**: a shader-drawn sky with aurora, mountains, a frozen lake and a cabin with smoking chimney. Four skies to choose from.

![Snow piling up in the pause menu](docs/pause.jpg)

### World
- **Snowfall** around you that stops under a roof
- **Snow Trail** and **Frost Footprints** behind you
- **Cold Breath** in cold biomes
- **Frost Overlay** that creeps in from the screen edges when it is cold or your health is low

### Cosmetics (only you see them)
- **Hats**: santa hat with a swinging tip, elf hat, beanie, frost crown
- **Scarf**: simulated cloth in six patterns
- **Snowy Wings**: feathers, ice shards or aurora. They spread when you jump or fall
- **Snow Aura**: flakes that circle around you

![Cosmetics](docs/cosmetics.jpg)

### HUD
- **Lights & Garlands** around the hotbar and along the top, with five palettes and five animations
- **Christmas Countdown**, **Thermometer**, **Clock & FPS** and a **Snow Globe** that shakes when you turn
- A **HUD editor** to drag, scale and hide the cards

### Festive
- **Hit Particles**: snowbursts, baubles, stars, gifts or candy canes
- **Kill Effects**: a frost nova, a spinning tree of lights or a burst of gifts

![Kill effect](docs/kill-effect.jpg)

### Sound
- Soft wind and distant chimes outdoors, a music box on the main menu, bells and jingles for hits and kills
- Every melody was written for Frostfall. Nothing is sampled or borrowed

### Advent calendar
24 doors, each with a new style, theme or cosmetic. In December one door opens per day, and all of them stay open until 6 January. Don't want to wait? Turn on **Unlock all**.

![Advent calendar](docs/advent.jpg)

### ClickGUI
Everything has toggles, sliders, colors and styles, plus search, four presets and six themes.

![ClickGUI](docs/clickgui.jpg)

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) 0.20.1 or newer for your Minecraft version.
2. Download [Fabric API](https://modrinth.com/mod/fabric-api) for the same version.
3. Download the matching Frostfall jar from the [latest release](../../releases/latest):

   | Minecraft | File | Java |
   | --- | --- | --- |
   | 1.21.11 | `frostfall-1.0.0+1.21.11.jar` | 21+ |
   | 26.4.x | `frostfall-1.0.0+26.4.jar` | 25+ |

4. Put both jars into your `mods` folder and start the game. On macOS the folder is `~/Library/Application Support/minecraft/mods`.

## Controls

| Input | Action |
| --- | --- |
| **Right Shift** | Open Frostfall (change it under Options > Controls) |
| Left click a card | Select it and show its settings |
| Click the switch | Turn a feature on or off |
| Right click a setting | Back to its default |
| Just start typing | Search |
| Drag the window | Move it and shake the snow off |
| **Esc** | Back or close |
| HUD editor | Drag to move, scroll to resize, right click to hide |

Settings are saved in `config/frostfall.json`.

## Performance

Frostfall lowers its own particle count when your FPS drop below a limit you choose. If you need more, pick a preset on the Home page:

| Preset | For |
| --- | --- |
| **Low** | Best FPS: few flakes, simple main menu, no blur |
| **Balanced** | The default |
| **High** | More of everything |
| **Blizzard** | You asked for snow |

Measured on a MacBook with an A18 Pro chip at 1600×900 in 1.21.11: about 245 FPS without Frostfall effects, 193 on Low and 178 on High. On 26.4.1 all three stayed at the 120 FPS display limit.

## Fair play

Frostfall is only visual. It sends nothing to servers and gives no gameplay advantage.

## Build it yourself

You need JDK 25 or newer.

```bash
./gradlew build
```

The jars are in `versions/<minecraft>/build/libs`. `./gradlew :1.21.11:runClientGameTest` plays through every screen by itself, checks the settings and calendar logic, and saves screenshots.

Code for both versions lives in `shared/`; the small differences between them are in `versions/`. Textures come from `tools/textures.py` and sounds from `tools/sounds.py`.

## Credits and license

Made by **neko aka 3jjq**. Code, textures and sounds are under the [MIT license](LICENSE).
The interface uses the fonts [Figtree](https://github.com/erikdkennedy/figtree) and [Unbounded](https://github.com/w3f/unbounded), both under the [SIL Open Font License](tools/fonts).

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
