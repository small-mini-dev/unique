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
- Top: Home, a hairline, then module categories (Combat, World, Movement) with icon + count. Bottom group after a gap: HUD, Streamer mode, Settings. One glass-hi highlight slides to the selected item (220 ms); the view fades up.
### Home
- Head + name + server and ping. Profile switch (PvP / SMP / Stream) with a sliding pill. Pinned modules as small charge tiles. Key map: a mini keyboard where bound keys are tinted orange and show the module on hover, with a bind list under it. Session numbers: played, hits, accuracy, best combo.
### Module tile (charge tile)
- 112 px tile in a 3-column grid: round icon top left, name bottom left, key top right. Turning on charges the tile: an orange tint fills it from the bottom up (280 ms) and the icon circle turns solid orange. Off: plain glass, dim text. Hover lifts 2 px. Click toggles, right click selects it and opens its settings.
### Settings pane
- Icon + module name, then 40 px rows: label dim, value white. Number = 4 px track, on/off = small orange switch. The rows fade up when another module is selected.
### Icons
- 20 grid, 1.8 stroke, round caps and joins. Sidebar: home, combat (sword), world (globe), movement (runner), hud (screen), streamer mode (eye crossed out), settings (gear). Modules have their own glyph.
### HUD (14 elements, all optional)
- Corners hold everything, the center stays clear except the ring and the lock. Top left: world card (XYZ, biome, day and time), round minimap, effect pills (an ending effect pulses). Top center: compass tape with waypoint dots and the next waypoint name. Top right: watermark (fps, ping, server, session, pulsing LIVE in streamer mode) and the module list (names fade in one by one). Center: cooldown ring, red lock brackets, target card (name, distance, HP line, combo), damage numbers that rise and fade. Bottom left: held item with durability, armor with icons (low piece turns red). Bottom right: now playing card and keystrokes with CPS (pressed keys turn light).
### HUD page in the menu
- Same charge tiles in a 4-column grid, one per element, "Move elements" opens the free editor. The pane shows the selected element: switches, opacity, scale.
### Main menu
- Logo, four words. Hover slides a word 6 px right and turns it white. One small glass card with the latest change.

## Signature ledger
- Cooldown ring: the crosshair fills as the attack recharges (HUD).
- Charge tiles: a module fills with orange from the bottom when it turns on (overlay).
- Key map: a mini keyboard on Home shows which keys do something (overlay Home).

## Decisions and rejections
- 2026-12-20, rejected: Inter, because it is the stock AI font.
- 2026-12-20, rejected: side bars and checkboxes on enabled modules, because they are added markers.
- 2026-12-20, rejected: Mona Sans width-axis words, square rune icons, live seam: too busy.
- 2026-12-20, rejected: quartz pills, icon rail, search, solid Play card: still too many elements for the user, who wants few elements, transparency and light motion.
- 2026-12-20, rejected: the 400 px list-only overlay with text tabs, because it was too small and had no icons.
- 2026-12-20, rejected: SF Pro, because its license forbids shipping it; Rubik is the user's pick.

## Sources
- docs/mockups/unique.html | 00a893f0ae39
