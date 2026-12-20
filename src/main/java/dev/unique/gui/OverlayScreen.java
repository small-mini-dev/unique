package dev.unique.gui;

import dev.unique.render.NvgCanvas;

import com.google.gson.JsonObject;
import dev.unique.config.Checkpoints;
import dev.unique.config.ProfileManager;
import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleManager;
import dev.unique.setting.BindSetting;
import dev.unique.setting.BoolSetting;
import dev.unique.setting.ColorSetting;
import dev.unique.setting.ModeSetting;
import dev.unique.setting.NumberSetting;
import dev.unique.setting.Setting;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

public final class OverlayScreen extends Screen {
	private record Tab(String name, Category category) {}
	private record Box(int x, int y, int w, int h) {
		boolean contains(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}
	private static final int TAB_HEIGHT = 18, ROW = 19, TILE_HEIGHT = 34, GAP = 5;
	private static final List<Tab> TABS = tabs();
	private Tab tab = TABS.getFirst();
	private Module selected;
	private NumberSetting dragging;
	private boolean listening;
	private int scroll, settingsScroll;
	private TextFieldWidget nameField;
	private String status = "", previewedProfile;
	private JsonObject previewState;
	private List<String> profileNames = List.of();

	public OverlayScreen() {
		super(Text.literal("Unique"));
	}

	private static List<Tab> tabs() {
		var tabs = new ArrayList<Tab>();
		tabs.add(new Tab("Home", null));
		for (Category cat : List.of(Category.COMBAT, Category.WORLD, Category.MOVEMENT, Category.MISC, Category.HUD, Category.STREAM)) {
			tabs.add(new Tab(cat.displayName(), cat));
		}
		tabs.add(new Tab("Presets", null));
		tabs.add(new Tab("Checkpoints", null));
		tabs.add(new Tab("Settings", null));
		return List.copyOf(tabs);
	}

	private int panelWidth() { return Math.min(544, width - 18); }
	private int panelHeight() { return Math.min(300, height - 12); }
	private int left() { return (width - panelWidth()) / 2; }
	private int top() { return (height - panelHeight()) / 2; }
	private int rail() { return panelWidth() > 385 ? 103 : 85; }
	private int tabStep() { return Math.max(12, Math.min(TAB_HEIGHT, (panelHeight() - 31) / TABS.size())); }
	private int contentX() { return left() + rail() + 10; }
	private int contentWidth() { return panelWidth() - rail() - 20; }
	private int listWidth() { return Math.max(64, contentWidth() * 43 / 100); }
	private int contentY() { return top() + 32; }
	private int footerY() { return top() + panelHeight() - 24; }
	private int paneX() { return contentX() + listWidth() + 9; }
	private int paneWidth() { return contentX() + contentWidth() - paneX(); }
	private boolean profiles() { return tab.name.equals("Presets"); }
	private boolean checkpoints() { return tab.name.equals("Checkpoints"); }

	@Override
	protected void init() {
		nameField = new TextFieldWidget(textRenderer, contentX(), footerY(), Math.max(50, listWidth() - 45), 16, Text.literal("Name"));
		nameField.setMaxLength(32);
		nameField.setPlaceholder(Text.literal("Name"));
		addDrawableChild(nameField);
		nameField.setVisible(profiles() || checkpoints());
	}

