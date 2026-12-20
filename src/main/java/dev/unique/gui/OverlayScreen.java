package dev.unique.gui;

import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleManager;
import dev.unique.setting.BindSetting;
import dev.unique.setting.BoolSetting;
import dev.unique.setting.ColorSetting;
import dev.unique.setting.ModeSetting;
import dev.unique.setting.NumberSetting;
import dev.unique.setting.Setting;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * The in-game overlay. Everything on it comes from ModuleManager: the rail is Category.values(),
 * the middle column is the modules of the selected category, the right column is the selected
 * module's bind and settings. Adding a module or a category needs no change here.
 *
 * Flat first pass: blur, the live seam and the window open motion come with the render layer.
 */
public class OverlayScreen extends Screen {
	private static final int W = 460, H = 280, RAIL = 34, ROW = 16, MOD_COL = 150;

	private Category category = Category.values()[0];
	private Module selected;
	private boolean listeningForBind;
	private NumberSetting dragging;

	public OverlayScreen() {
		super(Text.literal("Unique"));
	}

	private int left() {
		return (width - W) / 2;
	}

	private int top() {
		return (height - H) / 2;
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		super.render(ctx, mouseX, mouseY, delta);
		int x = left(), y = top();
		ctx.fill(x, y, x + W, y + H, Palette.PANEL);
		ctx.fill(x, y, x + W, y + 2, Palette.EMBER);

		// Rail: one tile per category. The selected tile itself fills and takes the accent.
		Category[] cats = Category.values();
		for (int i = 0; i < cats.length; i++) {
			int ty = y + 8 + i * (RAIL - 4);
			boolean on = cats[i] == category;
			if (on) ctx.fill(x + 4, ty, x + RAIL - 4, ty + RAIL - 8, Palette.GROUP);
			String letter = cats[i].displayName().substring(0, 1);
			ctx.drawCenteredTextWithShadow(textRenderer, letter, x + RAIL / 2, ty + 9, on ? Palette.EMBER : Palette.MUTED);
		}
		ctx.fill(x + RAIL, y + 2, x + RAIL + 1, y + H, Palette.LINE);

		// Header
		ctx.drawTextWithShadow(textRenderer, category.displayName(), x + RAIL + 10, y + 10, Palette.TEXT);

		// Modules of this category
		List<Module> mods = ModuleManager.in(category);
		int my = y + 28;
		for (Module m : mods) {
			boolean hover = in(mouseX, mouseY, x + RAIL + 6, my, MOD_COL, ROW);
			if (m == selected) ctx.fill(x + RAIL + 6, my, x + RAIL + 6 + MOD_COL, my + ROW, Palette.GROUP);
			int box = m.isEnabled() ? Palette.EMBER : Palette.LINE;
			ctx.fill(x + RAIL + 10, my + 4, x + RAIL + 18, my + 12, box);
			ctx.drawTextWithShadow(textRenderer, m.name(), x + RAIL + 24, my + 4,
				m.isEnabled() || hover ? Palette.TEXT : Palette.MUTED);
			my += ROW;
		}
		if (mods.isEmpty()) ctx.drawTextWithShadow(textRenderer, "No modules", x + RAIL + 10, my + 4, Palette.MUTED);

		// Settings of the selected module
		if (selected != null && selected.category() == category) {
			int sx = x + RAIL + MOD_COL + 16, sw = W - (RAIL + MOD_COL + 24), sy = y + 28;
			BindSetting bind = selected.bind();
			String keyName = listeningForBind ? "press a key" : bind.isBound() ? keyName(bind.key()) : "none";
			row(ctx, sx, sy, sw, "Bind", keyName + " · " + bind.mode().name().toLowerCase(Locale.ROOT), listeningForBind);
			sy += ROW + 2;
			for (Setting<?> s : selected.settings()) {
				if (!s.isVisible()) continue;
				if (s instanceof NumberSetting n) {
					ctx.fill(sx, sy, sx + sw, sy + ROW, Palette.INK);
					ctx.fill(sx, sy, sx + (int) (sw * n.fraction()), sy + ROW, Palette.EMBER_SOFT);
					ctx.fill(sx + (int) (sw * n.fraction()) - 1, sy, sx + (int) (sw * n.fraction()) + 1, sy + ROW, Palette.EMBER);
					ctx.drawTextWithShadow(textRenderer, n.name(), sx + 4, sy + 4, Palette.TEXT);
					String v = String.format(Locale.ROOT, "%.1f", n.get());
					ctx.drawTextWithShadow(textRenderer, v, sx + sw - 4 - textRenderer.getWidth(v), sy + 4, Palette.DATA);
				} else if (s instanceof BoolSetting b) {
					ctx.fill(sx, sy + 4, sx + 8, sy + 12, b.on() ? Palette.EMBER : Palette.LINE);
					ctx.drawTextWithShadow(textRenderer, b.name(), sx + 14, sy + 4, b.on() ? Palette.TEXT : Palette.MUTED);
				} else if (s instanceof ModeSetting m) {
					row(ctx, sx, sy, sw, m.name(), m.get(), false);
				} else if (s instanceof ColorSetting c) {
					ctx.drawTextWithShadow(textRenderer, c.name(), sx + 4, sy + 4, Palette.TEXT);
					ctx.fill(sx + sw - 22, sy + 4, sx + sw - 4, sy + 12, c.argb() | 0xFF000000);
				}
				sy += ROW + 2;
			}
		}
	}

