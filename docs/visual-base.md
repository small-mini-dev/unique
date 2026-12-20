# Unique visual base

The look of Unique, and the list of every screen and HUD element the client needs. Code follows this file: when a color or a rule changes, change it here first.

Mockups: [mockups/unique.html](mockups/unique.html) (open in a browser; module words, sliders, tabs and the background picker work).

| HUD in a fight | Overlay | Main menu |
| --- | --- | --- |
| ![HUD](img/hud.png) | ![Overlay](img/overlay.png) | ![Main menu](img/main-menu.png) |

## 1. What it is for

Unique is a Fabric client for Minecraft Java 1.21.11 for three kinds of players: PvP and minigame players, survival and SMP players, and people who stream or record.

The feeling to aim for is a fantasy and cyberpunk modpack running on shaders, with the menu and HUD of a CS cheat menu (skeet, gamesense, neverlose). The client borrows the look of those menus but none of the features: everything it shows is something the vanilla client already knows.

### Goals

- A dense, precise overlay in the grammar of CS cheat menus: tab rail, grouped settings, small sharp type, one accent line.
- Our own render, not the vanilla pixel GUI: smooth type, light rounding, light blur.
- Serious but not grey. The base is blue-black ink, never neutral grey.
- One idea that is clearly ours: the cooldown ring (section 3).

### Anti-goals (the client fails if any of these happen, even when everything works)

- Rainbow or RGB anything: module list, accent line, outlines.
- Looking like Lunar, Feather or Badlion, or a reskin of a real CS cheat menu.
- A cluttered screen: too many HUD elements on by default, frames around everything, explanatory text.
- Animation that slows the player down: menus that take longer than a frame or two to become usable.
- Any unfair feature (section 9).

## 2. Style

Minimal and strongly rounded. The exact tokens, components and rejected ideas live in [DESIGN.md](../DESIGN.md); this section is the short version.

- Colors: obsidian base, translucent panels with 16 px blur, quartz for anything that is on, ash for off, lava only for switches, the slider fill and focus, blood only for damage.
- Font: Rubik (OFL), a bold sans with softly rounded corners. 800 logo, 700 titles and on states, 500 labels, 400 body. It ships inside the mod.
- Shape: radii 24 / 16 / 8 and pills. No borders, no shadows, no glow.
- State: a module that is on is a filled quartz pill with dark bold text. There are no checkboxes, side bars or dots.
- Icons: one set on a 20 grid, 2 px stroke, round caps and joins.
- Motion: one 120 ms curve. Only fills, the switch knob and the overlay opening move.

## 3. The signature: cooldown ring

The crosshair is a thin ring that fills clockwise as the attack recharges, so you see when a hit lands at full strength without looking away from the target. Settings open under the module as one rounded card, so the list never jumps to another pane.

## 4. Components

Built from the catalog in [DESIGN.md](../DESIGN.md): module pill, settings card, switch, segment, tuning row (the whole pill is the slider), rail tab, key chip, menu pill and the big Play card. A new element reuses them before anything new is drawn.

## 5. HUD

### Elements

| Group | Element | Shows | Default |
| --- | --- | --- | --- |
| System | Watermark | `unique`, fps, ping, session time, live marker in streamer mode | on, top right |
| System | Module list | Enabled modules as wide words, right aligned, sorted by width. No bars, no rainbow | on, under the watermark |
| System | Binds | Bound modules and their keys | off |
| World | Coordinates | XYZ, facing, biome, day number and time | on, top left |
| World | Waypoints | Name and distance on screen; list in the overlay | off |
| World | Minimap | Square, rounded 8, north up or rotating | off |
| World | Outlines | Dropped items and the block you look at, in lava | off |
| Combat | Armor | Four rows: piece, durability bar, number; red under 10% | on, bottom left |
| Combat | Effects | Chips with name and time left | on, next to armor |
| Combat | Target lock | Corner brackets on the last player you hit | on |
| Combat | Target card | Name, distance, HP, combo count | on, beside the brackets |
| Combat | Crosshair | Custom shape, size, gap, color | off (vanilla) |
| Stream | Streamer mode | Hides player names and the server address on screen; shows "live" in the watermark | off |
| Stream | Now playing | Current track from the system media session | off |