	@Override
	public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
		applyBlur(ctx);
		ctx.fill(0, 0, width, height, 0x52090610);
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		NvgCanvas.begin(ctx);
		try {
			Glass.panel(ctx, left(), top(), panelWidth(), panelHeight(), 10, 0xAD211A2B);
			Glass.logo(ctx, client, left() + 9, top() + 8, 12);
			label(ctx, "unique", left() + 26, top() + 10, Glass.TEXT, true, rail() - 30);
			for (int i = 0; i < TABS.size(); i++) {
				Tab entry = TABS.get(i);
				Box row = tabBox(i);
				row(ctx, row, entry.name, entry == tab, row.contains(mouseX, mouseY));
			}
			NvgCanvas.fill(ctx, left() + rail(), top() + 8, left() + rail() + 1, top() + panelHeight() - 8, 0x24FFFFFF);
			label(ctx, tab.name, contentX(), top() + 11, Glass.TEXT, true, contentWidth());
			if (tab.category != null) renderModules(ctx, mouseX, mouseY);
			else if (profiles() || checkpoints()) renderCollections(ctx, mouseX, mouseY);
			else if (tab.name.equals("Settings")) {
				Box options = new Box(contentX(), contentY(), Math.min(115, contentWidth()), ROW);
				row(ctx, options, "Minecraft options", false, options.contains(mouseX, mouseY));
			} else if (client.player != null) {
				label(ctx, client.player.getName().getString(), contentX(), contentY(), Glass.TEXT, true, contentWidth());
				label(ctx, client.getCurrentServerEntry() == null ? "Singleplayer" : client.getCurrentServerEntry().address,
					contentX(), contentY() + ROW, Glass.DIM, false, contentWidth());
				row(ctx, new Box(contentX(), contentY() + ROW * 2, Math.min(145, contentWidth()), ROW),
					"Preset: " + ProfileManager.current(), true, false);
			}
			super.render(ctx, mouseX, mouseY, delta);
		} finally {
			NvgCanvas.end();
		}
	}

	private Box tabBox(int index) {
		return new Box(left() + 5, top() + 25 + index * tabStep(), rail() - 10, tabStep() - 1);
	}

	private void renderModules(DrawContext ctx, int mx, int my) {
		List<Module> modules = ModuleManager.in(tab.category);
		if (modules.isEmpty()) label(ctx, "No modules", contentX(), contentY() + 4, Glass.DIM, false, contentWidth());
		for (int i = 0; i < modules.size(); i++) {
			Box tile = tileBox(i);
			if (tile.y < contentY() || tile.y + tile.h > footerY() + 14) continue;
			Module module = modules.get(i);
			Glass.panel(ctx, tile.x, tile.y, tile.w, tile.h, 6, tile.contains(mx, my) || module == selected ? Glass.SELECTED : Glass.RAISED);
			if (module.isEnabled()) Glass.panel(ctx, tile.x, tile.y, tile.w, tile.h, 6, Palette.LAVA_SOFT);
			label(ctx, module.name(), tile.x + 5, tile.y + tile.h - 12, Glass.TEXT, module.isEnabled(), tile.w - 10);
			if (module.bind().isBound()) label(ctx, keyName(module.bind().key()), tile.x + 5, tile.y + 4, Glass.DIM, false, tile.w - 10);
		}
		if (selected == null) return;
		Glass.panel(ctx, paneX(), contentY(), paneWidth(), footerY() + 14 - contentY(), 8, Glass.SURFACE);
		label(ctx, selected.name(), paneX() + 6, contentY() + 5, Glass.TEXT, true, paneWidth() - 12);
		int y = contentY() + 18;
		var bind = selected.bind();
		String key = listening ? "Press a key" : (bind.isBound() ? keyName(bind.key()) : "None") + " / " + bind.mode().name().toLowerCase(Locale.ROOT);
		pair(ctx, y, "Bind", key, listening);
		List<Setting<?>> visible = selected.settings().stream().filter(Setting::isVisible).toList();
		settingsScroll = Math.min(settingsScroll, Math.max(0, visible.size() - visibleSettings()));
		for (int i = settingsScroll; i < visible.size() && i < settingsScroll + visibleSettings(); i++) {
			Setting<?> setting = visible.get(i);
			int sy = y + ROW * (i - settingsScroll + 1);
			if (setting instanceof NumberSetting number) {
				int trackWidth = paneWidth() - 12;
				NvgCanvas.fill(ctx, paneX() + 6, sy + 15, paneX() + 6 + trackWidth, sy + 17, 0x34FFFFFF);
				NvgCanvas.fill(ctx, paneX() + 6, sy + 15, paneX() + 6 + (int) (trackWidth * number.fraction()), sy + 17, Palette.LAVA);
				pair(ctx, sy, setting.name(), String.format(Locale.ROOT, "%.1f", number.get()), false);
			} else if (setting instanceof BoolSetting bool) pair(ctx, sy, setting.name(), bool.on() ? "On" : "Off", bool.on());
			else if (setting instanceof ColorSetting color) {
				pair(ctx, sy, setting.name(), "", false);
				NvgCanvas.fill(ctx, paneX() + paneWidth() - 19, sy + 5, paneX() + paneWidth() - 6, sy + 13, color.argb() | 0xFF000000);
			} else pair(ctx, sy, setting.name(), String.valueOf(setting.get()), false);
		}
	}

