# Menu interactions and appearance

Design Read: ENERGY 2 / RHYTHM 2 / MOTION 1. Existing frosted glass, Rubik 500/700, generous spacing and restrained accent feedback remain the direction.

SCAMPER placement options initially compared Settings, a separate Themes category and Presets. The user's follow-up explicitly chooses a discreet control in configs: native Theme now sits below the HUD preview in Presets, keeping its save form and list clear. No sidebar category is added.

Six Hats review: the screenshot identifies the unblurred module-list pill; settings need discoverable choices; opening motion must not shift input regions; themes must save through existing configs; reuse avoids inconsistent dropdown behavior; runtime interaction checks decide completion.

## Result

- Module-list pills now use the same frosted surface as coordinates/compass/target HUD and reuse the single shared blur image.
- Right-click a module mode row to open its options as a glass list. Select with a click or arrows and Enter; Escape/outside click cancels. Lists stay within the menu and scroll for longer choices. Left-click cycling remains available.
- Presets > Theme, below the HUD preview, provides Original, Mint and Lilac accent themes. Materials, neutral colors, typography and layout remain consistent. Interface settings serialization stores the selected theme in configs. Per the user's follow-up, the HTML reference is no longer synchronized for this refinement.
- Module activation is captured on press and committed once on release inside the original hit region. Release outside cancels; right click selects settings without toggling. Home pins share this behavior. Tile feedback uses the existing button scale: hover 1.035, held .97, release returns to hover. The former vertical hover lift is removed.
- The overlay reveals upward by 6 logical pixels over 220ms. Input coordinates use the same inverse translation. Reduced motion resolves immediately.

## Reusable imports

`gui.component.ChoiceList` owns mode/theme dropdown rendering, input, focus, cancellation and scrolling. `PointerCapture<T>` owns a press/release pair. `MenuOpening` owns the reveal. `TileMotion` composes the existing `ButtonMotion` with module charge feedback. `gui.Theme` owns the accent definitions; `Palette` distributes active tokens.

Example: import `ChoiceList`, instantiate it once, call `open(mode, rowBounds, menuBounds)`, then delegate draw/input to it. The settings screen and module pane use the same implementation.

The list now uses more rounded glass: outer radius 12, row radius 9, 0x78211C2C tint and backdrop brightness .5. White choice text plus a circular accent marker keeps the more transparent surface readable. The brightest-source contrast bound with an 8% row highlight is 5.68:1 for text. Existing translucent HUD text remains scenery dependent, as requested by the user.

Latest refinement: Home rows of equal keycaps share a center axis; PlayerAvatar clips the real skin and hat layers to rounded corners and uses a cached nearest-filtered GPU copy, without CPU readback. Charge fill clipping now uses local floating-point coordinates; full fill bypasses clipping so hover scale cannot leave an uncolored side strip. A temporary hold key restores the module's manual baseline, so Home Zoom survives idle menu ticks. ColorSetting previews and theme indicators use the shared true-circle swatch helper.

## Validation

Headless checks cover release cancellation, mismatched mouse buttons, duplicate releases, tab-change cancellation, list bounds, pointer/keyboard selection, Escape, scrolling, theme token consistency/fallback and reduced-motion reveal. Existing motion tests now cover tile press feedback.

Latest native refinements add 220 keyboard geometry assertions across four widths, plus hold-state regression checks for manual activation, temporary key holds, repeated idle releases and the screen/focus barrier. The clean build runs 13 check entrypoints. Runtime Home checks verify manually activated Zoom survives menu ticks. Avatar pixels stay on the GPU: a cached owned texture uses nearest filtering and is rebuilt when the game's source texture changes; cache images are deleted on renderer shutdown.

Minecraft runtime assertions exercised actual OverlayScreen pointer/key handlers in an isolated test-world copy: no toggle on press, cancellation outside, one toggle on valid release, no repeat on duplicate release, right-click mode list, selecting an option, three themes, config serialization, reduced motion and GUI scales 2/3. Real framebuffer screenshots cover all these states and the blurred module-list pill.

The HTML reference was exercised in Edge with actual mouse/key events: right-click choices, Escape, press cancellation, activation, themes, persisted theme after navigation, keyboard selection, reduced motion and 390px layout. Product source was edited directly. Test-only entrypoint and fixtures are excluded by the final clean build.

## Scoped antislop delivery gate

- R-02 PASS: added product copy contains no em dash.
- R-03 PASS: native GUI scales 2 and 3 inspected; keyboard keycaps stay inside four tested widths with centered rows. The earlier reference checks are historical; HTML was left untouched in this refinement at the user's request.
- R-17 PASS: new theme and option values are actual supported values; no statistics added.
- R-18 PASS: no testimonials, fabricated people or avatars added.
- R-23 PASS: no new image assets; existing supplied brand artwork retained.
- R-24 PASS: native Presets contains the Theme control and Settings retains Minecraft options; no ghost navigation added.
- R-25 PASS: choice-list text measures at least 5.68:1 under its brightest-source bound; circular markers retain the chosen accent. HUD transparency follows the explicit requested style.
- R-26 PASS: mode/theme controls exercised with pointer and keyboard; native Minecraft options opens the existing options screen.
- R-27 PASS: no modules retains its existing empty state; a mode cannot contain an invalid default; unknown theme falls back to Original.
- R-28 PASS: no FAQ introduced.
- R-32 PASS: lists use arrows, Enter, Escape and visible focus; Presets Enter opens themes when no name field or config row is focused; Tab cycles module settings.
- R-33 PASS: source edits made directly with apply_patch; scripts only verify, capture or copy source.
- R-34 PASS: no light/dark toggle introduced; all accent themes retain the existing material.
- R-35 PASS: native click-through including Home Zoom and theme choices in Presets passed; clean build runs all 13 check entrypoints. The earlier browser results apply to the historical reference only.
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
- Whitespace PASS: Theme sits below the right-hand config preview, away from config names and save controls.
- Accent PASS: one active accent with damage pink retaining its semantic role.
- Identity PASS: existing Unique mark, glass, typography and charge feedback remain.
- Design Read PASS: existing direction and explicit dials precede implementation.
- C-1 PASS: each material, layout and motion decision has a written purpose above.
- C-2 PASS: scoped controls have tested behavior.
- C-3 PASS: the config preview has a compact theme choice; no filler section or category added.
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
