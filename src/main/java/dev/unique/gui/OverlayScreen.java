package dev.unique.gui;

import dev.unique.render.NvgCanvas;
import com.google.gson.JsonObject;
import dev.unique.config.Checkpoints;
import dev.unique.config.ProfileManager;
import dev.unique.gui.component.ButtonMotion;
import dev.unique.gui.component.TileMotion;
import dev.unique.gui.component.icons.CategoryIcon;
import dev.unique.gui.component.Controls;
import dev.unique.gui.component.RubikTextField;
import dev.unique.gui.component.UiState;
import dev.unique.gui.overlay.OverlayLayout;
import dev.unique.gui.overlay.OverlayLayout.Box;
import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleManager;
import dev.unique.module.impl.misc.InterfaceOptions;
import dev.unique.setting.BindSetting;
import dev.unique.setting.BoolSetting;
import dev.unique.setting.ColorSetting;
import dev.unique.setting.ModeSetting;
import dev.unique.setting.NumberSetting;
import dev.unique.setting.Setting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

public final class OverlayScreen extends Screen {
	private record Tab(String name, Category category, CategoryIcon icon) {}
	private static final int ROW = 25, GAP = 5, GLASS = 0x14FFFFFF, GLASS_HI = 0x24FFFFFF;
	private static final int DIM = 0x9EF4F1F6, HAIRLINE = 0x10FFFFFF;
	private static final int[][] LETTER_ROWS = {
		{'Q','W','E','R','T','Y','U','I','O','P'}, {'A','S','D','F','G','H','J','K','L'}, {'Z','X','C','V','B','N','M'}
	};
	private static final List<Tab> TABS = List.of(
		new Tab("Home", null, CategoryIcon.HOME),
		new Tab("Combat", Category.COMBAT, CategoryIcon.COMBAT),
		new Tab("World", Category.WORLD, CategoryIcon.WORLD),
		new Tab("Movement", Category.MOVEMENT, CategoryIcon.MOVEMENT),
		new Tab("Misc", Category.MISC, CategoryIcon.MISC),
		new Tab("HUD", Category.HUD, CategoryIcon.HUD),
		new Tab("Streamer mode", Category.STREAM, CategoryIcon.STREAMER),
		new Tab("Presets", null, CategoryIcon.PRESETS),
		new Tab("Checkpoints", null, CategoryIcon.CHECKPOINTS),
		new Tab("Settings", null, CategoryIcon.SETTINGS));
	private Tab tab = TABS.getFirst();
	private OverlayLayout layout;
	private float viewportScale;
	private Module selected;
	private NumberSetting dragging;
	private boolean listening;
	private int scroll, settingsScroll, collectionFocus = -1;
	private Tab pressedTab;
	private boolean savePressed;
	private int lastMouseX = Integer.MIN_VALUE, lastMouseY = Integer.MIN_VALUE;
	private final Map<Tab, ButtonMotion> tabMotion = new HashMap<>();
	private final Map<Module, TileMotion> tileMotion = new IdentityHashMap<>();
	private final ButtonMotion saveMotion = new ButtonMotion();
	private TextFieldWidget nameField;
	private String status = "";
	private final Map<String, JsonObject> previewCache = new HashMap<>();
	private List<String> profileNames = List.of();

	public OverlayScreen() {
		super(Text.literal("Unique"));
	}

	private int contentX() { return layout.contentX(); }
	private int contentWidth() { return layout.contentW(); }
	private int listWidth() {
		return tab.category == null ? contentWidth() * (layout.compact() ? 42 : 33) / 100
			: contentWidth() * (layout.compact() ? 51 : 63) / 100;
	}
	private int contentY() { return layout.innerTop() + 21; }
	private int footerY() {
		if (collection()) return Math.min(layout.bottom() - ROW,
			contentY() + Math.max(3, collectionSize()) * collectionStep() + 8);
		return layout.bottom() - ROW;
	}
	private int paneX() { return contentX() + listWidth() + layout.inset(); }
	private int paneWidth() { return Math.max(0, contentX() + contentWidth() - paneX()); }
	private boolean profiles() { return tab.icon == CategoryIcon.PRESETS; }
	private boolean checkpoints() { return tab.icon == CategoryIcon.CHECKPOINTS; }
	private boolean misc() { return tab.category == Category.MISC; }
	private boolean collection() { return profiles() || checkpoints(); }
	private int tileHeight() { return Math.clamp(Math.round(layout.w() * (tab.category == Category.HUD ? 88 : 112) / 960f), 38, 112); }
	private int columns() { return layout.compact() ? 2 : 3; }
	private int shownTileRows() { return Math.max(1, (layout.bottom() - contentY() + GAP) / (tileHeight() + GAP)); }
	private int collectionStep() { return Math.clamp(Math.round(layout.w() / 20f), 21, 48); }

