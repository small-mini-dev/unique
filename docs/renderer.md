# Unique NanoVG integration

The GUI backend is a Java/Yarn adaptation of [Noamm9/NVGRenderer](https://github.com/Noamm9/NVGRenderer) at commit `f4e8272a83964a3760e6d8a739c70e8274cc14b7`. The picture-in-picture (PiP) integration and drawing/font helpers target Minecraft 1.21.11. Upstream licensing and Odin BSD notices are bundled in `THIRD_PARTY/NVGRenderer-LICENSE.txt`.

NanoVG 3.3.3 and its platform natives are bundled by Gradle. Rubik 500 and 700 are static instances of the Google Fonts Rubik variable font; its SIL Open Font License is included beside the fonts.

## Recording and layers

- Use `NvgCanvas.begin(ctx)` and `end()` in a `try/finally` around the NanoVG draw calls. Each recorded command snapshots the current `DrawContext` matrix and rectangular scissor. Keep world data, game items and vanilla widgets in the Minecraft rendering pipeline; when their intended visual layer needs to be above NanoVG, submit them to a later GUI layer.
- `NvgCanvas.glass(ctx, x, y, width, height, cornerRadius, blurRadius, tintArgb)` draws local blur within the rounded shape, then applies the optional tint. A square with a corner radius equal to half its side gives a circular mask for the minimap. Blur radius is in scaled GUI units, independent of tint alpha. Radius zero keeps the tint without blur. Normal `panel` calls do not request a backdrop.
- In a world, the backdrop source is the current Minecraft main color attachment, not the PiP texture containing the HUD or an overlay. Avoid adding Minecraft's full-screen blur when local blur should keep the rest of the world sharp.
- For a backdrop drawn in NanoVG (such as the title landscape), record the scene first and call `NvgCanvas.useCanvasBackdrop(ctx)` before the first glass call or other foreground element. The PiP renderer flushes those scene commands and captures their pixels once. Text, controls, and other foreground calls are never added to that snapshot.
- `horizontalGradient` is the horizontal counterpart to `gradient`. `stroke` takes round-capped polylines specified as pairs of coordinates on a 20×20 grid; a repeated first point closes a path.

## Rendering and lifetime

The renderer captures the source to a half-resolution texture, then applies horizontal and vertical filter passes with three reusable targets. It never writes into Minecraft's main color texture or samples from a texture attached to the active draw target. The output is wrapped as a borrowed NanoVG image. The fill is screen-anchored, so transformed or clipped controls sample the background in the right place. In a frame that requests different radii, NanoVG flushes pending draws before the blur texture is replaced. Shared radii in adjacent glass commands reuse the last result.

The state guard restores framebuffer bindings, viewport, shader, VAO, texture and sampler, blending, stencil, and unpack state around the renderer's direct OpenGL work. Working targets are reallocated only when the target dimensions change; the image wrapper, textures, framebuffers, sampler and program are released at shutdown. If the backdrop shader or its targets cannot be initialized, NanoVG continues to draw the tint and foreground without blur.

## Verification

Build: `bash ./gradlew clean build` (Linux/macOS) or `.\gradlew.bat clean build` (Windows). Launch the development client with `runClient`. Inspect a high-contrast moving scene in the world and the static title landscape. Confirm that only the rounded mask blurs, text and item sprites stay crisp, and neither a previous frame nor the foreground pollutes the backdrop. Repeat at multiple GUI scales and window sizes, after minimize/restore and after repeatedly opening the overlay. Compare with `docs/mockups/unique.html` at comparable scale; a successful build or an isolated shader check is not visual acceptance.

## Menu coordinates and checks

The overlay uses an 800 × 450 reference canvas (5/8 of the HTML), containing a centered 600 × 330 panel. Rendering and pointer input use the same viewport scale. Keep text coordinates at the top of the glyph box: NanoVG uses `NVG_ALIGN_TOP`. Do not add a Minecraft font baseline offset.

Config previews use the HTML sunset illustration; checkpoint previews use its moonlit illustration. Config preview visibility comes from the saved config, including separate held-item and armor switches. The checkpoint preview uses a tinted compass over that illustration rather than sampling the live world behind the menu.

`build` runs all eight standalone checks through JavaExec tasks: profile validation, storage, lifecycle, HUD geometry, motion, vector-mesh area coverage and Gaussian-kernel normalization and recent-target lifecycle. Runtime checks covered 854 × 480 and 1280 × 720, GUI scales 2 and 3, config field focus and saving through scaled mouse clicks, and the menu/HUD in a copied local world. Multiplayer map availability is enabled, but a live remote-server session has not been tested. The custom effects widget suppresses vanilla effect icons while it is active; disabling it restores vanilla rendering.

Artwork uses the HTML vector paths. Concave contours are normalized and cached as convex triangles because the GUI target does not supply a stencil attachment. Rounded preview masks are intersected before tessellation. The overlay veil uses 6-unit blur; the panel uses 20-unit blur with backdrop brightness controlled separately from its white tint. Home profile choices load saved configs, pinned modules toggle directly, and four session cells display live played time, health, FPS and position.

Blur samples adjacent texels with bilinear paired Gaussian weights; it no longer spaces a fixed nine-tap kernel across large radii. Blur sigma follows the drawing transform and GUI scale. The surface map uses a transparent rounded-square glass mask and a matching rounded terrain footprint. Watermark progress seams have been removed.

Radar styling shares the HUD's obsidian glass tint, Rubik labels and lava accent. Terrain is sampled on a 25 × 25 grid over the same 48-block span, desaturated, and faded near the rounded edge. Adjacent equal-color cells are submitted as horizontal runs. The orange player pointer follows yaw; north remains fixed at the top. Day/night and GUI scales 2/3 are covered by runtime screenshots.

Target HUD is a separate HUD module, enabled by default. It tracks a living entity under the crosshair or supplied by the normal attack callback, and expires after four seconds without contact. Dead, unloaded, out-of-range or occluded targets are cleared, along with targets from a previous world. Its card uses the client glass, a player skin or mob glyph, live HP and distance, and an orange health bar. Reduced motion applies health changes immediately. Local Minecraft fixtures cover a player, zombie, HP changes, expiry and GUI scales 2/3. Inventory scale is .65 (218.4 × 78 physical pixels at the 1280 × 720 reference).
