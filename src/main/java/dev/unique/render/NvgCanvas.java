package dev.unique.render;

import java.awt.Font;
import java.awt.font.FontRenderContext;
import java.awt.geom.AffineTransform;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.text.Text;
import org.joml.Matrix3x2f;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** Drawing and font helpers adapted from Noamm9/NVGRenderer NVG.kt. */
public final class NvgCanvas {
	private static final float FONT_SIZE = 8.5f;
	private static final FontRenderContext METRICS = new FontRenderContext(new AffineTransform(), true, true);
	private static final Font FONT = loadFont();
	private static final Font BOLD_FONT = loadFont("rubik-bold.ttf");
	private static List<Runnable> frame;
	private static long vg;
	private static int fontId = -1;
	private static int boldFontId = -1;
	private static ByteBuffer fontBytes;
	private static ByteBuffer boldFontBytes;

	private NvgCanvas() {}

	private static Font loadFont() {
		return loadFont("rubik.ttf");
	}

	private static Font loadFont(String name) {
		try (var input = NvgCanvas.class.getResourceAsStream("/assets/unique/font/" + name)) {
			return Font.createFont(Font.TRUETYPE_FONT, Objects.requireNonNull(input)).deriveFont(FONT_SIZE);
		} catch (Exception e) {
			throw new IllegalStateException("Could not load bundled Rubik", e);
		}
	}

	static long context() {
		if (vg != 0) return vg;
		vg = NanoVGGL3.nvgCreate(NanoVGGL3.NVG_ANTIALIAS | NanoVGGL3.NVG_STENCIL_STROKES);
		if (vg == 0) throw new IllegalStateException("Could not initialize NanoVG");
		try (var input = NvgCanvas.class.getResourceAsStream("/assets/unique/font/rubik.ttf")) {
			byte[] bytes = Objects.requireNonNull(input).readAllBytes();
			fontBytes = MemoryUtil.memAlloc(bytes.length).put(bytes).flip();
			fontId = NanoVG.nvgCreateFontMem(vg, "Rubik", fontBytes, false);
			if (fontId < 0) throw new IllegalStateException("NanoVG rejected Rubik");
			try (var bold = NvgCanvas.class.getResourceAsStream("/assets/unique/font/rubik-bold.ttf")) {
				byte[] data = Objects.requireNonNull(bold).readAllBytes();
				boldFontBytes = MemoryUtil.memAlloc(data.length).put(data).flip();
				boldFontId = NanoVG.nvgCreateFontMem(vg, "Rubik Bold", boldFontBytes, false);
				if (boldFontId < 0) throw new IllegalStateException("NanoVG rejected Rubik Bold");
			}
		} catch (IOException e) {
			close();
			throw new IllegalStateException("Could not read Rubik", e);
		}
		return vg;
	}

	public static void begin(DrawContext ctx) {
		if (frame != null) throw new IllegalStateException("Nested Unique render frame");
		frame = new ArrayList<>();
		int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
		ctx.state.addSpecialElement(new NvgGuiRenderer.State(0, 0, w, h, null, new ScreenRect(0, 0, w, h), frame));
	}

	public static void end() { frame = null; }

	private static void record(DrawContext ctx, Runnable command) {
		if (frame == null) throw new IllegalStateException("Drawing outside a Unique render frame");
		var matrix = new Matrix3x2f(ctx.getMatrices());
		var clip = ctx.scissorStack.peekLast();
		frame.add(() -> {
			NanoVG.nvgSave(vg);
			try {
				if (clip != null) NanoVG.nvgScissor(vg, clip.getLeft(), clip.getTop(), clip.width(), clip.height());
				NanoVG.nvgTransform(vg, matrix.m00(), matrix.m01(), matrix.m10(), matrix.m11(), matrix.m20(), matrix.m21());
				command.run();
			} finally {
				NanoVG.nvgRestore(vg);
			}
		});
	}

	private static NVGColor color(int argb, MemoryStack stack) {
		return NVGColor.malloc(stack).r((argb >>> 16 & 255) / 255f).g((argb >>> 8 & 255) / 255f)
			.b((argb & 255) / 255f).a((argb >>> 24) / 255f);
	}

