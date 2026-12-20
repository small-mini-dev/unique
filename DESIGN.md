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
### Category list
- Icon + label + module count. One glass-hi highlight slides to the selected category (220 ms). Settings pinned to the bottom.
### Module tile (charge tile)
- 112 px tile in a 3-column grid: round icon top left, name bottom left, key top right. Turning on charges the tile: an orange tint fills it from the bottom up (280 ms) and the icon circle turns solid orange. Off: plain glass, dim text. Hover lifts 2 px. Click toggles, right click selects it and opens its settings.
### Settings pane
- Icon + module name, then 40 px rows: label dim, value white. Number = 4 px track, on/off = small orange switch. The rows fade up when another module is selected.
### Icons
- 20 grid, 1.8 stroke, round caps and joins. Categories: hud, world, combat (sword), stream, gear. Modules have their own glyph.
### HUD
- Four things: watermark pill, text list of modules on, target card with an HP line, armor numbers. Crosshair = cooldown ring.
### Main menu
- Logo, four words. Hover slides a word 6 px right and turns it white. One small glass card with the latest change.

## Signature ledger
- Cooldown ring: the crosshair fills as the attack recharges (HUD).
- Charge tiles: a module fills with orange from the bottom when it turns on (overlay).

## Decisions and rejections
- 2026-12-20, rejected: Inter, because it is the stock AI font.
- 2026-12-20, rejected: side bars and checkboxes on enabled modules, because they are added markers.
- 2026-12-20, rejected: Mona Sans width-axis words, square rune icons, live seam: too busy.
- 2026-12-20, rejected: quartz pills, icon rail, search, solid Play card: still too many elements for the user, who wants few elements, transparency and light motion.
- 2026-12-20, rejected: the 400 px list-only overlay with text tabs, because it was too small and had no icons.
- 2026-12-20, rejected: SF Pro, because its license forbids shipping it; Rubik is the user's pick.

## Sources
- docs/mockups/unique.html | 5db9e2508f46
