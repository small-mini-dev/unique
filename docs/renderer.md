# Unique NanoVG integration

The GUI backend is a Java/Yarn adaptation of [Noamm9/NVGRenderer](https://github.com/Noamm9/NVGRenderer) at commit `f4e8272a83964a3760e6d8a739c70e8274cc14b7`.
The picture-in-picture integration and drawing/font helpers were adapted for Minecraft 1.21.11.
Upstream licensing and Odin BSD notices are bundled in `THIRD_PARTY/NVGRenderer-LICENSE.txt`.

NanoVG 3.3.3 and its platform natives are bundled by Gradle. Kotlin is not required by this adaptation.
Rubik 500 and 700 are static instances of the Google Fonts Rubik variable font.
Its SIL Open Font License is included beside the font files.

`NvgCanvas` records immutable command values, including the GUI matrix and clip rectangle, for each frame.
`NvgGuiRenderer` draws them into Minecraft's picture-in-picture render target and restores the GL state it touches.
Menu actions and game data remain in the existing screens and module system.

Backdrop blur is a separate effect. This backend currently provides NanoVG shapes, opacity,
gradients, clipping, transforms, and Rubik text. The overlay still uses Minecraft's screen blur.
