# Target HUD proposal: open U contour

Status: accepted U concept implemented in both the HTML reference and the native Java HUD, with the user's gravel-crumbling motion reference.

Design Read: ENERGY 2 / RHYTHM 2 / MOTION 1.

## Ideation

SCAMPER / Adapt: turn the open U silhouette of Unique's mark into a health contour around the existing pixel portrait. Keep the health number explicit beside it.

SCAMPER / Combine: combine the player's name and a full-width health ribbon. Rejected because changing fill behind text would weaken contrast and would still resemble a conventional target card.

SCAMPER / Reverse: remove the enclosing surface and let a large health number lead the composition. Rejected because the game scene can make floating labels hard to read.

Six Hats critique:

- White: retain the existing player identity, health and maximum health; remove distance as requested.
- Red: the result should feel quiet and recognizably related to Unique.
- Black: an avatar contour could be mistaken for loading progress. Explicit HP numbers and units prevent that dependency.
- Yellow: the U gives the card a brand-specific gesture while preserving a short combat read.
- Green: the open contour provides an alternative to both a closed ring and a horizontal ribbon.
- Blue: verify the approved HTML states, port the U geometry and motion to Java, then inspect real Minecraft screenshots.

## Decisions

- Material: one dark translucent surface with local blur keeps changing game scenery from competing with the target's data. The rest of the approved glass HUD is outside this component's scope.
- Motif: an open U follows Unique's existing mark; it replaces the previous horizontal health bar rather than adding an ornamental ring.
- Type: existing Rubik 700 identifies the player and current HP; Rubik 500 handles maximum and units. The number is the immediate combat read.
- Layout: portrait and contour occupy one 68px column; name and health share the remaining space. Removing distance reduces the card to 228 × 92px. The native canvas draws the same geometry at half scale inside the 640 × 360 HUD coordinate system.
- Color: orange indicates remaining health. A lightened version of the client's warning red is reserved for health at or below 20%. No glow, border or shadow is introduced.
- Spacing: 12px outer inset and a 16px column gap separate the portrait from text without creating separate nested cards.
- Motion: data changes ease the contour and numeric HP for 450ms. Each 1.6px of lost contour emits a small square chip at the retreating edge. Chips move slightly outward, fall under gravity, shrink and fade over 380–700ms. Maximum 64 chips; no idle animation, glow or white echo. Healing emits no debris. Interrupted hits retarget from the currently displayed HP. Reduced motion clears particles and resolves immediately.
- Motion source: the user-supplied Wall Kickers recording, particularly 4.4–5.2s. Its gray pillar breaks into small pieces at a progressively retreating edge; pieces fall rather than explode radially. The client keeps that behavior in the existing orange/pink palette.
- Data: the existing reference's Mirelle_ and 9.2 / 20 HP are reused as explicitly labelled sample data. Native values and player heads come from the tracked entity. No player image or identity is generated.

## Reference controls

The controls below the HUD frame belong to the design reference. They are not a proposed in-game control panel. They exercise health changes, skin loading, unavailable health and no-target states. Focus view isolates the component, while In HUD restores its normal context.

## Delivery checks

Inspect the normal HUD and focus view at desktop and narrow viewport widths; verify each control, keyboard focus, the loading fallback, unknown health and hidden-target states. Verify reduced motion and calculate text contrast against the brightest possible backdrop through the surface tint. Existing unrelated mockup controls and animations are outside this change.

## Verification result

The reference was run in headless Edge with the project's bundled Rubik 500/700 loaded for offline verification. Real mouse and keyboard events exercised Focus view, consecutive Hits, healing, the range endpoints, Reset, all four states, and In HUD. Number checks confirmed intermediate HP, final HP and continuity after consecutive hits. Particle nodes appeared on damage and expired; healing created none. Enabling reduced motion during a hit immediately cleared debris and settled HP. Desktop and 390px layouts had no horizontal overflow.

The white-backdrop worst case measured 8.18:1 for the player name and current HP, and 5.58:1 for the smaller maximum and unit text. Screenshot review covered HUD context, focus view, mid-crumble, narrow view, low health and unavailable health.

Native verification: offline clean build passed all nine check entrypoints, including new checks for damage interpolation, interrupted damage, chip origin/lifetime, bounded particle count, healing, reduced motion, target reset, long frame gaps and 20/120 FPS agreement. Minecraft ran against an isolated copy of the test world. Real framebuffer screenshots cover player, early/late crumble, settled damage, low health, mob fallback, expired target and GUI scale 2. Target expiry was also asserted at runtime. Test-only entities and launch entrypoint are excluded from the final clean JAR.

