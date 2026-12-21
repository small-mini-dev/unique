package dev.unique.gui.title;

import dev.unique.render.NvgCanvas;
import net.minecraft.client.gui.DrawContext;

/** Ports the existing HTML world2 moonlit illustration; no gameplay assets or captured game data. */
public final class TitleScene {
	private TitleScene() {}

	private static final int[] FAR_RIDGE = {0, 504, 196, 480, 326, 504, 438, 474, 534, 434, 626, 392,
		700, 354, 786, 392, 872, 432, 948, 400, 1040, 440, 1148, 408, 1236, 440};
	private static final int[] SNOW_BANDS = {534, 596, 626, 672, 700, 742, 786, 814, 872, 888, 958};
	private static final int[] SNOW = {534, 434, 626, 392, 700, 354, 786, 392, 872, 436};
	private static final int[] MID_RIDGE = {0, 466, 170, 500, 320, 528, 488, 508, 614, 484, 718, 508,
		802, 538, 928, 518, 1038, 486, 1134, 454, 1220, 486};
	private static final int[] NEAR_RIDGE = {0, 592, 184, 570, 404, 590, 544, 564, 730, 586, 876, 566,
		996, 548, 1114, 532, 1238, 552};
	private static final int[] TREES = {
		664, 477, 5, 11, 659, 488, 15, 10, 654, 498, 25, 10, 649, 508, 35, 9, 661, 517, 11, 31,
		703, 453, 6, 12, 697, 465, 18, 12, 691, 477, 30, 12, 683, 489, 46, 10, 700, 499, 12, 49,
		635, 548, 107, 17,
		1154, 410, 7, 14, 1147, 424, 21, 14, 1140, 438, 35, 14, 1132, 452, 51, 14, 1150, 466, 15, 57,
		1195, 443, 6, 12, 1189, 455, 18, 12, 1183, 467, 30, 12, 1177, 479, 42, 10, 1189, 489, 18, 34,
		1118, 523, 162, 40
	};

	public static void render(DrawContext ctx, int width, int height) {
		float scale = Math.max(width / 1280f, height / 720f);
		var matrices = ctx.getMatrices();
		matrices.pushMatrix();
		try {
			matrices.translate((width - 1280 * scale) / 2, (height - 720 * scale) / 2).scale(scale);
			NvgCanvas.gradient(ctx, 0, 0, 1280, 447, 0xFF101525, 0xFF2C505C);
			NvgCanvas.gradient(ctx, 0, 447, 1280, 720, 0xFF2C505C, 0xFF6C8C84);
			rect(ctx, 0xFFD0DFCF, 944, 126, 104, 104);
			rect(ctx, 0x94F2F1E0, 944, 126, 104, 16);
			rect(ctx, 0x94F2F1E0, 1032, 142, 16, 88);
			rect(ctx, 0x29D0DFCF, 432, 212, 178, 10);
			rect(ctx, 0x29D0DFCF, 782, 264, 166, 8);
			rect(ctx, 0x29D0DFCF, 964, 264, 116, 8);
			rect(ctx, 0x29D0DFCF, 1050, 180, 160, 8);
			ridge(ctx, FAR_RIDGE, 0xFF27444C);
			// The snow's lower edge rises in steps too. Draw only the strips that belong to it.
			snow(ctx);
			ridge(ctx, MID_RIDGE, 0xFF172C35);
			ridge(ctx, NEAR_RIDGE, 0xFF0C1A21);
			for (int i = 0; i < TREES.length; i += 4) {
				rect(ctx, 0xFF0C1A21, TREES[i], TREES[i + 1], TREES[i + 2], TREES[i + 3]);
			}
		} finally {
			matrices.popMatrix();
		}
		int middle = (int) (width * .42f), end = (int) (width * .72f);
		if (middle > 0) NvgCanvas.horizontalGradient(ctx, 0, 0, middle, height, 0xD6080912, 0x52080912);
		if (end > middle) NvgCanvas.horizontalGradient(ctx, middle, 0, end, height, 0x52080912, 0x00080912);
	}

	private static void ridge(DrawContext ctx, int[] steps, int color) {
		for (int i = 0; i < steps.length; i += 2) {
			int next = i + 2 < steps.length ? steps[i + 2] : 1280;
			NvgCanvas.fill(ctx, steps[i], steps[i + 1], next, 720, color);
		}
	}

	private static void snow(DrawContext ctx) {
		for (int i = 0; i < SNOW_BANDS.length - 1; i++) {
			int x = SNOW_BANDS[i], right = SNOW_BANDS[i + 1];
			int top = SNOW[1], bottom = 506;
			for (int j = 0; j < 5; j++) if (SNOW[j * 2] <= x) top = SNOW[j * 2 + 1];
			if (x >= 596) bottom = 478;
			if (x >= 672) bottom = 460;
			if (x >= 742) bottom = 486;
			if (x >= 814) bottom = 516;
			if (x >= 888) bottom = 474;
			if (bottom > top) NvgCanvas.fill(ctx, x, top, right, bottom, 0x857F9D94);
		}
	}

	private static void rect(DrawContext ctx, int color, int x, int y, int w, int h) {
		NvgCanvas.fill(ctx, x, y, x + w, y + h, color);
	}
}
