# DESIGN.md: style memory

Maintained by the original-design skill. Read before designing; update right after each approved element. The full plan is in `docs/visual-base.md`.

## Status
- Last full scan: 2026-12-20
- Tier of the last task: large (restyle after feedback on icons, fonts and on-state bars)

## Fingerprint
- Palette: obsidian base, lava accent for what the player controls, soul-fire turquoise for numbers only, blood for damage only. Taken from the game world, not a neon template.
- Type: Mona Sans (variable, wdth 75–125, wght 200–900) for everything; Hubot Sans only for the wordmark and the big logo. Tabular figures for numbers.
- Shape and space: radii 8 (windows) / 4 (controls, tiles) / 2 (key chips, swatches). 4 px grid. 1 px `line` borders. No shadows except a soft text shadow on HUD words drawn straight over the world.
- Motion: one curve, 120 ms. Only the on/off word change, the overlay opening, the target lock snap and the hit flash move.
- Voice: plain verbs. "Lock", "Show HP", "Play online". No captions under anything.
- System: accent rule below. One intensity level: flat panels with blur, one seam, no glow, no gradient on UI.
- Vocabulary: CS cheat-menu grammar (tab rail, module column, settings pane, seam on top), rune-grid icons, live seam, words that stand wide when on.
- Mood: precise, forged, nocturnal.

## Tokens
Mockup CSS `docs/mockups/unique.html` (`:root`) and Java `src/main/java/dev/unique/gui/Palette.java`.

| Token | Value | Role |
| --- | --- | --- |
| obsidian | `#110D17` | base, inputs, slider track |
| panel | `rgba(22,17,30,.84)` + blur 12 | windows and HUD cards |
| panel-solid | `#18121F` | panel when blur is off |
| raised | `#211A2C` | selected row, selected tab tile |
| line | `#2F2640` | borders, empty seam, separators |
| quartz | `#EDE7EF` | text that is on or primary |
| ash | `#9A90A6` | text that is off, labels (6.0:1 on panel) |
| lava | `#FF8F4A` | accent |
| soul | `#5FE0D8` | numbers only (11.5:1 on panel) |
| blood | `#FF4D6A` | low durability, target HP, lock brackets, hit flash (5.7:1) |

Accent rule: lava marks only the live seam, the selected tab glyph, the slider fill and needle, and focus outlines. It never marks an on module: words do that.

## Component catalog
### Word state (the core rule)
- Where: every module name, every on/off setting, every mode option, main menu buttons.
- Anatomy: the label itself. Off = Mona Sans wdth 78, wght 420, ash. On = wdth 125, wght 720, quartz.
- States: off, on, hover (off word turns quartz, stays narrow), focus (2 px lava outline on the row), selected row (raised fill under it).
- Use when: anything that is on or off. Don't use when: a value has more than two states and needs a number (use a tuning row).
### Window
- Panel + 1 px line border, radius 8, 2 px live seam on top that measures something real or stays empty.
### Tuning row
- Whole row is the slider: label left, soul value right, lava-soft fill and 2 px lava needle. Drag anywhere, arrows ±5.
### Rail tab
- 32 px tile with a rune-grid icon. Selected: the tile fills raised and the glyph turns lava. No side bar.
### Rune-grid icons
- 16-unit grid, 1.75 stroke, square caps, miter joins, only 0/45/90 degree lines, one chamfered corner each. Set: hud, world, combat, stream, gear, head, chest, legs, feet, cross.
### Key chip
- Mona Sans 600 11 px, 1 px line border, radius 2.

## Signature ledger
- Live seam: the top line of every window measures something (cooldown, HP, time of day) (all windows). System-level motif.
- Words stand wide when on, via the width axis (overlay, HUD module list, main menu).

## Decisions and rejections
- 2026-12-20, rejected: Inter everywhere, because it is the stock AI font and has no character.
- 2026-12-20, rejected: lava side bar next to enabled modules and filled checkboxes, because they are added markers, not the item changing.
- 2026-12-20, rejected: stock line icons and letter placeholders (H, C, L, B), because they look like any template. Replaced by the rune-grid set.
- 2026-12-20, rejected: near-black with one neon accent. Replaced by world colors (obsidian, lava, soul fire).
- 2026-12-20, rejected: filled lava "Edit layout" button, because it outshouted the module list. Now a quiet outlined "Move HUD".
- 2026-12-20, rejected: Hubot Sans for numbers, because its zero reads like a theta at small sizes.

## Sources
- docs/mockups/unique.html | 2b8a30004011
- src/main/java/dev/unique/gui/Palette.java | 519411d5d89c
- src/main/java/dev/unique/gui/OverlayScreen.java | 43d962d63e65
