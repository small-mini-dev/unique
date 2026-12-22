package dev.unique.gui.component;

import dev.unique.gui.Palette;
import dev.unique.module.impl.misc.InterfaceOptions;
import dev.unique.render.NvgCanvas;
import java.util.Arrays;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Shared animated text and caret renderer for both menu and vanilla text fields. */
public final class AnimatedFieldText {
	private static final long CHAR_DURATION_NS = 150_000_000L;
	private String previous = "";
	private long[] startTimes = new long[0];
	private final Transition caretTransition = new Transition(85_000_000L, 0f);
	private boolean hasCaret;

	public void draw(DrawContext ctx, TextRenderer font, String value, String placeholder, int x, int y, int w, int h,
			int scroll, int cursor, int selectionStart, int selectionEnd, boolean focused, boolean active, boolean editable) {
		int pad = Math.clamp(h / 4, 2, 8);
		int left = x + pad, right = x + w - pad;
		if (left >= right) return;
		long now = System.nanoTime();
		boolean reduced = InterfaceOptions.reducedMotion();
		syncChars(value, now, reduced);

		int top = Controls.middle(y, h);
		ctx.enableScissor(left, y + 1, right, y + h - 1);
		try {
			if (value.isEmpty() && placeholder != null && !placeholder.isEmpty()) {
				NvgCanvas.text(ctx, font, NvgCanvas.trim(placeholder, right - left), left, top, Palette.DIM, false);
			}
			int textX = left - scroll;
			if (focused && selectionStart != selectionEnd) {
				int a = textX + NvgCanvas.width(value.substring(0, Math.clamp(selectionStart, 0, value.length())));
				int b = textX + NvgCanvas.width(value.substring(0, Math.clamp(selectionEnd, 0, value.length())));
				NvgCanvas.fill(ctx, Math.min(a, b), top, Math.max(a, b), top + Controls.FONT_HEIGHT, Palette.SELECTION);
			}
			int color = active && editable ? Palette.TEXT : Palette.DISABLED;
			drawAnimatedString(ctx, font, value, textX, top, color, now, reduced);

			if (focused && active && editable) {
				int targetCaretX = textX + NvgCanvas.width(value.substring(0, Math.clamp(cursor, 0, value.length())));
				float drawnCaretX = hasCaret ? caretTransition.update(targetCaretX, reduced, now) : targetCaretX;
				if (!hasCaret) {
					caretTransition.update(targetCaretX, true, now);
					hasCaret = true;
				}
				double wave = reduced ? 1.0 : 0.5 + 0.5 * Math.cos((now % 1_000_000_000L) / 1_000_000_000.0 * Math.TAU);
				int alpha = (int) Math.round((0.18 + 0.82 * wave) * 255);
				NvgCanvas.panel(ctx, Math.round(drawnCaretX), top, 2, Controls.FONT_HEIGHT, 1, (alpha << 24) | (Palette.TEXT & 0xFFFFFF));
			} else {
				hasCaret = false;
			}
		} finally {
			ctx.disableScissor();
		}
	}

	private void syncChars(String value, long now, boolean reduced) {
		if (value.equals(previous)) return;
		long[] next = new long[value.length()];
		if (reduced) {
			Arrays.fill(next, now - CHAR_DURATION_NS);
		} else {
			int commonPrefix = 0;
			int max = Math.min(previous.length(), value.length());
			while (commonPrefix < max && previous.charAt(commonPrefix) == value.charAt(commonPrefix)) commonPrefix++;
			for (int i = 0; i < commonPrefix && i < startTimes.length; i++) next[i] = startTimes[i];
			for (int i = commonPrefix; i < value.length(); i++) next[i] = now;
		}
		startTimes = next;
		previous = value;
	}

	private void drawAnimatedString(DrawContext ctx, TextRenderer font, String value, int startX, int top, int color, long now, boolean reduced) {
		if (value.isEmpty()) return;
		int settledEnd = 0;
		if (!reduced) {
			while (settledEnd < value.length() && settledEnd < startTimes.length && now - startTimes[settledEnd] >= CHAR_DURATION_NS) {
				settledEnd++;
			}
		} else {
			settledEnd = value.length();
		}
		if (settledEnd > 0) {
			NvgCanvas.text(ctx, font, value.substring(0, settledEnd), startX, top, color, false);
		}
		int x = startX + (settledEnd > 0 ? NvgCanvas.width(value.substring(0, settledEnd)) : 0);
		for (int i = settledEnd; i < value.length();) {
			int next = value.offsetByCodePoints(i, 1);
			String ch = value.substring(i, next);
			long age = i < startTimes.length ? Math.max(0, now - startTimes[i]) : CHAR_DURATION_NS;
			float t = Math.clamp(age / (float) CHAR_DURATION_NS, 0f, 1f);
			float ease = 1f - (1f - t) * (1f - t) * (1f - t);
			int alpha = Math.round(((color >>> 24) & 255) * ease);
			int dy = Math.round((1f - ease) * 3f);
			NvgCanvas.text(ctx, font, ch, x, top + dy, (alpha << 24) | (color & 0xFFFFFF), false);
			x += NvgCanvas.width(ch);
			i = next;
		}
	}
}
