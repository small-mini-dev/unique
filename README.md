<p align="center">
  <img src=".github/banner.svg" width="760" alt="Unique: Fabric client for Minecraft Java 1.21">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/status-alpha-orange" alt="Status: alpha">
  <img src="https://img.shields.io/badge/Minecraft-1.21.11-3c8527" alt="Minecraft 1.21.11">
  <img src="https://img.shields.io/badge/loader-Fabric-dbd0b4" alt="Fabric">
  <img src="https://img.shields.io/github/license/small-mini-dev/unique" alt="License">
  <img src="https://img.shields.io/github/last-commit/small-mini-dev/unique" alt="Last commit">
</p>

# Unique (alpha, in development)

Unique is a Fabric client for Minecraft Java 1.21.11, for PvP and minigames, survival servers, and people who stream. It keeps the layout of a CS cheat menu (tab rail, module list, settings under each module) but keeps only a few elements on frosted glass, in Rubik, with light motion. It has no unfair features: everything it shows, the vanilla client already knows.

> **Alpha.** The client includes a title screen, an in-game overlay, presets, local checkpoints, and HUD widgets. The HTML mockup also shows planned HUD elements.

<p align="center">
  <img src="docs/img/hud.png" width="32%" alt="HUD in a fight">
  <img src="docs/img/overlay.png" width="32%" alt="In-game overlay">
  <img src="docs/img/main-menu.png" width="32%" alt="Main menu">
</p>
<p align="center"><sub>Mockups. The real thing follows <a href="docs/visual-base.md">docs/visual-base.md</a>.</sub></p>

## Contents

- [Adding a module](#adding-a-module)
- [Building](#building)
- [What's in the repo](#whats-in-the-repo)
- [Roadmap](#roadmap)
- [Feedback](#feedback)
- [License](#license)

## Adding a module

Write one class in `dev.unique.module.impl`:

```java
@ModuleInfo(name = "Zoom", category = Category.WORLD, key = GLFW.GLFW_KEY_C)
public class Zoom extends Module {
    final NumberSetting factor = new NumberSetting("Factor", 4, 2, 10, 0.5);
    final BoolSetting smooth = new BoolSetting("Smooth", true);
}
```

That's all. On startup the module appears in the overlay under its category with its settings, gets a bind (toggle or hold), shows in the module list and is saved with the profile. A new category is one line in `Category.java`.

## Building

Use JDK 25 or newer to run Gradle and Fabric Loom. The mod still targets Java 21.

```powershell
.\gradlew.bat build
```

The jar lands in `build/libs/`. Put it in `.minecraft/mods` next to Fabric API. In game, Right Shift opens the overlay: left click a module to toggle it, right click to open its settings, click Bind and press a key (Esc clears it, right click switches toggle and hold).

The custom interface uses a Java adaptation of NVGRenderer with NanoVG and bundled Rubik fonts. See [renderer integration](docs/renderer.md) for its source, licensing and current effect support.

Use **Presets** to save and load named configurations. **Checkpoints** saves your current position for the current world and dimension. Click a checkpoint to track it on the compass and minimap. **Misc → Interface** contains the reduced-motion option.

## What's in the repo

| Path | What it is |
| --- | --- |
| `docs/visual-base.md` | The look and the plan: palette, type, components, HUD, overlay, main menu, fair-play rules |
| `docs/mockups/unique.html` | Clickable mockups of the HUD, overlay and main menu |
| `src/main/java/dev/unique/module` | Module system: `@ModuleInfo`, `Module`, `ModuleManager`, `Category` |
| `src/main/java/dev/unique/setting` | Setting types |
| `src/main/java/dev/unique/gui` | Overlay screen and palette |
| `src/main/java/dev/unique/config` | Profiles |

## Roadmap

- [x] Visual direction and visual base
- [x] Module system with automatic overlay entries, binds and profiles
- [x] Render layer: rounded panels, blur, Rubik, charge tiles
- [ ] HUD elements and the free layout editor
- [ ] Styled overlay matching the mockup
- [ ] Main menu: logo intro, shader backgrounds, changelog

## Feedback

Ideas and bug reports go in [Issues](https://github.com/small-mini-dev/unique/issues).

## License

[MIT](LICENSE)
