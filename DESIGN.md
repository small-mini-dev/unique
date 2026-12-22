# DESIGN.md: style memory

Maintained by the original-design skill. Read before designing; update right after each approved element. The full plan is in `docs/visual-base.md`.

## Status
- Last full scan: 2026-12-20
- Tier of the last task: large (fourth restyle: few elements, transparency, light motion, very simple)

## Fingerprint
- Principle: as few elements as possible. If something can be text, it is text. One surface type (frosted glass), one motion (fade up 6 px), one accent.
- Palette: white text at two opacities (text, dim), frosted glass at 8% and 14% white, orange accent only for "on", red only for damage.
- Type: Rubik (OFL). 700 for the logo, titles and names, 500 for everything else. Tabular figures for numbers.
- Shape: radii 20 (glass panels) / 12 (rows) / pill. No borders, no shadows.
- Motion: 180 ms ease-out for color and position, 240 ms for opening settings, 320 ms fade up when a panel appears. Reduced motion turns all of it off.
- Voice: one or two words. No captions, no icons where a word is clear.
- Mood: light, quiet, clear.

## Tokens
Mockup CSS `docs/mockups/unique.html` (`:root`) and Java `src/main/java/dev/unique/gui/Palette.java`.

| Token | Value | Role |
| --- | --- | --- |
| glass | `rgba(255,255,255,.08)` + blur 20 | every panel |
| glass-hi | `rgba(255,255,255,.14)` | selected tab, tracks, hover |
| text | `#F4F1F6` | on, names, values (14:1 on the darkest scene) |
| dim | text at 62% | off, labels (5.7:1) |
| accent | `#FF8F4A` | the "on" dot, focus outline |
| hurt | `#FF4D6A` | target HP, low armor |

## Component catalog
### Overlay window
- 960×528 glass window in three columns: categories (200 px) | module tiles | settings pane (272 px). Hairline dividers at 6% white.
### Sidebar
- Top: Home, a hairline, then Combat, World, Movement and Misc. Misc contains interface preferences such as reduced motion. Bottom group after a gap: HUD, Streamer mode, Presets, Checkpoints, Settings. The glass-hi highlight follows the selected 36 px row.
### Home
- Head + name + server and ping. Profile switch (PvP / SMP / Stream) with a sliding pill. Pinned modules as small charge tiles. Key map: a mini keyboard where bound keys are tinted orange and show the module on hover, with a bind list under it. Session numbers: played, hits, accuracy, best combo.
### Module tile (charge tile)
- 112 px tile in a 3-column grid: round icon top left, name bottom left, key top right. Turning on charges the tile: an orange tint fills it from the bottom up (280 ms) and the icon circle turns solid orange. Off: plain glass, dim text. Hover lifts 2 px. Click toggles, right click selects it and opens its settings.
### Settings pane
- Icon + module name, then 40 px rows: label dim, value white. Number = 4 px track, on/off = small orange switch. The rows fade up when another module is selected.
### Icons
- 20 grid, 1.8 stroke, round caps and joins. Sidebar: home, combat (sword), world (globe), movement (runner), misc (sliders), HUD (screen), streamer mode (eye crossed out), presets (stacked layers), checkpoints (flag), and settings (gear). Modules have their own glyph.
### HUD (13 elements, all optional)
- Approved and kept: world card (XYZ, biome, day and time), compass tape with waypoints, now playing card, hotbar.
- Real Minecraft item sprites (8x8 pixel art, crisp) sit in 32 px slots with a count and a durability line. This is what keeps the HUD from feeling sterile.
- Watermark: Unique's supplied mark in an orange badge, FPS, ping as signal bars, server, red LIVE pill in streamer mode.
- Module list: small frosted pills use the same 0x60211C2C tint and blur as the rest of the HUD, with a name and active-accent dot. They slide in from the right and share the existing frame blur.
- Minimap: a round frosted surface with faint terrain, cardinal labels, a player arrow, waypoint and last target.
- Effects: potion sprite inside a ring that drains with the time left; the last 10 seconds pulse.
- Target card: elongated 300×84 reference pixels. A real player head sits inside an open U health contour, echoing Unique's mark. Name and large current HP sit beside maximum HP and unit. No distance. Health changes ease for 450 ms; lost contour segments crumble into small chips that fall, shrink and fade within 700 ms. Healing emits no debris; reduced motion resolves immediately. Orange remaining health, warning pink below 20%. Same 0x60211C2C glass tint and screen-space blur as the other HUD elements. Placement: Screen is fixed; Entity is a camera-facing card beside the target, following interpolated movement with a 1.25-block world width and perspective size. Shared HUD blur avoids additional full-screen passes when the card scales.
- Damage number: rises and fades above the target.
- Held item: sprite slot, name, durability bar. Armor: four sprite slots with durability lines; a piece under 10% gets a pulsing red outline.
- Inventory: 9x3 grid of sprite slots, bottom right. The 134.4 × 48 px panel is 40% of the original width and height.
- Removed: cooldown ring, keystrokes.
### HUD page in the menu
- Same charge tiles in a 4-column grid, one per element, "Move elements" opens the free editor. The pane shows the selected element: switches, opacity, scale.
### Presets and Checkpoints
- Presets pairs a scrollable config list and save form with a spatial HUD preview and enabled module names. Hovering or focusing a config inspects it; activating the row applies it. PvP, SMP and Stream are shared with Home. Named configs save module states, HUD visibility and switches in local storage.
- Checkpoints sits directly above Settings. Its two-column layout shows saved points and a compass preview with a pin, distance and tracking state. Hovering or focusing inspects a sample point; activating its row tracks it or clears tracking.
### Main menu
- A moonlit block landscape spans the title screen. The supplied Unique mark sits beside the wordmark and also brands the overlay and HUD. The translucent buttons use a 16 px backdrop blur. Their surfaces grow 3.5% on hover and shrink 3% while pressed, with a fixed click target. The design changelog lists revisions on the right.

