# DESIGN.md: style memory

Maintained by the original-design skill. Read before designing; update right after each approved element. The full plan is in `docs/visual-base.md`.

## Status
- Last full scan: 2026-12-20
- Tier of the last task: large (third restyle: minimal, strongly rounded, bold rounded font)

## Fingerprint
- Palette: obsidian base, quartz for anything that is on or primary, ash for off, lava only for switches, the slider fill and focus, blood only for damage.
- Type: Rubik (OFL, 400–800): a bold sans with softly rounded corners, close to SF Pro Bold. 800 for the logo, 700 for titles and on states, 500 for labels, 400 for body. Tabular figures for numbers.
- Shape: strongly rounded. Radii 24 (windows, big buttons) / 16 (cards, tabs) / 8 (chips) / pill (rows, controls). No borders, no shadows.
- Space: 4 px grid. Module rows 48 px.
- Motion: one curve, 120 ms. Only fills, the toggle knob and the overlay opening move.
- Voice: plain verbs. "Lock", "Show HP", "Play online". No captions.
- System: one intensity level. Flat translucent fills with 16 px blur, nothing glows.
- Vocabulary: CS cheat-menu grammar (tab rail, module list, settings under the module), pills, the cooldown ring.
- Mood: calm, soft, confident.

## Tokens
Mockup CSS `docs/mockups/unique.html` (`:root`) and Java `src/main/java/dev/unique/gui/Palette.java`.

| Token | Value | Role |
| --- | --- | --- |
| obsidian | `#110D17` | base, inputs, tracks, text on quartz (15.8:1) |
| panel | `rgba(24,18,31,.82)` + blur 16 | windows and HUD cards |
| panel-solid | `#18121F` | panel when blur is off |
| raised | `#241C30` | settings block, search, hover |
| quartz | `#EDE7EF` | on states, primary text, the Play button |
| ash | `#9A90A6` | off states, labels (6.0:1 on panel) |
| lava | `#FF8F4A` | switch on, slider fill, focus outline |
| blood | `#FF4D6A` | low durability, target HP, lock brackets (5.7:1) |

## Component catalog
### Module pill (state rule)
- The whole row is a 48 px pill. Off: no fill, ash 500. On: quartz fill, obsidian 700. Hover: raised fill. The state is the item itself, no bar, dot or checkbox.
### Settings block
- Opens under the selected module as a raised card, radius 24. Rows 36 px: label ash, control right.
### Switch, segment, tuning row
- Switch: 40×24 pill, lava when on. Segment: pill track, the current option is a quartz pill. Tuning row: the whole 36 px pill is the slider, lava fill at 28%.
### Rail tab
- 44 px tile, radius 16. Selected: quartz fill, obsidian icon.
### Icons
- 20 grid, 2 px stroke, round caps and joins, built from rounded shapes. Set: hud, world, combat, stream, gear, helmet, chestplate, leggings, boots.
### Main menu
- One big quartz Play card (88 px, radius 24) is the hero, the other entries are 48 px pills, Quit is plain text.

## Signature ledger
- Cooldown ring: the crosshair is a ring that fills as the attack recharges (HUD).
- Settings open under the module as one rounded card (overlay).

## Decisions and rejections
- 2026-12-20, rejected: Inter, because it is the stock AI font.
- 2026-12-20, rejected: lava side bar and checkboxes next to enabled modules, because they are added markers.
- 2026-12-20, rejected: Mona Sans width-axis words, square rune icons and the 2 px live seam, because the user wanted something more minimal and strongly rounded.
- 2026-12-20, rejected: SF Pro, because its license forbids shipping it in the mod; Rubik is the free look-alike the user picked.
- 2026-12-20, rejected: Hubot Sans, because its zero reads like a theta.

## Sources
- docs/mockups/unique.html | 16fcacfbfb85
- src/main/java/dev/unique/gui/Palette.java | e3ed1c181853