	private int visibleSettings() { return Math.max(0, (footerY() + 14 - contentY() - 18) / ROW - 1); }
	private Box tileBox(int i) {
		int w = (listWidth() - GAP) / 2;
		return new Box(contentX() + i % 2 * (w + GAP), contentY() + (i / 2 - scroll) * (TILE_HEIGHT + GAP), w, TILE_HEIGHT);
	}

	private int collectionRows() { return Math.max(0, (footerY() - contentY() - 5) / ROW); }
	private Box collectionBox(int i) {
		return new Box(contentX(), contentY() + (i - scroll) * ROW, listWidth(), ROW - 2);
	}

	private void renderCollections(DrawContext ctx, int mx, int my) {
		if (profiles()) {
			List<String> names = profileNames;
			String preview = ProfileManager.current();
			scroll = Math.min(scroll, Math.max(0, names.size() - collectionRows()));
			for (int i = scroll; i < names.size() && i < scroll + collectionRows(); i++) {
				Box box = collectionBox(i);
				String name = names.get(i);
				boolean hover = box.contains(mx, my);
				row(ctx, box, name, name.equals(ProfileManager.current()), hover);
				if (hover) preview = name;
			}
			if (!preview.equals(previewedProfile)) {
				previewState = ProfileManager.preview(preview);
				previewedProfile = preview;
			}
			Glass.panel(ctx, paneX(), contentY(), paneWidth(), Math.min(105, footerY() - contentY()), 8, Glass.RAISED);
			label(ctx, preview, paneX() + 6, contentY() + 7, Glass.TEXT, true, paneWidth() - 12);
			int y = contentY() + 24;
			for (Module module : ModuleManager.all()) {
				if (y + 8 >= Math.min(contentY() + 105, footerY())) break;
				if (previewState.get(module.name()) instanceof JsonObject data && data.has("enabled")
					&& data.get("enabled").isJsonPrimitive() && data.get("enabled").getAsBoolean()) {
					label(ctx, module.name(), paneX() + 6, y, Glass.DIM, false, paneWidth() - 12);
					y += 11;
				}
			}
		} else {
			List<Checkpoints.Point> points = Checkpoints.list(client);
			Checkpoints.Point tracked = Checkpoints.tracked(client), preview = tracked;
			scroll = Math.min(scroll, Math.max(0, points.size() - collectionRows()));
			if (points.isEmpty()) label(ctx, "No checkpoints", contentX(), contentY() + 4, Glass.DIM, false, listWidth());
			for (int i = scroll; i < points.size() && i < scroll + collectionRows(); i++) {
				Box box = collectionBox(i);
				var point = points.get(i);
				boolean hover = box.contains(mx, my);
				row(ctx, box, point.name(), point.equals(tracked), hover);
				if (hover) preview = point;
			}
			Glass.panel(ctx, paneX(), contentY(), paneWidth(), Math.min(82, footerY() - contentY()), 8, Glass.RAISED);
			label(ctx, preview == null ? "No checkpoint tracked" : preview.name(), paneX() + 6, contentY() + 7,
				Glass.TEXT, true, paneWidth() - 12);
			if (preview != null && footerY() - contentY() > 58) {
				UniqueHud.compass(ctx, client, paneX() + 6, contentY() + 25, paneWidth() - 12, preview);
				label(ctx, preview.distance(client) + " m", paneX() + 6, contentY() + 51, Palette.SOUL, false, paneWidth() - 12);
			}
		}
		Box save = saveBox();
		row(ctx, save, profiles() ? "Save" : "Add here", true, save.contains(mx, my));
		if (!status.isEmpty()) label(ctx, status, paneX(), footerY() + 4, Glass.DIM, false, paneWidth());
	}