	@Override
	protected void init() {
		viewportScale = Math.min(width / 800f, height / 450f);
		layout = OverlayLayout.of(Math.round(width / viewportScale), Math.round(height / viewportScale));
		String draft = nameField == null ? "" : nameField.getText();
		nameField = new RubikTextField(textRenderer, contentX(), footerY(), Math.max(18, listWidth() - saveBox().w() - 3),
			ROW, Text.literal("Name"));
		nameField.setMaxLength(32);
		nameField.setText(draft);
		addDrawableChild(nameField);
		nameField.setVisible(collection());
		refreshProfiles();
		updatePlaceholder();
	}

	private void updatePlaceholder() {
		nameField.setPlaceholder(Text.literal(profiles() ? "Config name" : "Point name"));
	}

	@Override
	public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
		ctx.fill(0, 0, width, height, 0x32060409);
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		mouseX = Math.round(mouseX / viewportScale);
		mouseY = Math.round(mouseY / viewportScale);
		NvgCanvas.begin(ctx);
		NvgCanvas.fill(ctx, 0, 0, width, height, 0x65060409);
		ctx.getMatrices().pushMatrix();
		try {
			ctx.getMatrices().scale(viewportScale);
			Controls.glass(ctx, layout.x(), layout.y(), layout.w(), layout.h(), layout.corner(), 20, 0xC0282132);
			int brandX = layout.x() + layout.inset(), brandY = layout.innerTop();
			int mark = 13;
			Glass.logo(ctx, client, brandX, brandY, mark);
			title(ctx, "unique", brandX + mark + 6, brandY, layout.rail() - mark - layout.inset() - 8);
			for (int i = 0; i < TABS.size(); i++) {
				Tab entry = TABS.get(i);
				Box box = layout.tab(i);
				boolean hover = box.contains(mouseX, mouseY);
				UiState state = new UiState(hover, hover && pressedTab == entry, false, false);
				float scale = tabMotion.computeIfAbsent(entry, unused -> new ButtonMotion())
					.update(state, InterfaceOptions.reducedMotion(), System.nanoTime());
				String count = !layout.compact() && entry.category != null && !List.of(Category.MISC, Category.STREAM).contains(entry.category)
					? Integer.toString(ModuleManager.in(entry.category).size()) : null;
				atScale(ctx, box, scale, () -> Controls.tab(ctx, textRenderer, box.x(), box.y(), box.w(), box.h(), entry.name,
					count, entry.icon, entry == tab, state));
			}
			Box home = layout.tab(0);
			int ruleY = home.bottom() + layout.tabGap();
			NvgCanvas.fill(ctx, brandX, ruleY, layout.x() + layout.rail() - layout.inset(), ruleY + 1, HAIRLINE);
			NvgCanvas.fill(ctx, layout.x() + layout.rail(), layout.y(), layout.x() + layout.rail() + 1, layout.y() + layout.h(), HAIRLINE);

			if (tab == TABS.getFirst()) renderHome(ctx, mouseX, mouseY);
			else {
				title(ctx, tab.name, contentX(), layout.innerTop(), contentWidth());
				if (collection()) renderCollections(ctx, mouseX, mouseY);
				else if (misc()) renderMisc(ctx, mouseX, mouseY);
				else if (tab.category != null) renderModules(ctx, mouseX, mouseY);
				else row(ctx, optionsBox(), "Minecraft options", "", false, optionsBox().contains(mouseX, mouseY), false);
			}
			super.render(ctx, mouseX, mouseY, delta);
		} finally {
			ctx.getMatrices().popMatrix();
			NvgCanvas.end();
		}
	}

	private Box optionsBox() { return new Box(contentX(), contentY(), Math.min(140, contentWidth()), ROW); }
	private Box miscBox() { return new Box(contentX(), contentY(), Math.min(160, contentWidth()), ROW); }

	private void renderMisc(DrawContext ctx, int mx, int my) {
		InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
		if (options == null) return;
		Box box = miscBox();
		label(ctx, "Reduced motion", box.x() + 2, box.y() + 6, DIM, false, box.w() - 30);
		boolean on = options.reduceMotion.on();
		Controls.toggle(ctx, box.right() - 22, box.y() + 5, 20, 11, on, new UiState(box.contains(mx, my), false, false, false));
	}

	private Box homeProfileBox() {
		int w = contentWidth() * 48 / 100;
		return new Box(contentX(), layout.innerTop() + 46, w, ROW);
	}

	private void renderHome(DrawContext ctx, int mx, int my) {
		int x = contentX(), y = layout.innerTop(), cw = contentWidth();
		int size = Math.clamp(layout.w() / 24, 16, 40);
		if (client.player == null) {
			title(ctx, "Home", x, y, cw);
			label(ctx, "Join a world to see your session", x, y + 23, DIM, false, cw);
			return;
		}
		PlayerSkinDrawer.draw(ctx, client.player.getSkin(), x, y, size);
		int identityX = x + size + 8;
		title(ctx, client.player.getName().getString(), identityX, y + 1, cw - (identityX - x));
		var handler = client.getNetworkHandler();
		var playerInfo = handler == null ? null : handler.getPlayerListEntry(client.player.getUuid());
		var serverInfo = client.getCurrentServerEntry();
		String server = serverInfo == null ? client.isInSingleplayer() ? "Singleplayer" : "In world" : serverInfo.address;
		if (serverInfo != null && playerInfo != null && playerInfo.getLatency() >= 0) server += " · " + playerInfo.getLatency() + " ms";
		label(ctx, server, identityX, y + 17, DIM, false, cw - (identityX - x));

		Box preset = homeProfileBox();
		label(ctx, "Profile", x, preset.y() - 12, DIM, false, preset.w());
		row(ctx, preset, ProfileManager.current(), "", true, preset.contains(mx, my), false);
		int pinsY = preset.bottom() + 16;
		label(ctx, "Pinned", x, pinsY - 11, DIM, false, preset.w());
		var pins = ModuleManager.all().stream().filter(m -> m.category() == Category.WORLD || m.category() == Category.HUD)
			.limit(4).toList();
		int pinWidth = (preset.w() - 4) / 2;
		for (int i = 0; i < pins.size(); i++) {
			Module module = pins.get(i);
			Box pin = new Box(x + i % 2 * (pinWidth + 4), pinsY + i / 2 * (ROW + 3), pinWidth, ROW);
			if (pin.bottom() > layout.bottom() - 30) break;
			row(ctx, pin, module.name(), "", module.isEnabled(), false, false);
		}

		var bindings = new LinkedHashMap<Integer, List<String>>();
		for (Module module : ModuleManager.all()) {
			if (!module.bind().isBound()) continue;
			bindings.computeIfAbsent(module.bind().key(), unused -> new ArrayList<>()).add(module.name());
		}
		int keysX = preset.right() + layout.inset(), keysY = preset.y();
		int keysW = x + cw - keysX, keyGap = keysW > 130 ? 3 : 1;
		int keySize = Math.clamp((keysW - keyGap * 9) / 10, 4, 27);
		label(ctx, "Keys", keysX, keysY - 12, DIM, false, keysW);
		String description = bindings.isEmpty() ? "No keys bound" : null;
		for (int line = 0; line < LETTER_ROWS.length; line++) {
			if (keysY + (line + 1) * (keyGap + keySize) > layout.bottom() - 37) break;
			for (int i = 0; i < LETTER_ROWS[line].length; i++) {
				int key = LETTER_ROWS[line][i];
				Box box = new Box(keysX + line * keySize / 3 + i * (keySize + keyGap), keysY + line * (keySize + keyGap), keySize, keySize);
				boolean bound = bindings.containsKey(key);
				Glass.panel(ctx, box.x(), box.y(), box.w(), box.h(), 3, bound ? 0x38FF8F4A : GLASS);
				if (keySize >= 8) {
					String letter = Character.toString((char) key);
					label(ctx, letter, box.x() + Math.max(1, (keySize - NvgCanvas.width(letter)) / 2),
						box.y() + Math.max(0, (keySize - 9) / 2), bound ? Glass.TEXT : DIM, false, keySize);
				}
				if (bound && box.contains(mx, my)) description = keyName(key) + " · " + String.join(", ", bindings.get(key));
			}
		}
		int bindY = keysY + 3 * (keySize + keyGap) + 4;
		if (bindY + 10 < layout.bottom() - 28) {
			if (description == null) {
				description = bindings.entrySet().stream().limit(2)
					.map(entry -> keyName(entry.getKey()) + " · " + String.join("/", entry.getValue()))
					.reduce((a, b) -> a + "   " + b).orElse("");
			}
			label(ctx, description, keysX, bindY, DIM, false, keysW);
		}
		var pos = client.player.getBlockPos();
		String[] values = {String.format(Locale.ROOT, "%.1f", client.player.getHealth()),
			Integer.toString(client.getCurrentFps()), pos.getX() + " " + pos.getY() + " " + pos.getZ()};
		String[] names = {"Health", "FPS", "XYZ"};
		int small = (cw - 8) / 3;
		for (int i = 0; i < values.length; i++) {
			int sx = x + i * (small + 4), sy = layout.bottom() - 26;
			Glass.panel(ctx, sx, sy, small, 26, 6, GLASS);
			label(ctx, values[i], sx + 5, sy + 3, Glass.TEXT, true, small - 10);
			label(ctx, names[i], sx + 5, sy + 15, DIM, false, small - 10);
		}
	}

	private void renderModules(DrawContext ctx, int mx, int my) {
		List<Module> modules = ModuleManager.in(tab.category);
		if (modules.isEmpty()) label(ctx, "No modules", contentX(), contentY() + 4, Glass.DIM, false, contentWidth());
		scroll = Math.clamp(scroll, 0, Math.max(0, tileRows(modules.size()) - shownTileRows()));
		for (int i = scroll * columns(); i < modules.size() && i < (scroll + shownTileRows()) * columns(); i++) {
			Box tile = tileBox(i);
			Module module = modules.get(i);
			UiState state = new UiState(tile.contains(mx, my), false, false, false);
			TileMotion.Frame motion = tileMotion.computeIfAbsent(module, unused -> new TileMotion(module.isEnabled()))
				.update(module.isEnabled(), state, InterfaceOptions.reducedMotion(), System.nanoTime());
			Controls.tile(ctx, textRenderer, tile.x(), tile.y(), tile.w(), tile.h(), module.name(),
				module.bind().isBound() ? keyName(module.bind().key()) : "", tab.icon, module.isEnabled(), module == selected, state, motion);
		}
		if (selected == null) return;
		NvgCanvas.fill(ctx, paneX() - layout.inset() / 2, layout.innerTop(),
			paneX() - layout.inset() / 2 + 1, layout.bottom(), HAIRLINE);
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
				Controls.slider(ctx, paneX() + 6, sy + 15, trackWidth, 3, (float) number.fraction(),
					new UiState(new Box(paneX(), sy, paneWidth(), ROW).contains(mx, my), dragging == number, false, false));
				pair(ctx, sy, setting.name(), String.format(Locale.ROOT, "%.1f", number.get()), false);
			} else if (setting instanceof BoolSetting bool) {
				label(ctx, setting.name(), paneX() + 6, sy + 5, DIM, false, paneWidth() - 34);
				Controls.toggle(ctx, paneX() + paneWidth() - 24, sy + 5, 18, 10, bool.on(),
					new UiState(new Box(paneX(), sy, paneWidth(), ROW).contains(mx, my), false, false, false));
			} else if (setting instanceof ColorSetting color) {
				pair(ctx, sy, setting.name(), "", false);
				NvgCanvas.fill(ctx, paneX() + paneWidth() - 19, sy + 5, paneX() + paneWidth() - 6, sy + 13, color.argb() | 0xFF000000);
			} else pair(ctx, sy, setting.name(), String.valueOf(setting.get()), false);
		}
	}

	private int visibleSettings() { return Math.max(0, (layout.bottom() - contentY() - 18) / ROW - 1); }
	private int tileRows(int count) { return (count + columns() - 1) / columns(); }

	private Box tileBox(int i) {
		int cols = columns(), w = (listWidth() - (cols - 1) * GAP) / cols;
		return new Box(contentX() + i % cols * (w + GAP), contentY() + (i / cols - scroll) * (tileHeight() + GAP), w, tileHeight());
	}

	private int collectionRows() { return Math.max(0, (footerY() - contentY() - 4) / collectionStep()); }

	private Box collectionBox(int i) {
		int step = collectionStep();
		return new Box(contentX(), contentY() + (i - scroll) * step, listWidth(), step - 3);
	}

	private int collectionSize() { return profiles() ? profileNames.size() : Checkpoints.list(client).size(); }

	private void renderCollections(DrawContext ctx, int mx, int my) {
		nameField.setY(footerY());
		List<Checkpoints.Point> points = profiles() ? List.of() : Checkpoints.list(client);
		int size = profiles() ? profileNames.size() : points.size();
		scroll = Math.clamp(scroll, 0, Math.max(0, size - collectionRows()));
		int hovered = -1;
		for (int i = scroll; i < size && i < scroll + collectionRows(); i++) {
			if (collectionBox(i).contains(mx, my)) {
				hovered = i;
				break;
			}
		}
		if (hovered >= 0 && (mx != lastMouseX || my != lastMouseY)) collectionFocus = -1;
		lastMouseX = mx;
		lastMouseY = my;
		int preview = collectionFocus >= 0 && collectionFocus < size ? collectionFocus : hovered;

		String active = ProfileManager.current();
		Checkpoints.Point tracked = profiles() ? null : Checkpoints.tracked(client);
		for (int i = scroll; i < size && i < scroll + collectionRows(); i++) {
			if (profiles()) {
				String name = profileNames.get(i);
				row(ctx, collectionBox(i), name, name.equals(active) ? "Active" : "", name.equals(active), hovered == i, collectionFocus == i);
			} else {
				Checkpoints.Point point = points.get(i);
				row(ctx, collectionBox(i), point.name(), point.distance(client) + " m", point.equals(tracked), hovered == i, collectionFocus == i);
			}
		}
		drawListScroll(ctx, size);
		if (size == 0) label(ctx, profiles() ? "No saved configs" : "No checkpoints in this dimension",
			contentX() + 3, contentY() + 5, DIM, false, listWidth() - 5);
		if (profiles()) {
			String name = preview >= 0 ? profileNames.get(preview) : active;
			drawProfilePreview(ctx, name);
		} else {
			drawCheckpointPreview(ctx, preview >= 0 ? points.get(preview) : tracked, tracked);
		}
		Box save = saveBox();
		boolean hoveredSave = save.contains(mx, my);
		String action = profiles() ? (save.w() >= 53 ? "Save config" : "Save") : "Add here";
		UiState state = new UiState(hoveredSave, hoveredSave && savePressed, false, false);
		atScale(ctx, save, saveMotion.update(state, InterfaceOptions.reducedMotion(), System.nanoTime()),
			() -> row(ctx, save, action, "", true, hoveredSave, false));
		if (!status.isEmpty()) label(ctx, status, paneX(), layout.bottom() - 9, DIM, false, paneWidth());
	}

	private void drawListScroll(DrawContext ctx, int size) {
		int shown = collectionRows();
		if (shown <= 0 || size <= shown) return;
		int track = shown * collectionStep() - 3;
		int length = Math.max(6, track * shown / size), offset = (track - length) * scroll / (size - shown);
		int x = contentX() + listWidth() + 2;
		NvgCanvas.panel(ctx, x, contentY(), 2, track, 1, GLASS);
		NvgCanvas.panel(ctx, x, contentY() + offset, 2, length, 1, GLASS_HI);
	}

	private Box previewPanel() {
		int maxW = paneWidth() - 20;
		int h = Math.max(0, Math.min(maxW * 9 / 16, layout.bottom() - layout.innerTop() - 65));
		return new Box(paneX() + 10, layout.innerTop() + 35, maxW, h);
	}

	private void drawProfilePreview(DrawContext ctx, String name) {
		JsonObject data = previewCache.computeIfAbsent(name, ProfileManager::preview);
		Box panel = previewPanel();
		previewHeader(ctx, panel, name, "HUD preview");
		drawViewfinder(ctx, panel);
		if (panel.h() >= 23) {
			// These are the current HUD renderer's anchors. Use saved visibility, never the active HUD to fake another preset.
			JsonObject widgets = data.get("HUD widgets") instanceof JsonObject o ? o : null;
			JsonObject settings = widgets != null && widgets.get("settings") instanceof JsonObject o ? o : null;
			if (flag(widgets, "enabled", false)) {
				if (flag(settings, "Coordinates", true)) chip(ctx, panel, "XYZ", 10, 12, 0);
				if (flag(settings, "Minimap", true) && panel.h() >= 65) {
					Glass.panel(ctx, panel.x() + 10, panel.y() + 36, 20, 20, 10, GLASS_HI);
					label(ctx, "N", panel.x() + 17, panel.y() + 42, Glass.TEXT, true, 10);
				}
				if (flag(settings, "Effects", true)) chip(ctx, panel, "Effects", 10, 70, 0);
				if (flag(settings, "Compass", true)) chip(ctx, panel, "W · N · E", panel.w() / 2, 12, 1);
				if (flag(settings, "Equipment", true)) {
					if (flag(settings, "Held item", true)) chip(ctx, panel, "Held item", 10, panel.h() - 39, 0);
					if (flag(settings, "Armor", true)) chip(ctx, panel, "Armor", 10, panel.h() - 19, 0);
				}
				if (flag(settings, "Inventory", true)) chip(ctx, panel, "Inventory", panel.w() - 10, panel.h() - 19, 2);
			}
			int rightY = 12;
			if (enabled(data, "Show watermark")) { chip(ctx, panel, "unique", panel.w() - 10, rightY, 2); rightY += 21; }
			if (enabled(data, "List modules")) chip(ctx, panel, "Modules", panel.w() - 10, rightY, 2);
		}
		String enabled = ModuleManager.all().stream().filter(m -> !m.hiddenInList() && enabled(data, m.name()))
			.map(Module::name).reduce((a, b) -> a + " · " + b).orElse(data.size() == 0 ? "Unavailable" : "None");
		label(ctx, "Modules on", panel.x(), panel.bottom() + 9, DIM, false, 50);
		label(ctx, enabled, panel.x() + 52, panel.bottom() + 9, Glass.TEXT, false, panel.w() - 52);
	}

	private static boolean enabled(JsonObject data, String name) {
		return data.get(name) instanceof JsonObject module && flag(module, "enabled", false);
	}

	private static boolean flag(JsonObject data, String key, boolean fallback) {
		return data != null && data.get(key) instanceof com.google.gson.JsonPrimitive value && value.isBoolean()
			? value.getAsBoolean() : fallback;
	}

	private void drawCheckpointPreview(DrawContext ctx, Checkpoints.Point point, Checkpoints.Point tracked) {
		Box panel = previewPanel();
		previewHeader(ctx, panel, point == null ? "Checkpoints" : point.name(), "Compass preview");
		drawViewfinder(ctx, panel);
		if (panel.h() >= 24) {
			int margin = Math.max(3, panel.w() / 12);
			UniqueHud.compassPreview(ctx, client, panel.x() + margin, panel.y() + Math.max(3, panel.h() / 4), panel.w() - margin * 2, point);
		}
		label(ctx, point == null ? "Add a point at your position to start tracking" : point.equals(tracked) ? "Tracking" : "Preview", panel.x(),
			panel.bottom() + 8, DIM, false, panel.w());
		if (point != null) {
			String details = point.distance(client) + " m · " + point.x() + " " + point.y() + " " + point.z();
				label(ctx, details, panel.x(), panel.bottom() + 19, Glass.TEXT, false, panel.w());
		}
	}

	private void previewHeader(DrawContext ctx, Box panel, String name, String caption) {
		Glass.panel(ctx, paneX(), layout.innerTop(), paneWidth(), panel.h() + 65, 13, GLASS);
		int captionWidth = NvgCanvas.width(caption);
		label(ctx, name, panel.x(), layout.innerTop() + 10, Glass.TEXT, true, panel.w() - captionWidth - 10, 1.8f);
		label(ctx, caption, panel.right() - captionWidth, layout.innerTop() + 16, DIM, false, captionWidth);
	}

	private void drawViewfinder(DrawContext ctx, Box panel) {
		if (panel.h() < 1 || panel.w() < 1) return;
		dev.unique.gui.overlay.PreviewScene.render(ctx, panel.x(), panel.y(), panel.w(), panel.h());
		int cx = panel.x() + panel.w() / 2, cy = panel.y() + panel.h() / 2;
		NvgCanvas.fill(ctx, cx - 3, cy, cx + 4, cy + 1, 0x66F4F1F6);
		NvgCanvas.fill(ctx, cx, cy - 3, cx + 1, cy + 4, 0x66F4F1F6);
	}

	private void chip(DrawContext ctx, Box panel, String text, int anchor, int dy, int align) {
		int width = NvgCanvas.width(text) + 4;
		int dx = anchor - (align == 1 ? width / 2 : align == 2 ? width : 0);
		if (dy < 0 || dy + 10 > panel.h() || dx < 0 || dx + width > panel.w()) return;
		Glass.panel(ctx, panel.x() + dx, panel.y() + dy, width, 10, 3, GLASS_HI);
		label(ctx, text, panel.x() + dx + 2, panel.y() + dy + 1, Glass.TEXT, false, width - 3);
	}

	private Box saveBox() {
		int w = Math.min(62, listWidth() * 48 / 100);
		return new Box(contentX() + listWidth() - w, footerY(), w, ROW);
	}

	private void row(DrawContext ctx, Box box, String text, String trailing, boolean selected, boolean hovered, boolean focused) {
		if (focused) Glass.panel(ctx, box.x(), box.y(), box.w(), box.h(), 6, Palette.LAVA);
		Glass.panel(ctx, box.x() + (focused ? 1 : 0), box.y() + (focused ? 1 : 0), box.w() - (focused ? 2 : 0),
			box.h() - (focused ? 2 : 0), 5, focused ? 0xFF271C28 : selected || hovered ? GLASS_HI : GLASS);
		int y = box.y() + (box.h() - 9) / 2;
		int tw = Math.min(box.w() / 2, NvgCanvas.width(trailing));
		if (tw > 0) label(ctx, trailing, box.right() - tw - 4, y, selected ? Palette.LAVA : DIM, false, tw);
		label(ctx, text, box.x() + 4, y, Glass.TEXT, selected, box.w() - tw - (tw == 0 ? 8 : 13));
	}

	private static void atScale(DrawContext ctx, Box box, float scale, Runnable draw) {
		if (scale == 1f) { draw.run(); return; }
		float cx = box.x() + box.w() / 2f, cy = box.y() + box.h() / 2f;
		var matrix = ctx.getMatrices();
		matrix.pushMatrix();
		try {
			matrix.translate(cx, cy).scale(scale).translate(-cx, -cy);
			draw.run();
		} finally {
			matrix.popMatrix();
		}
	}

	private void pair(DrawContext ctx, int y, String name, String value, boolean active) {
		int maxValue = Math.max(18, paneWidth() * 48 / 100);
		String right = NvgCanvas.trim(value, maxValue);
		int x = paneX() + paneWidth() - NvgCanvas.width(right) - 6;
		label(ctx, name, paneX() + 6, y + 3, Glass.TEXT, false, x - paneX() - 17);
		label(ctx, right, x, y + 3, active ? Palette.LAVA : DIM, false, maxValue);
	}

	private void title(DrawContext ctx, String value, int x, int y, int maxWidth) {
		label(ctx, value, x, y, Glass.TEXT, true, maxWidth, layout.compact() ? 1.28f : 1.55f);
	}

	private void label(DrawContext ctx, String value, int x, int y, int color, boolean bold, int maxWidth) {
		label(ctx, value, x, y, color, bold, maxWidth, 1);
	}

	private void label(DrawContext ctx, String value, int x, int y, int color, boolean bold, int maxWidth, float scale) {
		if (maxWidth <= 0 || value.isEmpty()) return;
		Text text = styled(value, bold);
		int max = (int) (maxWidth / scale);
		if (NvgCanvas.width(text) > max) {
			int end = value.length();
			do {
				end = value.offsetByCodePoints(end, -1);
				text = styled(value.substring(0, end) + "…", bold);
			} while (end > 0 && NvgCanvas.width(text) > max);
			if (NvgCanvas.width(text) > max) return;
		}
		if (scale == 1) {
			NvgCanvas.text(ctx, textRenderer, text, x, y, color, false);
			return;
		}
		var matrix = ctx.getMatrices();
		matrix.pushMatrix();
		try {
			matrix.translate(x, y).scale(scale);
			NvgCanvas.text(ctx, textRenderer, text, 0, 0, color, false);
		} finally {
			matrix.popMatrix();
		}
	}

	private static Text styled(String text, boolean bold) {
		var literal = Text.literal(text);
		return bold ? literal.formatted(Formatting.BOLD) : literal;
	}

	private void refreshProfiles() {
		profileNames = ProfileManager.profiles();
		previewCache.clear();
	}

	private void changeTab(Tab next) {
		tab = next;
		selected = tab.category == null || misc() ? null : ModuleManager.in(tab.category).stream().findFirst().orElse(null);
		scroll = settingsScroll = 0;
		collectionFocus = -1;
		listening = false;
		dragging = null;
		status = "";
		nameField.setText("");
		nameField.setVisible(collection());
		updatePlaceholder();
		if (profiles()) refreshProfiles();
		setFocused(null);
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		click = localClick(click);
		double mx = click.x(), my = click.y();
		boolean leftClick = click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT;
		for (int i = 0; leftClick && i < TABS.size(); i++) {
			if (layout.tab(i).contains(mx, my)) {
				pressedTab = TABS.get(i);
				return true;
			}
		}
		if (tab == TABS.getFirst() && leftClick && homeProfileBox().contains(mx, my)) {
			changeTab(TABS.get(7));
			return true;
		}
		if (misc()) {
			if (leftClick && miscBox().contains(mx, my)) {
				InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
				if (options != null) options.reduceMotion.toggle();
				return true;
			}
			return super.mouseClicked(click, doubled);
		}
		if (tab.category != null && !leftClick && click.button() != GLFW.GLFW_MOUSE_BUTTON_RIGHT) return false;
		if (tab.category != null) return clickModules(click, doubled, leftClick);
		if (leftClick && tab.icon == CategoryIcon.SETTINGS && optionsBox().contains(mx, my)) {
			client.setScreen(new OptionsScreen(this, client.options));
			return true;
		}
		if (leftClick && collection()) {
			if (saveBox().contains(mx, my)) {
				savePressed = true;
				return true;
			}
			for (int i = scroll, size = collectionSize(); i < size && i < scroll + collectionRows(); i++) {
				if (!collectionBox(i).contains(mx, my)) continue;
				setFocused(null);
				collectionFocus = -1;
				activateCollection(i);
				return true;
			}
		}
		boolean handled = super.mouseClicked(click, doubled);
		if (nameField.isFocused()) collectionFocus = -1;
		return handled;
	}

	private void activateCollection(int i) {
		if (profiles()) {
			if (i >= profileNames.size()) return;
			String name = profileNames.get(i);
			if (name.equals(ProfileManager.current())) return;
			ProfileManager.Result result = ProfileManager.loadResult(name);
			status = result.ok() ? "Config loaded" : result.message();
			previewCache.clear();
		} else {
			var points = Checkpoints.list(client);
			if (i < points.size()) Checkpoints.toggle(client, points.get(i));
		}
	}

	private boolean clickModules(Click click, boolean doubled, boolean leftClick) {
		List<Module> modules = ModuleManager.in(tab.category);
		for (int i = 0; i < modules.size(); i++) {
			Box tile = tileBox(i);
			if (tile.y() < contentY() || tile.bottom() > layout.bottom() || !tile.contains(click.x(), click.y())) continue;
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
			else if (s instanceof NumberSetting number && leftClick) {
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
			else if (profileNames.stream().anyMatch(existing -> existing.equalsIgnoreCase(name))) status = "Name already in use";
			else {
				ProfileManager.Result result = ProfileManager.saveResult(name);
				status = result.ok() ? "Config saved" : result.message();
				if (result.ok() || result == ProfileManager.Result.SAVED_NOT_SELECTED) {
					nameField.setText("");
					refreshProfiles();
				}
			}
		} else if (Checkpoints.add(client, name)) {
			status = "Checkpoint saved";
			nameField.setText("");
		} else status = "Could not save checkpoint";
	}

	@Override
	public boolean mouseScrolled(double x, double y, double h, double v) {
		x /= viewportScale;
		y /= viewportScale;
		if (v == 0) return false;
		int step = v < 0 ? 1 : -1;
		if (x < contentX() || x >= contentX() + contentWidth() || y < contentY() || y >= layout.bottom()) return false;
		if (tab.category != null && !misc() && x >= paneX() && selected != null) {
			long count = selected.settings().stream().filter(Setting::isVisible).count();
			settingsScroll = Math.clamp(settingsScroll + step, 0, Math.max(0, (int) count - visibleSettings()));
		} else if (tab.category != null && !misc()) {
			int rows = tileRows(ModuleManager.in(tab.category).size());
			scroll = Math.clamp(scroll + step, 0, Math.max(0, rows - shownTileRows()));
		} else if (collection() && x < contentX() + listWidth()) {
			int size = collectionSize();
			scroll = Math.clamp(scroll + step, 0, Math.max(0, size - collectionRows()));
			collectionFocus = -1;
		} else return false;
		return true;
	}

	private void slide(double x) { dragging.setFraction((x - paneX() - 6) / Math.max(1, paneWidth() - 12)); }

	@Override
	public boolean mouseDragged(Click click, double dx, double dy) {
		click = localClick(click);
		if (dragging == null) return super.mouseDragged(click, dx / viewportScale, dy / viewportScale);
		slide(click.x());
		return true;
	}

	@Override
	public boolean mouseReleased(Click click) {
		click = localClick(click);
		if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			if (pressedTab != null) {
				Tab tapped = pressedTab;
				pressedTab = null;
				if (layout.tab(TABS.indexOf(tapped)).contains(click.x(), click.y()) && tab != tapped) changeTab(tapped);
				return true;
			}
			if (savePressed) {
				savePressed = false;
				if (collection() && saveBox().contains(click.x(), click.y())) save();
				return true;
			}
		}
		if (dragging != null) {
			dragging = null;
			return true;
		}
		return super.mouseReleased(click);
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		int key = input.key();
		if (listening && selected != null) {
			if (key != GLFW.GLFW_KEY_ESCAPE) selected.bind().set(key == GLFW.GLFW_KEY_DELETE ? BindSetting.NONE : key);
			listening = false;
			return true;
		}
		boolean activation = key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER;
		if (collection() && nameField.isFocused() && activation) {
			save();
			return true;
		}
		if (!nameField.isFocused()) {
			if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT) {
				changeTab(TABS.get(Math.floorMod(TABS.indexOf(tab) + (key == GLFW.GLFW_KEY_LEFT ? -1 : 1), TABS.size())));
				return true;
			}
			if (collection() && (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN)) {
				int size = collectionSize(), visible = collectionRows();
				if (size == 0 || visible == 0) return true;
				int start = collectionFocus >= 0 ? collectionFocus : (key == GLFW.GLFW_KEY_UP ? scroll + 1 : scroll - 1);
				collectionFocus = Math.clamp(start + (key == GLFW.GLFW_KEY_UP ? -1 : 1), 0, size - 1);
				if (collectionFocus < scroll) scroll = collectionFocus;
				else if (collectionFocus >= scroll + visible) scroll = collectionFocus - visible + 1;
				return true;
			}
			if (collection() && collectionFocus >= 0 && (activation || key == GLFW.GLFW_KEY_SPACE)) {
				activateCollection(collectionFocus);
				return true;
			}
		}
		return super.keyPressed(input);
	}

	@Override
	public boolean shouldPause() { return false; }

	private Click localClick(Click click) {
		return new Click(click.x() / viewportScale, click.y() / viewportScale,
			new net.minecraft.client.input.MouseInput(click.button(), click.modifiers()));
	}

	private static String keyName(int key) {
		return InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText().getString();
	}
}
