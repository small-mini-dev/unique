package dev.unique.gui.component;

import dev.unique.gui.Palette;
import dev.unique.gui.component.icons.CategoryIcon;
import dev.unique.render.NvgCanvas;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Drawing primitives, usable inside a NvgCanvas frame. Widgets own layout, input and narration. */
public final class Controls {
	private Controls() {}

	public static void glass(DrawContext ctx, int x, int y, int w, int h, int radius,
			float blurRadius, int tintArgb) {
		NvgCanvas.glass(ctx, x, y, w, h, radius, blurRadius, tintArgb);
	}

	public static void button(DrawContext ctx, TextRenderer font, int x, int y, int w, int h,
			String label, boolean primary, UiState state, float scale) {
		button(ctx, font, x, y, w, h, label, null, primary, state, scale);
	}

	public static void button(DrawContext ctx, TextRenderer font, int x, int y, int w, int h,
			String label, CategoryIcon icon, boolean primary, UiState state, float scale) {
		if (w <= 0 || h <= 0) return;
		float cx = x + w / 2f, cy = y + h / 2f;
		var matrix = ctx.getMatrices();
		matrix.pushMatrix();
		try {
			matrix.translate(cx, cy).scale(scale).translate(-cx, -cy);
			glass(ctx, x, y, w, h, 8,
				16, surface(state, primary ? Palette.GLASS_HI : Palette.GLASS));
			int padding = pad(h);
			int origin = x + padding;
			if (icon != null) {
				int size = iconSize(h);
				icon.draw(ctx, origin, y + (h - size) / 2, size, state.disabled() ? Palette.DISABLED
					: primary ? Palette.LAVA : Palette.TEXT);
				origin += size + padding;
			}
			drawLabel(ctx, font, origin, middle(y, h), x + w - padding - origin,
				label, primary, labelColor(state, true));
		} finally {
			matrix.popMatrix();
		}
		if (state.focused() && !state.disabled()) focus(ctx, x, y, w, h);
	}

	public static void tab(DrawContext ctx, TextRenderer font, int x, int y, int w, int h,
			String label, CategoryIcon icon, boolean selected, UiState state) {
		tab(ctx, font, x, y, w, h, label, null, icon, selected, state);
	}

	public static void tab(DrawContext ctx, TextRenderer font, int x, int y, int w, int h,
			String label, String trailing, CategoryIcon icon, boolean selected, UiState state) {
		if (w <= 0 || h <= 0) return;
		NvgCanvas.panel(ctx, x, y, w, h, 8, surface(state, selected ? Palette.GLASS_HI : 0));
		int color = labelColor(state, selected);
		int padding = 8;
		int left = x + padding;
		if (icon != null) {
			int size = iconSize(h);
			icon.draw(ctx, left, y + (h - size) / 2, size, color);
			left += size + padding;
		}
		int right = x + w - padding;
		if (trailing != null) {
			int trailingWidth = NvgCanvas.width(trailing);
			if (right - trailingWidth - padding - left >= 8) {
				drawLabel(ctx, font, right - trailingWidth, middle(y, h), trailingWidth,
					trailing, false, state.disabled() ? Palette.DISABLED : Palette.DIM);
				right -= trailingWidth + padding;
			}
		}
		drawLabel(ctx, font, left, middle(y, h), right - left, label, selected, color);
		if (state.focused() && !state.disabled()) focus(ctx, x, y, w, h);
	}

	public static void tile(DrawContext ctx, TextRenderer font, int x, int y, int w, int h,
			String label, String key, CategoryIcon icon, boolean enabled, boolean selected, UiState state,
			TileMotion.Frame motion) {
		var matrix = ctx.getMatrices();
		matrix.pushMatrix();
		try {
			float cx=x+w/2f,cy=y+h/2f;
			matrix.translate(cx,cy).scale(motion.scale()).translate(-cx,-cy);
			tile(ctx, font, x, y, w, h, label, key, icon, enabled, selected, state, motion.charge());
		} finally {
			matrix.popMatrix();
		}
	}

