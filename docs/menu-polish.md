# Menu interactions and appearance

Design Read: ENERGY 2 / RHYTHM 2 / MOTION 1. Existing frosted glass, Rubik 500/700, generous spacing and restrained accent feedback remain the direction.

SCAMPER placement options: adapt Settings into an Appearance section (chosen because appearance belongs there); add a Themes category (rejected because it expands navigation for one preference); combine themes with Presets (rejected because choosing an accent and loading a full config are different actions).

Six Hats review: the screenshot identifies the unblurred module-list pill; settings need discoverable choices; opening motion must not shift input regions; themes must save through existing configs; reuse avoids inconsistent dropdown behavior; runtime interaction checks decide completion.

## Result

- Module-list pills now use the same frosted surface as coordinates/compass/target HUD and reuse the single shared blur image.
- Right-click a module mode row to open its options as a glass list. Select with a click or arrows and Enter; Escape/outside click cancels. Lists stay within the menu and scroll for longer choices. Left-click cycling remains available.
- Settings > Appearance > Theme provides Original, Mint and Lilac accent themes. Materials, neutral colors, typography and layout remain consistent. Interface settings serialization stores the selected theme in configs. The reference uses its own local storage.
- Module activation is captured on press and committed once on release inside the original hit region. Release outside cancels; right click selects settings without toggling. Home pins share this behavior. Tile feedback uses the existing button scale: hover 1.035, held .97, release returns to hover. The former vertical hover lift is removed.
- The overlay reveals upward by 6 logical pixels over 220ms. Input coordinates use the same inverse translation. Reduced motion resolves immediately.

## Reusable imports

`gui.component.ChoiceList` owns mode/theme dropdown rendering, input, focus, cancellation and scrolling. `PointerCapture<T>` owns a press/release pair. `MenuOpening` owns the reveal. `TileMotion` composes the existing `ButtonMotion` with module charge feedback. `gui.Theme` owns the accent definitions; `Palette` distributes active tokens.

Example: import `ChoiceList`, instantiate it once, call `open(mode, rowBounds, menuBounds)`, then delegate draw/input to it. The settings screen and module pane use the same implementation.

The new list's darker glass is purposeful: choices overlap other controls and must stay readable. Its 0xC9211C2C surface with backdrop brightness .38 and 8% selection fill gives the selected Original accent 4.80:1 contrast even against a white source image; Mint 6.61:1, Lilac 5.20:1 and normal text 9.71:1. Existing translucent HUD text remains scenery dependent, as requested by the user.

## Validation

Headless checks cover release cancellation, mismatched mouse buttons, duplicate releases, tab-change cancellation, list bounds, pointer/keyboard selection, Escape, scrolling, theme token consistency/fallback and reduced-motion reveal. Existing motion tests now cover tile press feedback.

Minecraft runtime assertions exercised actual OverlayScreen pointer/key handlers in an isolated test-world copy: no toggle on press, cancellation outside, one toggle on valid release, no repeat on duplicate release, right-click mode list, selecting an option, three themes, config serialization, reduced motion and GUI scales 2/3. Real framebuffer screenshots cover all these states and the blurred module-list pill.

The HTML reference was exercised in Edge with actual mouse/key events: right-click choices, Escape, press cancellation, activation, themes, persisted theme after navigation, keyboard selection, reduced motion and 390px layout. Product source was edited directly. Test-only entrypoint and fixtures are excluded by the final clean build.

## Scoped antislop delivery gate

- R-02 PASS: added product copy contains no em dash.
- R-03 PASS: browser 390px reference has no horizontal overflow; native GUI scales 2 and 3 inspected.
- R-17 PASS: new theme and option values are actual supported values; no statistics added.
- R-18 PASS: no testimonials, fabricated people or avatars added.
- R-23 PASS: no new image assets; existing supplied brand artwork retained.
- R-24 PASS: Settings targets an actual Appearance view; no ghost navigation added.
- R-25 PASS: new choice-list contrast calculated above for all three accents and normal text; HUD transparency follows the explicit requested style.
- R-26 PASS: mode/theme controls exercised with pointer and keyboard; native Minecraft options opens the existing options screen.
- R-27 PASS: no modules retains its existing empty state; a mode cannot contain an invalid default; unknown theme falls back to Original.
- R-28 PASS: no FAQ introduced.
- R-32 PASS: lists use arrows, Enter, Escape and visible focus; Settings Enter opens themes; Tab cycles module settings.
- R-33 PASS: source edits made directly with apply_patch; scripts only verify, capture or copy source.
- R-34 PASS: no light/dark toggle introduced; all accent themes retain the existing material.
- R-35 PASS: native click-through and browser click-through passed; clean build runs all check entrypoints.
- R-36 PASS: no fabricated security, customer or performance claims introduced.
- R-37 PASS: existing client direction and explicit user requests guide layout and behavior.
- R-38 PASS: no fictional product content added.
- R-39 PASS: native controls have labels/focus; lists cancel and honor keyboard input; reduced motion resolves the reveal and tile feedback; HTML triggers/options have accessible names and 44px height.
- R-40 PASS: no layout-shifting media or third-party scripts added.
- R-01 PASS: no glow added; existing tile charge fill communicates enabled state.
- R-04 PASS: existing category icons retained; dropdown chevron identifies available options.
- R-06 PASS: existing Rubik hierarchy retained.
- R-07 PASS: no ornamental background pattern added.
- R-08 PASS: one dropdown chevron serves interaction discovery, not decoration.
- R-09 PASS: no decorative badge added; theme swatch identifies the current accent.
- R-10 PASS: user-requested glass stays consistent and shares one scene blur.
- R-12 PASS: no shadow added.
- R-13 PASS: no glow added.
- R-14 PASS: no feature-card grid added; settings remain rows driven by actual values.
- R-19 PASS: one opening reveal and bounded pointer feedback answer user actions.
- R-22 PASS: no generic illustration added.
- Dials PASS: ENERGY 2 / RHYTHM 2 / MOTION 1, expressed through quiet glass, grouped settings and short response motion.
- Dial consistency PASS: no idle animation or navigation expansion.
- Focal point PASS: current choice and active theme are explicit values.
- Whitespace PASS: Appearance groups theme separately from Minecraft options.
- Accent PASS: one active accent with damage pink retaining its semantic role.
- Identity PASS: existing Unique mark, glass, typography and charge feedback remain.
- Design Read PASS: existing direction and explicit dials precede implementation.
- C-1 PASS: each material, layout and motion decision has a written purpose above.
- C-2 PASS: scoped controls have tested behavior.
- C-3 PASS: Appearance contains actual theme choices; no filler sections.
- C-4 PASS: cancellation, keyboard, scrolling, reduced motion and scaled layout verified.
- C-5 PASS: no invented claims or product data.
- R-05 PASS: no marketing layout introduced.
- R-11 PASS: panel, row and small-dot radii retain their distinct roles.
- R-15 PASS: labels name actual settings and actions.
- R-16 PASS: no marketing buzzwords introduced.
- R-20 PASS: changes retain the client's existing visual identity.
- R-21 PASS: dark glass follows the user's established direction.
- R-29 PASS: neutral palette plus one selected accent and damage color.
- R-30 PASS: no unrelated product template copied.
- R-31 PASS: reasons for surface, placement, hierarchy and motion are stated above.
