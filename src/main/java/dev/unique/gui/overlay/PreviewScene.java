package dev.unique.gui.overlay;

import dev.unique.render.NvgCanvas;
import net.minecraft.client.gui.DrawContext;

/** The sunset illustration from the approved HTML, used only inside config previews. */
public final class PreviewScene {
	private PreviewScene() {}
	private static final int[] FAR = {0,470,80,430,140,400,230,450,300,430,410,470,500,410,580,440,700,400,770,450,860,430,960,470,1040,440,1130,490};
	private static final int[] MID = {0,540,120,510,260,530,380,490,540,520,650,500,800,540,930,510,1070,530,1180,520};
	private static final int[] NEAR = {0,610,200,590,380,620,620,600,820,620,1040,590};
	public static void render(DrawContext ctx, int x, int y, int width, int height) {
		ctx.enableScissor(x, y, x + width, y + height);
		var matrices = ctx.getMatrices();
		matrices.pushMatrix();
		try {
			matrices.translate(x, y).scale(width / 1280f, height / 720f);
			NvgCanvas.gradient(ctx, 0, 0, 1280, 432, 0xFF151027, 0xFF3A2340);
			NvgCanvas.gradient(ctx, 0, 432, 1280, 612, 0xFF3A2340, 0xFF8A3F2E);
			NvgCanvas.gradient(ctx, 0, 612, 1280, 720, 0xFF8A3F2E, 0xFFD0703A);
			ridge(ctx, FAR, 0xFF2A1D33);
			ridge(ctx, MID, 0xFF1D1426);
			ridge(ctx, NEAR, 0xFF120C18);
			NvgCanvas.fill(ctx, 774, 300, 806, 332, 0xFF140E1A);
			NvgCanvas.fill(ctx, 770, 332, 810, 396, 0xFF140E1A);
			NvgCanvas.fill(ctx, 776, 396, 790, 492, 0xFF140E1A);
			NvgCanvas.fill(ctx, 792, 396, 806, 492, 0xFF140E1A);
			NvgCanvas.fill(ctx, 0, 0, 1280, 720, 0x90100C17);
		} finally {
			matrices.popMatrix();
			ctx.disableScissor();
		}
	}
	private static void ridge(DrawContext ctx, int[] points, int color) {
		for (int i = 0; i < points.length; i += 2) {
			int end = i + 2 < points.length ? points[i + 2] : 1280;
			NvgCanvas.fill(ctx, points[i], points[i + 1], end, 720, color);
		}
	}
}