## Scoped antislop delivery gate

The gate covers the modified Target HUD and its reference controls; unrelated existing reference sections are outside this change.

- R-02 PASS: added UI copy contains no em dash.
- R-03 PASS: 1280px and 390px browser checks show no horizontal overflow; native GUI scales 2 and 3 were inspected.
- R-17 PASS: preview HP is explicitly labelled sample data; native HP comes from the tracked entity.
- R-18 PASS: no testimonials or fabricated people were introduced.
- R-23 PASS: existing reference portrait reused; native portraits use actual entity skin, with initial fallback for mobs.
- R-24 PASS: Focus view and In HUD navigate to real reference views.
- R-25 PASS: measured name/current HP 8.18:1, smaller text 5.58:1 against the brightest composite backdrop.
- R-26 PASS: Hit, Reset, range, state select and focus link exercised with actual mouse/keyboard events.
- R-27 PASS: no target hides the card, skin loading reserves a monogram, unknown HP displays ? without inventing health.
- R-28 PASS: no FAQ introduced.
- R-32 PASS: range/select endpoints and navigation work by keyboard with visible focus.
- R-33 PASS: source edits made directly via apply_patch; scripts only verify or copy source.
- R-34 PASS: no theme toggle introduced; the established dark glass treatment is preserved.
- R-35 PASS: clean build, nine logic-check entrypoints, browser click-through and Minecraft framebuffer inspection completed.
- R-36 PASS: no performance, compliance, customer or security claims introduced.
- R-37 PASS: existing brand direction, approved U concept and explicit gravel-motion request guided the edits.
- R-38 PASS: reference sample values are identified; runtime identity and health come from entities.
- R-39 PASS: labelled native controls have hover/disabled/focus states and 44px minimum height; reduced motion and hidden-page handling stop all target motion.
- R-40 PASS: portrait and contour reserve dimensions; no third-party script or layout-shifting media introduced.
- R-01 PASS: no gradients or glows added to the target.
- R-04 PASS: U follows the existing mark; no decorative icon set added.
- R-06 PASS: existing Rubik 500/700 preserves client typography and health hierarchy.
- R-07 PASS: no ornamental background pattern introduced.
- R-08 PASS: no decorative arrows introduced.
- R-09 PASS: no ornamental badge introduced.
- R-10 PASS: one scoped frosted card follows the user's approved glass HUD style; blur separates entity data from moving terrain.
- R-12 PASS: no shadow added.
- R-13 PASS: no glow added.
- R-14 PASS: no feature-card grid introduced; target geometry follows portrait and health content.
- R-19 PASS: one HP-driven transition and its debris communicate damage, with no autonomous or stacked template animations.
- R-22 PASS: existing pixel portrait and real skin replace any need for generic illustration.
- Dials PASS: ENERGY 2 / RHYTHM 2 / MOTION 1; a short damage-only crumble supplies restrained feedback.
- Dial consistency PASS: motion is local, bounded and absent at idle; healing is quiet.
- Focal point PASS: current HP is the largest text in the card.
- Whitespace PASS: 12px inset and 16px column gap separate portrait and readings.
- Accent PASS: orange indicates remaining health; warning pink is reserved for low HP.
- Identity PASS: the open U repeats Unique's mark as functional health geometry.
- Design Read PASS: inherited direction and declared dials precede implementation.
- C-1 PASS: material, motif, type, layout, color, spacing and motion each have written reasons above.
- C-2 PASS: every scoped control was exercised and updates its actual preview state.
- C-3 PASS: only target identity, HP and preview verification controls remain.
- C-4 PASS: empty/loading/unavailable states, keyboard, reduced motion and narrow layout verified.
- C-5 PASS: preview sample data is labelled; no fabricated claims.
- R-05 PASS: gameplay card follows entity data rather than a marketing template.
- R-11 PASS: panel radius 20, portrait radius 8, controls radius 8; no all-pill styling.
- R-15 PASS: controls name exact actions: Hit, Reset and In HUD.
- R-16 PASS: no marketing buzzwords introduced.
- R-20 PASS: functional open-U contour preserves the client's specific mark gesture.
- R-21 PASS: dark glass follows the user's existing approved client style.
- R-29 PASS: neutral text/surface, orange accent and low-health pink use existing roles.
- R-30 PASS: composition derives from Unique's mark and supplied game-motion reference.
- R-31 PASS: one-line reasons are recorded in Decisions.