### Native renderer
- Java/Yarn adaptation of Noamm9/NVGRenderer at f4e8272, with NanoVG 3.3.3 and bundled static Rubik 500/700. The source and licensing are recorded in docs/renderer.md. Shapes and text use the NanoVG picture-in-picture pass. Backdrop blur remains a separate effect.

## Signature ledger
- Item sprites in glass slots (HUD).
- Charge tiles: a module fills with orange from the bottom when it turns on (overlay).
- Choice lists: the same imported ChoiceList opens module mode options with right click and theme choices below the config preview in Presets. Outer radius 12 and row radius 9, translucent 0x78211C2C tint, backdrop brightness .5; current selection has a circular accent marker. Escape/outside click cancels.
- Key map: a mini keyboard on Home shows which keys do something (overlay Home).
- Presets: each config can be identified by the arrangement of its HUD elements in a miniature viewfinder.
- Checkpoints: the selected point shifts along a compass strip at the same relative position as its HUD marker.

## Decisions and rejections
- 2026-12-20, rejected: Inter, because it is the stock AI font.
- 2026-12-20, rejected: side bars and checkboxes on enabled modules, because they are added markers.
- 2026-12-20, rejected: Mona Sans width-axis words, square rune icons, live seam: too busy.
- 2026-12-20, rejected: quartz pills, icon rail, search, solid Play card: still too many elements for the user, who wants few elements, transparency and light motion.
- 2026-12-20, rejected: the 400 px list-only overlay with text tabs, because it was too small and had no icons.
- 2026-12-20, rejected: cooldown ring and keystrokes (user removed them); the first full HUD was too clean, so items became real sprites.
- 2026-12-20, rejected: SF Pro, because its license forbids shipping it; Rubik is the user's pick.

### Appearance and interaction
- Presets contains a compact Theme row below its HUD preview, with Original (orange), Mint and Lilac accent themes. Settings keeps Minecraft options. Glass, Rubik typography and geometry remain consistent. Theme is part of the Interface module's normal config data; color samples are actual circles.
- Module activation occurs once on release inside the original hit region. Pressing outside or releasing outside cancels. Visual hover grows to 1.035, held press shrinks to .97, and release returns to hover. The former hover lift is removed.
- Opening the overlay reveals it upward by 6 logical pixels over 220ms; pointer coordinates follow the same transform. Reduced motion resolves immediately.
- Shared components are imported from gui.component: ChoiceList for options, PointerCapture for activation, MenuOpening for reveal, and existing TileMotion/ButtonMotion for feedback. Theme owns accent definitions centrally.
- Home keyboard uses imported KeyboardMap: equal square keys and gaps, each row centered on one axis. PlayerAvatar uses the actual skin and hat layers, nearest sampling and rounded clipping, shared with the Target HUD. Charge fills clip in local floating-point coordinates; full charge draws the whole rounded shape without a screen-space seam.
- A hold key temporarily overrides a module and restores its previous manually selected state on release. Idle hold binds do not reset manually activated Home tiles such as Zoom.

## Sources
- docs/mockups/unique.html | a1274f76713b
- docs/mockups/assets/unique-mark.png | 07c7f1e381b9
