package dev.unique.gui.component;

import dev.unique.gui.Palette;
import dev.unique.gui.overlay.OverlayLayout.Box;
import dev.unique.render.NvgCanvas;
import dev.unique.setting.ColorSetting;
import java.awt.Color;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

/** Clean rounded square color picker with 2D palette, vertical hue strip and preset swatches. */
public final class ColorPicker {
	private static final int SIZE = 144, PAD = 11, HUE_W = 6, SWATCH = 12;
	private static final int[] PRESETS = {
		0xFFFF8F4A, 0xFF76DCC0, 0xFFC1A6F5, 0xFFFF4D6A, 0xFF5FE0D8, 0xFFE6BE75, 0xFFF4F1F6
	};
	private ColorSetting setting;
	private Box bounds;
	private float hue, sat, bri;
	private int dragMode; // 0 = none, 1 = field, 2 = hue

	public boolean active() { return setting != null; }
	public void close() { setting = null; dragMode = 0; }

	public void open(ColorSetting setting, Box anchor, Box area) {
		this.setting = setting;
		dragMode = 0;
		syncFromSetting();
		int h = SIZE + 4;
		int y = anchor.bottom() + 4;
		if (y + h > area.bottom()) y = anchor.y() - h - 4;
		int x = Math.clamp(anchor.right() - SIZE, area.x(), Math.max(area.x(), area.right() - SIZE));
		bounds = new Box(x, Math.clamp(y, area.y(), Math.max(area.y(), area.bottom() - h)), SIZE, h);
	}

	private void syncFromSetting() {
		int argb = setting.argb();
		float[] hsb = Color.RGBtoHSB((argb >>> 16) & 255, (argb >>> 8) & 255, argb & 255, null);
		hue = hsb[0];
		sat = hsb[1];
		bri = hsb[2];
	}

	private void applyColor() {
		int rgb = Color.HSBtoRGB(hue, sat, bri) & 0xFFFFFF;
		setting.set(0xFF000000 | rgb);
	}

	private Box fieldBox() {
		return new Box(bounds.x() + PAD, bounds.y() + PAD, bounds.w() - PAD * 2 - HUE_W - 8, bounds.h() - PAD * 2 - SWATCH - 10);
	}

	private Box hueBox() {
		Box f = fieldBox();
		return new Box(f.right() + 8, f.y(), HUE_W, f.h());
	}

	private int swatchY() {
		return fieldBox().bottom() + 10 + SWATCH / 2;
	}

	private int swatchX(int i) {
		int left = bounds.x() + PAD;
		int width = bounds.w() - PAD * 2;
		float step = (width - SWATCH) / (float) (PRESETS.length - 1);
		return Math.round(left + SWATCH / 2f + i * step);
	}

	public void draw(DrawContext ctx, int mx, int my) {
		if (!active()) return;
		if (!setting.isVisible()) { close(); return; }
		NvgCanvas.glass(ctx, bounds.x(), bounds.y(), bounds.w(), bounds.h(), 18, 12.5f, 0x78211C2C, .5f);
		Box f = fieldBox();
		int pureHue = Color.HSBtoRGB(hue, 1f, 1f);
		NvgCanvas.colorField(ctx, f.x(), f.y(), f.w(), f.h(), 12, pureHue);
		float hx = f.x() + sat * f.w();
		float hy = f.y() + (1f - bri) * f.h();
		NvgCanvas.circle(ctx, hx, hy, 6.2f, 0x55000000);
		NvgCanvas.circle(ctx, hx, hy, 5.2f, Palette.TEXT);
		NvgCanvas.circle(ctx, hx, hy, 3.4f, setting.argb() | 0xFF000000);

		Box hb = hueBox();
		NvgCanvas.hueBar(ctx, hb.x(), hb.y(), hb.w(), hb.h(), HUE_W / 2);
		float tx = hb.x() + hb.w() / 2f;
		float ty = hb.y() + hue * hb.h();
		NvgCanvas.circle(ctx, tx, ty, 5.4f, 0x55000000);
		NvgCanvas.circle(ctx, tx, ty, 4.6f, Palette.TEXT);
		NvgCanvas.circle(ctx, tx, ty, 3.0f, pureHue | 0xFF000000);

		int sy = swatchY();
		int current = setting.argb() | 0xFF000000;
		for (int i = 0; i < PRESETS.length; i++) {
			int sx = swatchX(i);
			int preset = PRESETS[i];
			boolean selected = (preset & 0xFFFFFF) == (current & 0xFFFFFF);
			boolean hot = Math.hypot(mx - sx, my - sy) <= SWATCH / 2f + 2;
			if (selected) NvgCanvas.circle(ctx, sx, sy, SWATCH / 2f + 2f, Palette.TEXT);
			else if (hot) NvgCanvas.circle(ctx, sx, sy, SWATCH / 2f + 1.8f, Palette.GLASS_HI);
			Controls.colorSwatch(ctx, sx, sy, hot && !selected ? SWATCH + 1 : SWATCH, preset);
		}
	}

	public boolean press(double x, double y, int button) {
		if (!active()) return false;
		if (!bounds.contains(x, y)) { close(); return true; }
		if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) return true;
		Box f = fieldBox();
		if (f.contains(x, y)) {
			dragMode = 1;
			updateField(x, y);
			return true;
		}
		Box hb = hueBox();
		if (new Box(hb.x() - 4, hb.y() - 3, hb.w() + 8, hb.h() + 6).contains(x, y)) {
			dragMode = 2;
			updateHue(y);
			return true;
		}
		int sy = swatchY();
		for (int i = 0; i < PRESETS.length; i++) {
			if (Math.hypot(x - swatchX(i), y - sy) <= SWATCH / 2f + 3) {
				setting.set(PRESETS[i]);
				syncFromSetting();
				return true;
			}
		}
		return true;
	}

	public boolean drag(double x, double y) {
		if (!active() || dragMode == 0) return false;
		if (dragMode == 1) updateField(x, y);
		else if (dragMode == 2) updateHue(y);
		return true;
	}

	public boolean release(int button) {
		if (!active()) return false;
		if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) dragMode = 0;
		return true;
	}

	public boolean key(int key) {
		if (!active()) return false;
		if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
			close();
			return true;
		}
		return true;
	}

	private void updateField(double x, double y) {
		Box f = fieldBox();
		sat = (float) Math.clamp((x - f.x()) / f.w(), 0, 1);
		bri = 1f - (float) Math.clamp((y - f.y()) / f.h(), 0, 1);
		applyColor();
	}

	private void updateHue(double y) {
		Box hb = hueBox();
		hue = (float) Math.clamp((y - hb.y()) / hb.h(), 0, 1);
		applyColor();
	}
}