	private Box saveBox() {
		return new Box(contentX() + listWidth() - 42, footerY(), 42, 16);
	}

	private void row(DrawContext ctx, Box b, String value, boolean selected, boolean hovered) {
		if (hovered || selected) Glass.panel(ctx, b.x, b.y, b.w, b.h, 5, Glass.SELECTED);
		label(ctx, value, b.x + 5, b.y + (b.h - 8) / 2, selected || hovered ? Glass.TEXT : Glass.DIM, selected, b.w - 10);
	}

	private void pair(DrawContext ctx, int y, String name, String value, boolean active) {
		int maxValue = Math.max(18, paneWidth() * 48 / 100);
		String right = NvgCanvas.trim(value, maxValue);
		int x = paneX() + paneWidth() - NvgCanvas.width(right) - 6;
		label(ctx, name, paneX() + 6, y + 3, Glass.TEXT, false, x - paneX() - 17);
		NvgCanvas.text(ctx, textRenderer, right, x, y + 3, active ? Palette.LAVA : Glass.DIM, false);
	}

	private void label(DrawContext ctx, String value, int x, int y, int color, boolean bold, int maxWidth) {
		if (maxWidth <= 0) return;
		Text text = Text.literal(NvgCanvas.trim(value, maxWidth));
		NvgCanvas.text(ctx, textRenderer, bold ? text.copy().formatted(Formatting.BOLD) : text, x, y, color, false);
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		double mx = click.x(), my = click.y();
		boolean leftClick = click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT;
		for (int i = 0; i < TABS.size(); i++) {
			if (leftClick && tabBox(i).contains(mx, my)) {
				tab = TABS.get(i);
				selected = tab.category == null ? null : ModuleManager.in(tab.category).stream().findFirst().orElse(null);
				scroll = settingsScroll = 0;
				listening = false;
				status = "";
				nameField.setText("");
				nameField.setVisible(profiles() || checkpoints());
				if (profiles()) profileNames = ProfileManager.profiles();
				previewedProfile = null;
				setFocused(null);
				return true;
			}
		}
		if (tab.category != null) return clickModules(click, doubled, leftClick);
		if (leftClick && tab.name.equals("Settings") && new Box(contentX(), contentY(), Math.min(115, contentWidth()), ROW).contains(mx, my)) {
			client.setScreen(new OptionsScreen(this, client.options));
			return true;
		}
		if (leftClick && (profiles() || checkpoints())) {
			if (saveBox().contains(mx, my)) {
				save();
				return true;
			}
			List<?> rows = profiles() ? profileNames : Checkpoints.list(client);
			for (int i = scroll; i < rows.size() && i < scroll + collectionRows(); i++) {
				if (!collectionBox(i).contains(mx, my)) continue;
				if (profiles()) {
					status = ProfileManager.load((String) rows.get(i)) ? "Config loaded" : "Could not load config";
					previewedProfile = null;
				}
				else Checkpoints.toggle(client, (Checkpoints.Point) rows.get(i));
				return true;
			}
		}
		return super.mouseClicked(click, doubled);
	}

