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
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

/**
 * The in-game overlay. Everything on it comes from ModuleManager: the rail is Category.values(),
 * the middle column is the modules of the selected category, the right column is the selected
 * module's bind and settings. Adding a module or a category needs no change here.
 *
 * State rule (DESIGN.md): a word that is on stands heavy and bright, a word that is off is light
 * and ash. No checkboxes, no side bars. With the vanilla font "heavy" is bold; the Mona Sans
 * renderer will add the width axis (narrow off, wide on).
 */
public class OverlayScreen extends Screen {
	private static final int W = 460, H = 280, RAIL = 28, ROW = 16, MOD_COL = 140;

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

	private int settingsX() {
		return left() + RAIL + MOD_COL + 12;
	}

	private int settingsW() {
		return W - (RAIL + MOD_COL + 20);
	}

	private static Text word(String s, boolean on) {
		return on ? Text.literal(s).formatted(Formatting.BOLD) : Text.literal(s);
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		super.render(ctx, mouseX, mouseY, delta);
		int x = left(), y = top();
		ctx.fill(x, y, x + W, y + H, Palette.PANEL);
		ctx.fill(x, y, x + W, y + 2, Palette.LINE);
		// Live seam: the overlay measures the in-game time of day
		if (client != null && client.world != null) {
			long t = client.world.getTimeOfDay() % 24000L;
			ctx.fill(x, y, x + (int) (W * (t / 24000.0)), y + 2, Palette.LAVA);
		}

		// Rail: the selected tile itself fills and its glyph turns lava
		Category[] cats = Category.values();
		for (int i = 0; i < cats.length; i++) {
			int ty = y + 8 + i * RAIL;
			boolean on = cats[i] == category;
			if (on) ctx.fill(x + 4, ty, x + RAIL - 4, ty + RAIL - 8, Palette.RAISED);
			String letter = cats[i].displayName().substring(0, 1);
			ctx.drawCenteredTextWithShadow(textRenderer, letter, x + RAIL / 2, ty + 6, on ? Palette.LAVA : Palette.ASH);
		}
		ctx.fill(x + RAIL, y + 2, x + RAIL + 1, y + H, Palette.LINE);
		ctx.drawTextWithShadow(textRenderer, word(category.displayName(), true), x + RAIL + 10, y + 10, Palette.QUARTZ);

		// Modules: the word is the state
		List<Module> mods = ModuleManager.in(category);
		int my = y + 28;
		for (Module m : mods) {
			boolean hover = in(mouseX, mouseY, x + RAIL + 4, my, MOD_COL, ROW);
			if (m == selected) ctx.fill(x + RAIL + 4, my, x + RAIL + 4 + MOD_COL, my + ROW, Palette.RAISED);
			int color = m.isEnabled() || hover ? Palette.QUARTZ : Palette.ASH;
			ctx.drawTextWithShadow(textRenderer, word(m.name(), m.isEnabled()), x + RAIL + 10, my + 4, color);
			if (m.bind().isBound()) {
				String k = keyName(m.bind().key());
				ctx.drawTextWithShadow(textRenderer, k, x + RAIL + MOD_COL - textRenderer.getWidth(k), my + 4, Palette.ASH);
			}
			my += ROW;
		}
		ctx.fill(x + RAIL + MOD_COL + 6, y + 24, x + RAIL + MOD_COL + 7, y + H, Palette.LINE);

		if (selected == null || selected.category() != category) return;
		int sx = settingsX(), sw = settingsW(), sy = y + 28;
		BindSetting bind = selected.bind();
		String keyName = listeningForBind ? "press a key" : bind.isBound() ? keyName(bind.key()) : "none";
		pair(ctx, sx, sy, sw, "Bind", keyName + "  " + bind.mode().name().toLowerCase(Locale.ROOT), listeningForBind);
		sy += ROW + 2;
		for (Setting<?> s : selected.settings()) {
			if (!s.isVisible()) continue;
			if (s instanceof NumberSetting n) {
				int fx = sx + (int) (sw * n.fraction());
				ctx.fill(sx, sy, sx + sw, sy + ROW, Palette.OBSIDIAN);
				ctx.fill(sx, sy, fx, sy + ROW, Palette.LAVA_SOFT);
				ctx.fill(fx - 1, sy, fx + 1, sy + ROW, Palette.LAVA);
				ctx.drawTextWithShadow(textRenderer, n.name(), sx + 4, sy + 4, Palette.QUARTZ);
				String v = String.format(Locale.ROOT, "%.1f", n.get());
				ctx.drawTextWithShadow(textRenderer, v, sx + sw - 4 - textRenderer.getWidth(v), sy + 4, Palette.SOUL);
			} else if (s instanceof BoolSetting b) {
				ctx.drawTextWithShadow(textRenderer, word(b.name(), b.on()), sx, sy + 4, b.on() ? Palette.QUARTZ : Palette.ASH);
			} else if (s instanceof ModeSetting m) {
				ctx.drawTextWithShadow(textRenderer, m.name(), sx, sy + 4, Palette.ASH);
				int mx = sx + sw;
				List<String> modes = m.modes();
				for (int i = modes.size() - 1; i >= 0; i--) {
					Text t = word(modes.get(i), m.is(modes.get(i)));
					mx -= textRenderer.getWidth(t);
					ctx.drawTextWithShadow(textRenderer, t, mx, sy + 4, m.is(modes.get(i)) ? Palette.QUARTZ : Palette.ASH);
					mx -= 8;
				}
			} else if (s instanceof ColorSetting c) {
				ctx.drawTextWithShadow(textRenderer, c.name(), sx, sy + 4, Palette.ASH);
				ctx.fill(sx + sw - 24, sy + 4, sx + sw, sy + 12, c.argb() | 0xFF000000);
			}
			sy += ROW + 2;
		}
	}

	private void pair(DrawContext ctx, int x, int y, int w, String label, String value, boolean hot) {
		ctx.drawTextWithShadow(textRenderer, label, x, y + 4, Palette.ASH);
		ctx.drawTextWithShadow(textRenderer, value, x + w - textRenderer.getWidth(value), y + 4, hot ? Palette.LAVA : Palette.QUARTZ);
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		double mx = click.x(), my = click.y();
		int button = click.button();
		int x = left(), y = top();

		Category[] cats = Category.values();
		for (int i = 0; i < cats.length; i++) {
			int ty = y + 8 + i * RAIL;
			if (in(mx, my, x + 4, ty, RAIL - 8, RAIL - 8)) {
				category = cats[i];
				listeningForBind = false;
				return true;
			}
		}

		int rowY = y + 28;
		for (Module m : ModuleManager.in(category)) {
			if (in(mx, my, x + RAIL + 4, rowY, MOD_COL, ROW)) {
				if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) m.toggle();
				else selected = m;
				listeningForBind = false;
				return true;
			}
			rowY += ROW;
		}

		if (selected != null && selected.category() == category) {
			int sx = settingsX(), sw = settingsW(), sy = y + 28;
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
			dragging.setFraction((click.x() - settingsX()) / settingsW());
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