	public static void panel(DrawContext ctx, int x, int y, int w, int h, int r, int argb) {
		if (w <= 0 || h <= 0 || argb >>> 24 == 0) return;
		record(ctx, () -> {
			try (var stack = MemoryStack.stackPush()) {
				NanoVG.nvgBeginPath(vg);
				NanoVG.nvgRoundedRect(vg, x, y, w, h, Math.clamp(r, 0, Math.min(w, h) / 2));
				NanoVG.nvgFillColor(vg, color(argb, stack));
				NanoVG.nvgFill(vg);
			}
		});
	}

	public static void fill(DrawContext ctx, int x1, int y1, int x2, int y2, int argb) {
		panel(ctx, x1, y1, x2 - x1, y2 - y1, 0, argb);
	}

	public static void gradient(DrawContext ctx, int x1, int y1, int x2, int y2, int top, int bottom) {
		record(ctx, () -> {
			try (var stack = MemoryStack.stackPush()) {
				NVGPaint paint = NVGPaint.malloc(stack);
				NanoVG.nvgLinearGradient(vg, x1, y1, x1, y2, color(top, stack), color(bottom, stack), paint);
				NanoVG.nvgBeginPath(vg);
				NanoVG.nvgRect(vg, x1, y1, x2 - x1, y2 - y1);
				NanoVG.nvgFillPaint(vg, paint);
				NanoVG.nvgFill(vg);
			}
		});
	}

	public static int width(String text) {
		return (int) Math.ceil(FONT.getStringBounds(text, METRICS).getWidth());
	}
	public static int width(Text text) {
		return (int) Math.ceil((text.getStyle().isBold() ? BOLD_FONT : FONT).getStringBounds(text.getString(), METRICS).getWidth());
	}

	public static String trim(String text, int limit) {
		if (limit <= 0) return "";
		int end = text.length();
		while (end > 0 && width(text.substring(0, end)) > limit) end = text.offsetByCodePoints(end, -1);
		return text.substring(0, end);
	}

	public static List<String> wrap(String text, int limit) {
		var lines = new ArrayList<String>();
		String line = "";
		for (String word : text.split(" ")) {
			String next = line.isEmpty() ? word : line + " " + word;
			if (!line.isEmpty() && width(next) > limit) {
				lines.add(line);
				line = word;
			} else line = next;
		}
		if (!line.isEmpty()) lines.add(line);
		return lines;
	}

	public static void text(DrawContext ctx, TextRenderer ignored, Text text, int x, int y, int argb, boolean shadow) {
		text(ctx, text.getString(), x, y, argb, text.getStyle().isBold());
	}

	public static void text(DrawContext ctx, TextRenderer ignored, String text, int x, int y, int argb, boolean shadow) {
		text(ctx, text, x, y, argb, false);
	}

	private static void text(DrawContext ctx, String text, int x, int y, int argb, boolean bold) {
		record(ctx, () -> {
			try (var stack = MemoryStack.stackPush()) {
				NanoVG.nvgFontFaceId(vg, bold ? boldFontId : fontId);
				NanoVG.nvgFontSize(vg, FONT_SIZE);
				NanoVG.nvgFillColor(vg, color(argb, stack));
				NanoVG.nvgText(vg, x, y, text);
			}
		});
	}

	public static void shadowText(DrawContext ctx, TextRenderer font, String text, int x, int y, int color) {
		text(ctx, font, text, x, y, color, false);
	}
	public static void centeredText(DrawContext ctx, TextRenderer font, String text, int x, int y, int color) {
		text(ctx, font, text, x - width(text) / 2, y, color, false);
	}

	public static void close() {
		if (vg != 0) NanoVGGL3.nvgDelete(vg);
		vg = 0;
		fontId = -1;
		boldFontId = -1;
		if (fontBytes != null) MemoryUtil.memFree(fontBytes);
		fontBytes = null;
		if (boldFontBytes != null) MemoryUtil.memFree(boldFontBytes);
		boldFontBytes = null;
	}
}