	private boolean clickModules(Click click, boolean doubled, boolean leftClick) {
		List<Module> modules = ModuleManager.in(tab.category);
		for (int i = 0; i < modules.size(); i++) {
			Box tile = tileBox(i);
			if (tile.y < contentY() || tile.y + tile.h > footerY() + 14 || !tile.contains(click.x(), click.y())) continue;
			if (leftClick) modules.get(i).toggle();
			else {
				selected = modules.get(i);
				settingsScroll = 0;
			}
			listening = false;
			return true;
		}
		if (selected == null) return super.mouseClicked(click, doubled);
		int bindY = contentY() + 18;
		if (new Box(paneX(), bindY, paneWidth(), ROW).contains(click.x(), click.y())) {
			var bind = selected.bind();
			if (leftClick) listening = true;
			else bind.setMode(bind.mode() == BindSetting.Mode.TOGGLE ? BindSetting.Mode.HOLD : BindSetting.Mode.TOGGLE);
			return true;
		}
		List<Setting<?>> settings = selected.settings().stream().filter(Setting::isVisible).toList();
		for (int i = settingsScroll; i < settings.size() && i < settingsScroll + visibleSettings(); i++) {
			if (!new Box(paneX(), bindY + ROW * (i - settingsScroll + 1), paneWidth(), ROW).contains(click.x(), click.y())) continue;
			Setting<?> s = settings.get(i);
			if (s instanceof BoolSetting bool) bool.toggle();
			else if (s instanceof ModeSetting mode) mode.cycle(leftClick ? 1 : -1);
			else if (s instanceof NumberSetting number) {
				dragging = number;
				slide(click.x());
			}
			return true;
		}
		return super.mouseClicked(click, doubled);
	}

	private void save() {
		String name = nameField.getText().strip();
		if (profiles()) {
			if (!ProfileManager.validName(name)) status = "Enter a config name";
			else if (ProfileManager.profiles().stream().anyMatch(existing -> existing.equalsIgnoreCase(name))) status = "Name already in use";
			else if (ProfileManager.save(name)) {
				status = "Config saved";
				nameField.setText("");
				profileNames = ProfileManager.profiles();
				previewedProfile = null;
			} else status = "Could not save config";
		} else if (Checkpoints.add(client, name)) {
			status = "Checkpoint saved";
			nameField.setText("");
		} else status = "Could not save checkpoint";
	}

	@Override
	public boolean mouseScrolled(double x, double y, double h, double v) {
		if (v == 0) return false;
		int step = v < 0 ? 1 : -1;
		if (tab.category != null && x >= paneX() && selected != null) {
			long count = selected.settings().stream().filter(Setting::isVisible).count();
			settingsScroll = Math.clamp(settingsScroll + step, 0, Math.max(0, (int) count - visibleSettings()));
		} else if (tab.category != null) {
			int rows = (ModuleManager.in(tab.category).size() + 1) / 2;
			int shown = Math.max(1, (footerY() + 14 - contentY() + GAP) / (TILE_HEIGHT + GAP));
			scroll = Math.clamp(scroll + step, 0, Math.max(0, rows - shown));
		} else if (profiles() || checkpoints()) {
			int size = profiles() ? profileNames.size() : Checkpoints.list(client).size();
			scroll = Math.clamp(scroll + step, 0, Math.max(0, size - collectionRows()));
		} else return false;
		return true;
	}

	private void slide(double x) { dragging.setFraction((x - paneX() - 6) / Math.max(1, paneWidth() - 12)); }

	@Override
	public boolean mouseDragged(Click click, double dx, double dy) {
		if (dragging == null) return super.mouseDragged(click, dx, dy);
		slide(click.x());
		return true;
	}

	@Override
	public boolean mouseReleased(Click click) {
		dragging = null;
		return super.mouseReleased(click);
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		int key = input.key();
		if (listening && selected != null) {
			selected.bind().set(key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_DELETE ? BindSetting.NONE : key);
			listening = false;
			return true;
		}
		if ((profiles() || checkpoints()) && nameField.isFocused() && key == GLFW.GLFW_KEY_ENTER) {
			save();
			return true;
		}
		return super.keyPressed(input);
	}

	@Override
	public boolean shouldPause() { return false; }

	private static String keyName(int key) {
		return InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText().getString();
	}
}