	private void row(DrawContext ctx, int x, int y, int w, String label, String value, boolean hot) {
		ctx.drawTextWithShadow(textRenderer, label, x + 4, y + 4, Palette.MUTED);
		ctx.drawTextWithShadow(textRenderer, value, x + w - 4 - textRenderer.getWidth(value), y + 4, hot ? Palette.EMBER : Palette.TEXT);
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		double mx = click.x(), my = click.y();
		int button = click.button();
		int x = left(), y = top();

		Category[] cats = Category.values();
		for (int i = 0; i < cats.length; i++) {
			int ty = y + 8 + i * (RAIL - 4);
			if (in(mx, my, x + 4, ty, RAIL - 8, RAIL - 8)) {
				category = cats[i];
				listeningForBind = false;
				return true;
			}
		}

		int rowY = y + 28;
		for (Module m : ModuleManager.in(category)) {
			if (in(mx, my, x + RAIL + 6, rowY, MOD_COL, ROW)) {
				if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) m.toggle();
				else selected = m;
				listeningForBind = false;
				return true;
			}
			rowY += ROW;
		}

		if (selected != null && selected.category() == category) {
			int sx = x + RAIL + MOD_COL + 16, sw = W - (RAIL + MOD_COL + 24), sy = y + 28;
			if (in(mx, my, sx, sy, sw, ROW)) {
				if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) listeningForBind = true;
				else selected.bind().setMode(selected.bind().mode() == BindSetting.Mode.TOGGLE ? BindSetting.Mode.HOLD : BindSetting.Mode.TOGGLE);
				return true;
			}
			sy += ROW + 2;
			for (Setting<?> s : selected.settings()) {
				if (!s.isVisible()) continue;
				if (in(mx, my, sx, sy, sw, ROW)) {
					if (s instanceof BoolSetting b) b.toggle();
					else if (s instanceof ModeSetting m) m.cycle(button == GLFW.GLFW_MOUSE_BUTTON_LEFT ? 1 : -1);
					else if (s instanceof NumberSetting n) {
						dragging = n;
						n.setFraction((mx - sx) / sw);
					}
					return true;
				}
				sy += ROW + 2;
			}
		}
		return super.mouseClicked(click, doubled);
	}

	@Override
	public boolean mouseDragged(Click click, double dx, double dy) {
		if (dragging != null) {
			int sx = left() + RAIL + MOD_COL + 16, sw = W - (RAIL + MOD_COL + 24);
			dragging.setFraction((click.x() - sx) / sw);
			return true;
		}
		return super.mouseDragged(click, dx, dy);
	}

	@Override
	public boolean mouseReleased(Click click) {
		dragging = null;
		return super.mouseReleased(click);
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		if (listeningForBind && selected != null) {
			int key = input.key();
			selected.bind().set(key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_DELETE ? BindSetting.NONE : key);
			listeningForBind = false;
			return true;
		}
		return super.keyPressed(input);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	private static String keyName(int key) {
		return InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText().getString();
	}

	private static boolean in(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}
}
