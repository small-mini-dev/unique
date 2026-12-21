package dev.unique.gui.title;

import dev.unique.render.NvgCanvas;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Sizes the shared Rubik faces in title-scene coordinates. */
public final class TitleText {
	private static final float BASE_FONT_SIZE = 8.5f;

	private TitleText() {}

	public static void draw(DrawContext ctx, TextRenderer renderer, String text, int x, int y, float size,
			int color, boolean bold) {
		draw(ctx, renderer, text, x, y, size, 1, color, bold);
	}

	public static void draw(DrawContext ctx, TextRenderer renderer, String text, int x, int y, float size,
			float horizontalScale, int color, boolean bold) {
		var matrices = ctx.getMatrices();
		matrices.pushMatrix();
		try {
			matrices.translate(x, y).scale(size / BASE_FONT_SIZE * horizontalScale, size / BASE_FONT_SIZE);
			if (bold) {
				NvgCanvas.text(ctx, renderer, Text.literal(text).formatted(Formatting.BOLD), 0, 0, color, false);
			} else {
				NvgCanvas.text(ctx, renderer, text, 0, 0, color, false);
			}
		} finally {
			matrices.popMatrix();
		}
	}

	public static double width(String text, float size, boolean bold) {
		int baseWidth = bold ? NvgCanvas.width(Text.literal(text).formatted(Formatting.BOLD)) : NvgCanvas.width(text);
		return baseWidth * size / BASE_FONT_SIZE;
	}
}