	public static void tile(DrawContext ctx, TextRenderer font, int x, int y, int w, int h,
			String label, String key, CategoryIcon icon, boolean enabled, boolean selected, UiState state, float charge) {
		if (w <= 0 || h <= 0) return;
		NvgCanvas.panel(ctx, x, y, w, h, 8, surface(state, Palette.GLASS));
		charge(ctx,x,y,w,h,8,charge,state.disabled());
		int padding = Math.min(8, pad(h));
		int badge = Math.min(h <= 55 ? 20 : 23, Math.min(h - 2 * padding - 9, w - 2 * padding));
		if (icon != null && badge >= 10) {
			NvgCanvas.panel(ctx, x + padding, y + padding, badge, badge, badge / 2,
				enabled && !state.disabled() ? Palette.LAVA : Palette.GLASS);
			int size = Math.round(badge * .58f);
			int inset = (badge - size) / 2;
			icon.draw(ctx, x + padding + inset, y + padding + inset, size, enabled && !state.disabled()
				? Palette.ON_GLYPH : labelColor(state, false));
		}
		if (key != null && h >= 24) {
			int left = x + padding + (icon != null && badge >= 10 ? badge + padding : 0);
			int width = Math.min(NvgCanvas.width(key), x + w - padding - left);
			drawLabel(ctx, font, x + w - padding - width, y + padding, width,
				key, false, state.disabled() ? Palette.DISABLED : Palette.DIM);
		}
		drawLabel(ctx, font, x + padding, Math.max(y, y + h - padding - FONT_HEIGHT), w - 2 * padding,
			label, true, labelColor(state, enabled));
		if (state.focused() && !state.disabled()) focus(ctx, x, y, w, h);
		else if (selected) outline(ctx, x, y, w, h, Palette.TILE_SELECTED);
	}

	public static void pinTile(DrawContext ctx, TextRenderer font, int x, int y, int w, int h,
			String label, CategoryIcon icon, boolean enabled, UiState state, TileMotion.Frame motion) {
		if (w <= 0 || h <= 0) return;
		var matrix = ctx.getMatrices();
		matrix.pushMatrix();
		try {
			float cx = x + w / 2f, cy = y + h / 2f;
			matrix.translate(cx, cy).scale(motion.scale()).translate(-cx, -cy);
			NvgCanvas.panel(ctx, x, y, w, h, 8, surface(state, Palette.GLASS));
			charge(ctx, x, y, w, h, 8, motion.charge(), state.disabled());
			NvgCanvas.panel(ctx, x + 8, y + (h - 20) / 2, 20, 20, 10,
				enabled && !state.disabled() ? Palette.LAVA : Palette.GLASS);
			if (icon != null) {
				icon.draw(ctx, x + 11, y + (h - 14) / 2, 14,
					enabled && !state.disabled() ? Palette.ON_GLYPH : labelColor(state, false));
			}
			drawLabel(ctx, font, x + 36, middle(y, h), w - 41, label, false, labelColor(state, enabled));
		} finally {
			matrix.popMatrix();
		}
		if (state.focused() && !state.disabled()) focus(ctx, x, y, w, h);
	}

	public static void colorSwatch(DrawContext ctx,int centerX,int centerY,int diameter,int color) {
		NvgCanvas.circle(ctx,centerX,centerY,diameter/2f,color);
	}

	public static void charge(DrawContext ctx,int x,int y,int w,int h,int radius,float fraction,boolean disabled) {
		NvgCanvas.filledPanel(ctx,x,y,w,h,radius,normalized(fraction),disabled?(Palette.LAVA&0xFFFFFF)|0x18000000:Palette.LAVA_SOFT);
	}

	public static void toggle(DrawContext ctx, int x, int y, int w, int h, boolean on, UiState state) {
		toggle(ctx, x, y, w, h, on, state, on ? 1f : 0f);
	}