The vanilla hotbar, hearts and hunger stay as they are, drawn with our render where possible.

### Editor

Free placement: the player starts from the defaults above and moves anything.

- Opened from the overlay (Edit layout). The game stays visible, every element gets a dashed outline.
- Drag to move. Elements snap to the 4 px grid, screen edges, the center lines and other elements; a thin lava guide shows while snapping.
- Scroll over an element to scale it (50% to 200%). Right click for its settings.
- Positions are stored as an anchor (nearest corner or center) plus an offset, so layouts survive a resolution change.
- Layouts belong to the profile (PvP, SMP, Stream).

### In a fight

The HUD reacts to hits only (section 2, Motion). It does not hide or dim anything by itself.

## 6. In-game overlay

Opens on Right Shift over the running game. The game never pauses.

- One window, about 60% of the screen, centered. The game behind it is blurred and darkened.
- Left: the tab rail, one tile per category (HUD, World, Combat, Stream), Settings pinned to the bottom.
- Top: category title, search across all modules and settings, profile chip.
- Body: the module column (each module a word, on or off), and the settings pane of the selected module: bind, then its settings in the order they are written.
- Bottom of the pane: Move HUD (opens the layout editor).
- Esc or Right Shift closes it.

Nothing in the overlay is written by hand: categories, modules, binds and settings all come from the module system (section 8).

## 7. Main menu

- Intro: the Unique logo animates in on launch, once. The logo and its animation come from a Blender file (to be supplied). Needs from it: under 1.5 s, exported as a frame sequence or video with alpha at 512×320, last frame usable as a still. Skippable with any key.
- Background: a live shader scene behind everything. Several to pick from with thumbnails in the bottom right. A static image fallback when shaders are off or the GPU is weak.
- Left half: "What changed", the visual changelog by version. Each line is area + one sentence.
- Right side: logo, then the entries as verbs: Play online (with the last server), Play offline, Open Unique, Change settings, Quit. No boxes: the hovered entry stands wide.
- Bottom left: version line.

## 8. Module system

Modules and categories are declared once and everything else follows.

A new module is one class in `dev.unique.module.impl` (or a sub-package):

```java
@ModuleInfo(name = "Zoom", category = Category.WORLD, key = GLFW.GLFW_KEY_C)
public class Zoom extends Module {
    final NumberSetting factor = new NumberSetting("Factor", 4, 2, 10, 0.5);
    final BoolSetting smooth = new BoolSetting("Smooth", true);
}
```

At startup `ModuleManager` finds every `@ModuleInfo` class there and creates it. From that the module gets, with no other code:

- an entry in the overlay under its category, with its settings in the order they are written;
- a bind (toggle or hold), from `key` or unbound;
- a line in the module list (unless `hiddenInList = true`);
- saving and loading in profiles (`config/unique/profiles/<name>.json`).

A new category is one line in `Category`. The overlay builds its rail from that enum.

Setting types: `BoolSetting`, `NumberSetting`, `ModeSetting`, `ColorSetting`, `BindSetting`. Any setting can show only when another is set: `.visibleWhen(hitFlash::on)`.

## 9. Fair play

Unique borrows the look of a cheat menu and nothing else. It never adds:

- aim assist, auto-clicking, reach, velocity changes, or anything that acts for the player;
- seeing through walls (ESP, tracers, x-ray), or showing anything the vanilla client would not show at that moment;
- movement changes (fly, speed, no-fall), or packet tricks.

Target lock and outlines only mark what is already on screen.

## 10. Open items

- The logo and its Blender animation.
- The shader backgrounds themselves (how many, which scenes).
- Custom crosshair shapes.
- Icons for the rail and the armor rows (the mockups use placeholders).
