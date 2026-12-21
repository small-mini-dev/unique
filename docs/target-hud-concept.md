# Target HUD proposal: open U contour

Status: HTML concept for review. The Java HUD is unchanged.

Design Read: ENERGY 2 / RHYTHM 2 / MOTION 1.

## Ideation

SCAMPER / Adapt: turn the open U silhouette of Unique's mark into a health contour around the existing pixel portrait. Keep the health number explicit beside it.

SCAMPER / Combine: combine the player's name and a full-width health ribbon. Rejected because changing fill behind text would weaken contrast and would still resemble a conventional target card.

SCAMPER / Reverse: remove the enclosing surface and let a large health number lead the composition. Rejected because the game scene can make floating labels hard to read.

Six Hats critique:

- White: retain the existing player identity, health, maximum health and distance.
- Red: the result should feel quiet and recognizably related to Unique.
- Black: an avatar contour could be mistaken for loading progress. Explicit HP numbers and units prevent that dependency.
- Yellow: the U gives the card a brand-specific gesture while preserving a short combat read.
- Green: the open contour provides an alternative to both a closed ring and a horizontal ribbon.
- Blue: prototype the states, verify contrast and controls, then review the HTML before changing the Java widget.

## Decisions

- Material: one dark translucent surface with local blur keeps changing game scenery from competing with the target's data. The rest of the approved glass HUD is outside this component's scope.
- Motif: an open U follows Unique's existing mark; it replaces the previous horizontal health bar rather than adding an ornamental ring.
- Type: existing Rubik 700 identifies the player and current HP; Rubik 500 handles distance and units. The number is the immediate combat read.
- Layout: portrait and contour occupy one 68px column; name, health and distance share the remaining space. The 280 × 92px footprint stays compact.
- Color: orange indicates remaining health. A lightened version of the client's warning red is reserved for health at or below 20%. No glow, border or shadow is introduced.
- Spacing: 12px outer inset and a 16px column gap separate the portrait from text without creating separate nested cards.
- Motion: only a user-driven health change animates the contour for 180ms; a short white echo marks health just lost. Reduced motion disables both.
- Data: the existing reference's Mirelle_, 9.2 / 20 HP and 2.0m are reused as explicitly labelled sample data. No player image or identity is generated.

## Reference controls

The controls below the HUD frame belong to the design reference. They are not a proposed in-game control panel. They exercise health changes, skin loading, unavailable health and no-target states. Focus view isolates the component, while In HUD restores its normal context.

## Delivery checks

Inspect the normal HUD and focus view at desktop and narrow viewport widths; verify each control, keyboard focus, the loading fallback, unknown health and hidden-target states. Verify reduced motion and calculate text contrast against the brightest possible backdrop through the surface tint. Existing unrelated mockup controls and animations are outside this change.

## Verification result

The reference was run in headless Edge with the project's bundled Rubik 500/700 loaded for offline verification. Real mouse and keyboard events exercised Focus view, Hit, the range endpoints, Reset, all four states, and In HUD. Reduced motion disabled the contour transition and damage echo. Desktop and 390px layouts had no horizontal overflow.

The white-backdrop worst case measured 8.18:1 for the player name and current HP, and 5.58:1 for the smaller maximum, unit and distance text. Screenshot review covered the HUD context, focus view, narrow view, low health and unavailable health.

Scoped antislop gate: one purposeful glass surface; no decorative glow, border, shadow or autonomous animation; existing sample identity and portrait retained; no dead controls; keyboard focus visible; loading, unavailable and no-target states implemented. The dials and U identity motif are visible in the result. The approved Java widget and its historical baseline image remain unchanged pending review of this proposal.
