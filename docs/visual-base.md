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
- One idea that is clearly ours: the live seam (section 3).

### Anti-goals (the client fails if any of these happen, even when everything works)

- Rainbow or RGB anything: module list, accent line, outlines.
- Looking like Lunar, Feather or Badlion, or a reskin of a real CS cheat menu.
- A cluttered screen: too many HUD elements on by default, frames around everything, explanatory text.
- Animation that slows the player down: menus that take longer than a frame or two to become usable.
- Any unfair feature (section 9).

## 2. Style

### Palette

The colors come from the game world: obsidian, lava, soul fire.

| Token | Value | Use |
| --- | --- | --- |
| `obsidian` | `#110D17` | Base, inputs, slider tracks |
| `panel` | `rgba(22,17,30,.84)` + blur 12 px | Every window and HUD card |
| `panel-solid` | `#18121F` | Same, when blur is off or unsupported |
| `raised` | `#211A2C` | Selected row, selected tab tile |
| `line` | `#2F2640` | 1 px borders, empty seam, separators |
| `quartz` | `#EDE7EF` | Text that is on or primary |
| `ash` | `#9A90A6` | Text that is off, labels |
| `lava` | `#FF8F4A` | The accent |
| `soul` | `#5FE0D8` | Numbers only: fps, ping, coordinates, HP, distances, slider values |
| `blood` | `#FF4D6A` | Low durability, target HP seam, lock brackets, hit flash. Nothing else |

The accent rule: lava marks the live seam, the selected tab glyph, the slider fill and needle, and the focus outline. It never marks an on module. The word itself does that (section 4).

The magic-tech split: lava is the rune side (warm, what you control), soul fire is the machine side (cold, read-only numbers). They never swap roles.

All text pairs pass WCAG AA on `panel-solid`: ash 6.0:1, soul 11.5:1, blood 5.7:1, quartz 15.1:1.

### Type

- Mona Sans (OFL, variable: width 75–125, weight 200–900) for all text. Hubot Sans, its geometric sibling, only for the wordmark and the main menu logo.
- The width axis carries state: off words are narrow and light, on words are wide and heavy (section 4).
- Numbers use tabular figures in Mona Sans. Hubot Sans is kept away from numbers because its zero reads like a theta at small sizes.
- Sizes at 1080p: 12 px text, 13 px module rows, 16 px overlay title, 24 px main menu, 56 px logo.
- No uppercase micro-labels, no letter-spaced headings.
- The fonts ship inside the mod (assets/unique/font), so nothing depends on the system or the network.

### Icons

One rune-grid set: 16-unit grid, 1.75 stroke, square caps, miter joins, only 0, 45 and 90 degree lines, one chamfered corner per icon. Current set: HUD, World, Combat, Stream, Settings, helmet, chestplate, leggings, boots, crosshair. No stock icon packs, no emoji, no Unicode glyphs, no letters standing in for icons.

### Shape, space, blur

- Radii: 8 px windows, 4 px controls and tiles, 2 px key chips and swatches. No other radii.
- Spacing on a 4 px grid. Module rows 32 px, setting rows 28 px.
- Borders are 1 px `line`. No shadows, except a soft text shadow on HUD words that sit straight on the world.
- Blur is light (12 px) and only behind panels. The overlay also blurs and darkens the game behind it.

### Motion

Four things move, and nothing else:

1. The overlay opens: the seam draws left to right in 80 ms, then the window fades in under it in 60 ms. Closing is instant.
2. The target lock snaps from a wide bracket onto the target. Speed is a setting.
3. A hit: brackets and the target card seam flash `blood` for 120 ms and the card shifts 1 px. No screen shake.

4. A word switching on or off changes width and weight in 120 ms.

Everything uses one curve (fast out, soft landing, 120 ms). With reduced motion on, all three become instant.

## 3. The signature: live seam

Every window has a 2 px line along its top edge, like the accent line of a CS cheat menu. In Unique the line is never decoration: it always measures something real.

| Where | What the seam measures |
| --- | --- |
| Watermark | Attack cooldown (setting: cooldown, session hour, or nothing) |
| Target card | Target HP, in `blood` |
| Armor card | Lowest durability piece |
| Overlay window | In-game time of day |
| Main menu changelog | Full when there is something new since your last launch, empty once read |
| Binds card | Empty: binds have nothing to measure |

If a new window has nothing real to measure, its seam stays empty (`line` color). Never fill it for looks.

## 4. Components

Everything on screen is built from these. A new element reuses them before anything new is drawn.

| Component | Anatomy | States |
| --- | --- | --- |
| Word state | The label itself. Off: width 78, weight 420, `ash`. On: width 125, weight 720, `quartz`. 120 ms between them | off, on, hover (off word turns `quartz`, stays narrow), focus (2 px lava outline on the row). No checkbox, no side bar, no dot |
| Window | `panel` + 1 px `line` border + seam on top, radius 8 | normal; blur off → `panel-solid` |
| Module row | Word state + bind key on the right in `ash` | selected (settings open): `raised` fill under the row |
| Mode choice | All options in a row as words; the current one is on | same as word state |
| Tuning row (slider) | The whole row is the slider: label left, value right in `soul`, fill in 16% lava with a 2 px lava needle | drag anywhere on the row; arrow keys ±5; focus outline |
| Color swatch | 24×12 chip at the end of a row, radius 2 | click opens the picker window |
| Key chip | Key name, 1 px border, radius 2 | listening: text turns lava and reads "press a key" |
| Tab tile (rail) | 32 px tile with a rune-grid icon | off `ash`; hover `quartz`; selected: the tile fills `raised` and the glyph turns lava |
| Menu entry | A 24 px verb on the background, no box | the hovered or last-used entry is on (word state) |
| Quiet button | 1 px `line` border, icon + verb in `ash` | hover: `quartz`. There is no filled button: nothing should outshout the modules |

Every label is a verb or a plain noun the player already knows: "Lock", "Show HP", "Play online", "Move HUD".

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
| Combat | Target card | Name, distance, HP, combo count; seam = HP | on, beside the brackets |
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
- Left half: "What changed", the visual changelog by version. Each line is area + one sentence. The seam fills when something is new since the last launch.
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
