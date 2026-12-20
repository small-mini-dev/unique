package dev.unique.gui;

import java.io.IOException;
import java.io.InputStream;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.slf4j.LoggerFactory;

final class Glass {
	static final int SURFACE = 0x39211C2C;
	static final int RAISED = 0x683F374A;
	static final int SELECTED = 0x704F455C;
	static final int TEXT = 0xFFF4F1F6;
	static final int DIM = 0xFFC5BDCA;
	private static final Identifier MARK = Identifier.of("unique", "gui/unique_mark");
	private static final int MARK_SIZE = 128;
	private static boolean triedMark, hasMark;

	private Glass() {}

	static void panel(DrawContext ctx, int x, int y, int width, int height, int radius, int color) {
		if (width <= 0 || height <= 0) return;
		int r = Math.min(radius, Math.min(width, height) / 2);
		ctx.fill(x, y + r, x + width, y + height - r, color);
		for (int row = 0; row < r; row++) {
			double offset = r - row - .5;
			int inset = r - (int) Math.round(Math.sqrt(r * r - offset * offset));
			ctx.fill(x + inset, y + row, x + width - inset, y + row + 1, color);
			ctx.fill(x + inset, y + height - row - 1, x + width - inset, y + height - row, color);
		}
	}

	static void logo(DrawContext ctx, MinecraftClient client, int x, int y, int size) {
		if (!triedMark) loadMark(client);
		if (hasMark) {
			ctx.drawTexture(RenderPipelines.GUI_TEXTURED, MARK, x, y, 0, 0,
				size, size, MARK_SIZE, MARK_SIZE, MARK_SIZE, MARK_SIZE);
		}
	}

	private static void loadMark(MinecraftClient client) {
		triedMark = true;
		try (InputStream stream = Glass.class.getResourceAsStream("/assets/unique/textures/gui/unique-mark.png")) {
			if (stream == null) return;
			try (NativeImage original = NativeImage.read(stream)) {
				int side = Math.round(Math.min(original.getWidth(), original.getHeight()) * .59f);
				int x0 = (original.getWidth() - side) / 2;
				int y0 = (original.getHeight() - side) / 2;
				NativeImage mask = new NativeImage(MARK_SIZE, MARK_SIZE, false);
				for (int y = 0; y < MARK_SIZE; y++) {
					for (int x = 0; x < MARK_SIZE; x++) {
						int color = original.getColorArgb(x0 + x * side / MARK_SIZE, y0 + y * side / MARK_SIZE);
						int luminance = (54 * ((color >>> 16) & 255) + 183 * ((color >>> 8) & 255) + 19 * (color & 255)) >>> 8;
						mask.setColorArgb(x, y, (luminance * (color >>> 24) / 255 << 24) | 0x00FFFFFF);
					}
				}
				client.getTextureManager().registerTexture(MARK, new NativeImageBackedTexture(() -> "Unique mark", mask));
				hasMark = true;
			}
		} catch (IOException e) {
			LoggerFactory.getLogger("unique").warn("Could not load the Unique mark", e);
		}
	}
}