	public static void toggle(DrawContext ctx, int x, int y, int w, int h, boolean on, UiState state, float position) {
		if (w < 4 || h < 4) return;
		int inset = h >= 16 ? 2 : 1;
		int knob = Math.min(w, h) - inset * 2;
		int track = on ? (state.disabled() ? Palette.LAVA_SOFT : Palette.LAVA)
			: surface(state, Palette.GLASS_HI);
		NvgCanvas.panel(ctx, x, y, w, h, h / 2, track);
		int kx = x + inset + Math.round((w - 2 * inset - knob) * normalized(position));
		NvgCanvas.panel(ctx, kx, y + (h - knob) / 2, knob, knob, knob / 2, labelColor(state, true));
		if (state.focused() && !state.disabled()) focus(ctx, x, y, w, h);
	}

	public static void slider(DrawContext ctx, int x, int y, int w, int h, float fraction, UiState state) {
		if (w <= 0 || h <= 0) return;
		float normalized = normalized(fraction);
		int rail = state.down() ? Math.min(h + 2, 5) : state.hot() ? Math.min(h + 1, 4) : Math.min(h, 4);
		int top = y + (h - rail) / 2;
		NvgCanvas.panel(ctx, x, top, w, rail, rail / 2, surface(state, Palette.GLASS_HI));
		int fill = Math.round(w * normalized);
		NvgCanvas.panel(ctx, x, top, fill, rail, rail / 2, labelColor(state, true));
		if (state.hot() || state.down()) {
			int thumbW = state.down() ? 13 : 11, thumbH = state.down() ? 8 : 7;
			int tx = Math.clamp(x + fill - thumbW / 2, x, x + w - thumbW);
			int ty = y + (h - thumbH) / 2;
			NvgCanvas.panel(ctx, tx - 1, ty - 1, thumbW + 2, thumbH + 2, (thumbH + 2) / 2, 0x45000000);
			NvgCanvas.panel(ctx, tx, ty, thumbW, thumbH, thumbH / 2, Palette.TEXT);
		}
		if (state.focused() && !state.disabled()) focus(ctx, x, y, w, h);
	}

	static void field(DrawContext ctx, int x, int y, int w, int h, UiState state) {
		NvgCanvas.glass(ctx, x, y, w, h, 10, 12.5f, state.focused() ? 0x80211C2C : 0x58211C2C, .5f);
		if (state.focused() && !state.disabled()) focus(ctx, x, y, w, h);
	}

	static final int FONT_HEIGHT = 9;
	static int middle(int y, int h) { return y + (h - FONT_HEIGHT) / 2; }
	private static int pad(int h) { return Math.clamp(h / 4, 3, 12); }
	private static int iconSize(int h) { return Math.clamp(Math.round(h * .56f), 2, 20); }
	private static float normalized(float value) { return Float.isNaN(value) ? 0 : Math.clamp(value, 0f, 1f); }

	private static int surface(UiState state, int normal) {
		if (state.down()) return Palette.GLASS_PRESS;
		if (state.hot() && normal != Palette.GLASS_HI) return Palette.GLASS_HI;
		return normal;
	}

	private static int labelColor(UiState state, boolean bright) {
		return state.disabled() ? Palette.DISABLED : bright || state.hot() ? Palette.TEXT : Palette.DIM;
	}

	private static void focus(DrawContext ctx, int x, int y, int w, int h) {
		outline(ctx, x - 1, y - 1, w + 2, h + 2, Palette.FOCUS);
	}

    private static void outline(DrawContext ctx,int x,int y,int w,int h,int color) {
        NvgCanvas.roundedOutline(ctx,x,y,w,h,8,.8f,color);
    }

    private static void drawLabel(DrawContext ctx, TextRenderer font, int x, int top, int limit,
			String label, boolean bold, int color) {
		if (limit < 1 || label.isEmpty()) return;
		Text text = styled(label, bold);
		if (NvgCanvas.width(text) > limit) {
			String ellipsis = "…";
			if (NvgCanvas.width(styled(ellipsis, bold)) > limit) return;
			int end = label.length();
			do {
				end = label.offsetByCodePoints(end, -1);
				text = styled(label.substring(0, end) + ellipsis, bold);
			} while (NvgCanvas.width(text) > limit && end > 0);
		}
		NvgCanvas.text(ctx, font, text, x, top, color, false);
	}

	private static Text styled(String text, boolean bold) {
		return bold ? Text.literal(text).formatted(Formatting.BOLD) : Text.literal(text);
	}
}
