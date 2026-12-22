package dev.unique.gui;

import dev.unique.render.NvgCanvas;
import com.google.gson.JsonObject;
import dev.unique.config.Checkpoints;
import dev.unique.config.ProfileManager;
import dev.unique.gui.component.ButtonMotion;
import dev.unique.gui.component.ColorPicker;
import dev.unique.gui.component.KeyboardMap;
import dev.unique.gui.component.PlayerAvatar;
import dev.unique.gui.component.ChoiceList;
import dev.unique.gui.component.MenuOpening;
import dev.unique.gui.component.PointerCapture;
import dev.unique.gui.component.TileMotion;
import dev.unique.gui.component.Transition;
import dev.unique.gui.component.icons.CategoryIcon;
import dev.unique.gui.component.Controls;
import dev.unique.gui.component.RubikTextField;
import dev.unique.gui.component.UiState;
import dev.unique.gui.overlay.OverlayLayout;
import dev.unique.gui.overlay.OverlayLayout.Box;
import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleManager;
import dev.unique.module.impl.hud.HudModule;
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
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.input.MouseInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

public final class OverlayScreen extends Screen {
	private record Tab(String name, Category category, CategoryIcon icon) {}
	private static final int ROW = 25, GAP = 5, GLASS = 0x14FFFFFF, GLASS_HI = 0x24FFFFFF;
	private static final int DIM = 0x9EF4F1F6, HAIRLINE = 0x18FFFFFF;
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
	private static Tab lastTab = TABS.getFirst();
	private static String lastModule;
	private Tab tab = lastTab;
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
	private final ButtonMotion actionMotion = new ButtonMotion();
	private TextFieldWidget nameField;
	private String status = "";
	private final Map<String, JsonObject> previewCache = new HashMap<>();
	private List<String> profileNames = List.of();
	private final ChoiceList choices = new ChoiceList();
	private final ColorPicker colorPicker = new ColorPicker();
	private final ColorSetting checkpointColor = new ColorSetting("Color", Checkpoints.DEFAULT_COLOR);
	private Checkpoints.Point editingCheckpoint;
	private final PointerCapture<Module> modulePress = new PointerCapture<>();
	private final PointerCapture<String> profilePress = new PointerCapture<>();
	private final PointerCapture<String> actionPress = new PointerCapture<>();
	private final Map<Setting<?>, ButtonMotion> settingMotion = new IdentityHashMap<>();
	private final Map<NumberSetting, Transition> sliderMotion = new IdentityHashMap<>();
	private final Map<Integer, ButtonMotion> collectionMotion = new HashMap<>();
	private final Transition scrollAnim = new Transition(120_000_000L, 0f);
	private final Transition settingsScrollAnim = new Transition(120_000_000L, 0f);
	private int draggingScroll; // 0 = none, 1 = list/tiles, 2 = settings
	private Setting<?> pressedSetting;
	private final MenuOpening opening = new MenuOpening();
	private float openingOffset;
	private int settingsFocus=-1;
	private boolean keyboardSettingsFocus;

	public OverlayScreen() {
		super(Text.literal("Unique"));
	}

	private int contentX() { return layout.contentX() - (tab.category != null && !misc() ? 5 : 0); }
	private int contentWidth() { return layout.contentW(); }
	private int listWidth() {
		return tab.category == null ? 162 : 285;
	}
	private int contentY() { return layout.innerTop() + 25; }
	private int footerY() {
		if (collection()) return Math.min(layout.bottom() - ROW,
			contentY() + Math.max(1, collectionSize()) * collectionStep() + 6);
		return layout.bottom() - ROW;
	}
	private int paneX() { return tab.category != null ? layout.x() + layout.w() - 157 : contentX() + listWidth() + layout.inset(); }
	private int paneWidth() { return layout.x() + layout.w() - layout.inset() - paneX(); }
	private boolean profiles() { return tab.icon == CategoryIcon.PRESETS; }
	private boolean checkpoints() { return tab.icon == CategoryIcon.CHECKPOINTS; }
	private boolean misc() { return tab.category == Category.MISC; }
	private boolean collection() { return profiles() || checkpoints(); }
	private int tileHeight() { return Math.clamp(Math.round(layout.w() * (tab.category == Category.HUD ? 88 : 112) / 960f), 38, 112); }
	private int columns() { return tab.category == Category.HUD ? 4 : 3; }
	private int tileListBottom() { return tab.category == Category.HUD ? layout.bottom() - 52 : layout.bottom(); }
	private int shownTileRows() { return Math.max(1, (tileListBottom() - contentY() + GAP) / (tileHeight() + GAP)); }
	private int collectionStep() { return 26; }

	@Override
	protected void init() {
		modulePress.cancel();profilePress.cancel();actionPress.cancel();choices.close();colorPicker.close();pressedSetting=null;draggingScroll=0;
		if (tab.category != null && !misc() && selected == null) {
			var list = ModuleManager.in(tab.category);
			selected = list.stream().filter(m -> m.name().equals(lastModule)).findFirst()
				.orElse(list.stream().findFirst().orElse(null));
		}
		viewportScale = Math.min(width / 800f, height / 450f);
		layout = OverlayLayout.of(Math.round(width / viewportScale), Math.round(height / viewportScale));
		String draft = nameField == null ? "" : nameField.getText();
		nameField = new RubikTextField(textRenderer, contentX(), footerY(), Math.max(18, listWidth() - saveBox().w() - 3),
			21, Text.literal("Name"));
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
		openingOffset=opening.offset(InterfaceOptions.reducedMotion(),System.nanoTime());
		mouseX = Math.round(mouseX / viewportScale);
		mouseY = Math.round(mouseY / viewportScale-openingOffset);
		NvgCanvas.begin(ctx);
		NvgCanvas.glass(ctx, 0, 0, width, height, 0, 3.75f * viewportScale, 0x59060409);
		ctx.getMatrices().pushMatrix();
		try {
			ctx.getMatrices().scale(viewportScale);
			ctx.getMatrices().translate(0,openingOffset);
			NvgCanvas.glass(ctx, layout.x(), layout.y(), layout.w(), layout.h(), layout.corner(), 12.5f, GLASS, .38f);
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
			Box miscTab = layout.tab(4);
			int miscRuleY = miscTab.bottom() + (layout.tab(5).y() - miscTab.bottom()) / 2;
			NvgCanvas.fill(ctx, brandX, miscRuleY, layout.x() + layout.rail() - layout.inset(), miscRuleY + 1, HAIRLINE);
			NvgCanvas.fill(ctx, layout.x() + layout.rail(), layout.y(), layout.x() + layout.rail() + 1, layout.y() + layout.h(), HAIRLINE);

			if (tab == TABS.getFirst()) renderHome(ctx, mouseX, mouseY);
			else {
				title(ctx, tab.name, contentX(), layout.innerTop(), contentWidth());
				if (collection()) renderCollections(ctx, mouseX, mouseY);
				else if (misc()) renderMisc(ctx, mouseX, mouseY);
				else if (tab.category != null) renderModules(ctx, mouseX, mouseY);
				else {
					Box box = optionsBox();
					boolean hot = box.contains(mouseX, mouseY);
					UiState state = new UiState(hot, hot && actionPress.holds("options"), false, false);
					atScale(ctx, box, actionMotion.update(state, InterfaceOptions.reducedMotion(), System.nanoTime()),
						() -> row(ctx, box, "Minecraft options", "", false, hot, false));
				}
			}
			super.render(ctx, mouseX, mouseY, delta);
			choices.draw(ctx,textRenderer,mouseX,mouseY);
			colorPicker.draw(ctx,mouseX,mouseY);
		} finally {
			ctx.getMatrices().popMatrix();
			NvgCanvas.end();
		}
	}

	private Box themeBox() {
		var options = ModuleManager.get(InterfaceOptions.class);
		String val = options == null ? "Original" : options.theme.get();
		int w = Math.clamp(NvgCanvas.width("Theme") + NvgCanvas.width(val) + 42, 90, Math.max(90, paneWidth() - 62));
		return new Box(paneX(), layout.bottom() - 21, w, 21);
	}
	private Box customThemeBox() {
		int w = Math.min(paneWidth(), NvgCanvas.width("Custom") + 24);
		return new Box(themeBox().right() + 6, layout.bottom() - 21, w, 21);
	}
	private Box optionsBox() { return new Box(contentX(), contentY(), Math.min(contentWidth(), NvgCanvas.width("Minecraft options") + 16), 21); }
	private Box choiceArea() {return new Box(layout.x()+layout.rail()+4,layout.innerTop(),layout.w()-layout.rail()-8,layout.y()+layout.h()-6-layout.innerTop());}
	private Box miscBox() { return new Box(contentX(), contentY(), Math.min(contentWidth(), NvgCanvas.width("Reduced motion") + 38), 21); }

	private void renderMisc(DrawContext ctx, int mx, int my) {
		InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
		if (options == null) return;
		List<Setting<?>> settings = List.<Setting<?>>of(options.reduceMotion);
		long now = System.nanoTime();
		boolean reduced = InterfaceOptions.reducedMotion();
		for (int i = 0; i < settings.size(); i++) {
			Setting<?> s = settings.get(i);
			int sy = contentY() + ROW * i;
			int w = Math.min(contentWidth(), 210);
			Box box = new Box(contentX(), sy + 2, w, 21);
			boolean hot = !choices.active() && !colorPicker.active() && box.contains(mx, my);
			UiState state = new UiState(hot, hot && pressedSetting == s, false, false);
			atScale(ctx, box, settingMotion.computeIfAbsent(s, unused -> new ButtonMotion()).update(state, reduced, now), () -> {
				if (s instanceof BoolSetting bool) {
					if (hot) NvgCanvas.glass(ctx, box.x(), box.y(), box.w(), box.h(), 8, 12.5f, 0x681A1622, .45f);
					label(ctx, s.name(), box.x() + 6, box.y() + 6, hot ? Glass.TEXT : DIM, false, box.w() - 36);
					Controls.toggle(ctx, box.right() - 29, box.y() + 4, 23, 13, bool.on(), state);
				} else if (s instanceof NumberSetting number) {
					if (hot || dragging == number) NvgCanvas.glass(ctx, box.x(), box.y(), box.w(), box.h(), 8, 12.5f, 0x681A1622, .45f);
					int trackWidth = 58;
					boolean showVal = hot || dragging == number;
					String val = showVal ? String.format(Locale.ROOT, "%.0f", number.get()) : "";
					int valW = showVal ? Math.round(NvgCanvas.width(val) * .85f) + 6 : 0;
					label(ctx, s.name(), box.x() + 6, box.y() + 6, hot ? Glass.TEXT : DIM, false, box.w() - trackWidth - valW - 18, .9f);
					if (showVal) label(ctx, val, box.right() - trackWidth - valW - 4, box.y() + 7, Glass.TEXT, false, valW, .85f);
					float shownFrac = sliderMotion.computeIfAbsent(number, n -> new Transition(90_000_000L, (float) n.fraction()))
						.update((float) number.fraction(), reduced, now);
					Controls.slider(ctx, box.right() - trackWidth - 6, box.y() + 9, trackWidth, 3, shownFrac, new UiState(hot, dragging == number, false, false));
				} else if (s instanceof ModeSetting mode) {
					ChoiceList.anchor(ctx, textRenderer, box, s.name(), mode.get(), hot, 0, choices.isOpenFor(mode));
				} else if (s instanceof ColorSetting color) {
					if (hot) NvgCanvas.glass(ctx, box.x(), box.y(), box.w(), box.h(), 8, 12.5f, 0x681A1622, .45f);
					label(ctx, s.name(), box.x() + 6, box.y() + 6, hot ? Glass.TEXT : DIM, false, box.w() - 24);
					Controls.colorSwatch(ctx, box.right() - 10, box.y() + 10, 9, color.argb() | 0xFF000000);
				}
			});
		}
	}


    private int homeLeftWidth() { return 207; }
    private List<String> homeProfiles() {
        var names = new ArrayList<String>();
        names.add(ProfileManager.current());
        for (String name : profileNames) if (!names.contains(name) && names.size() < 3) names.add(name);
        return names;
    }
    private Box homeProfileBox() {
        int w = Math.min(homeLeftWidth(), 5 + homeProfiles().stream().mapToInt(name -> Math.clamp(NvgCanvas.width(name) + 20, 40, 70)).sum());
        return new Box(contentX(), layout.innerTop() + 53, w, 25);
    }
    private Box homeProfileChoice(int i) {
        var box=homeProfileBox(); var names=homeProfiles();
        int w=(box.w()-4)/names.size();
        return new Box(box.x()+2+i*w,box.y()+2,w,box.h()-4);
    }
    private List<Module> homePins() {
        List<String> names=List.of("Lock","Zoom","Show watermark","List modules");
        return ModuleManager.all().stream().filter(m->names.contains(m.name()))
            .sorted(java.util.Comparator.comparingInt(m->names.indexOf(m.name()))).toList();
    }
    private Box homePinBox(int i) {
        int w=(homeLeftWidth()-5)/2;
        return new Box(contentX()+i%2*(w+5),layout.innerTop()+104+i/2*45,w,40);
    }
    private static String moduleLabel(Module module) {
        return switch(module.name()) {case "Show watermark"->"Watermark";case "List modules"->"Module list";case "HUD widgets"->"Widgets";default->module.name();};
    }
    private static CategoryIcon moduleIcon(Module module) {
        return switch(module.name()) {
            case "Lock", "Target HUD" -> CategoryIcon.LOCK;
            case "Zoom" -> CategoryIcon.ZOOM;
            case "Show watermark" -> CategoryIcon.MARK;
            case "List modules" -> CategoryIcon.LIST;
            case "Coordinates" -> CategoryIcon.COORDINATES;
            case "Compass" -> CategoryIcon.COMPASS;
            case "Inventory" -> CategoryIcon.INVENTORY;
            case "Equipment" -> CategoryIcon.EQUIPMENT;
            case "Effects" -> CategoryIcon.EFFECTS;
            default -> CategoryIcon.HUD;
        };
    }
    private void renderHome(DrawContext ctx,int mx,int my) {
        int x=contentX(),y=layout.innerTop(),cw=contentWidth();
        if(client.player==null) {
            title(ctx,"Home",x,y,cw);
            label(ctx,"Join a world to see your session",x,y+23,DIM,false,cw);return;
        }
        PlayerAvatar.draw(ctx,client.player.getSkin(),x,y,25,4);
        title(ctx,client.player.getName().getString(),x+33,y,cw-33);
        var handler=client.getNetworkHandler();
        var info=handler==null?null:handler.getPlayerListEntry(client.player.getUuid());
        var serverInfo=client.getCurrentServerEntry();
        String server=serverInfo==null?"Singleplayer":serverInfo.address;
        if(serverInfo!=null&&info!=null)server+=" · "+info.getLatency()+" ms";
        label(ctx,server,x+33,y+17,DIM,false,cw-33);
        var preset=homeProfileBox();
        label(ctx,"Profile",x,preset.y()-15,DIM,false,homeLeftWidth());
        Glass.panel(ctx,preset.x(),preset.y(),preset.w(),preset.h(),13,GLASS);
        var names=homeProfiles();
        for(int i=0;i<names.size();i++) {
            var box=homeProfileChoice(i);boolean active=names.get(i).equals(ProfileManager.current());
            if(active||box.contains(mx,my))Glass.panel(ctx,box.x(),box.y(),box.w(),box.h(),11,GLASS_HI);
            String fitted=fitText(names.get(i),active,box.w()-10);
            int tw=NvgCanvas.width(styled(fitted,active));
            NvgCanvas.text(ctx,textRenderer,styled(fitted,active),box.x()+(box.w()-tw)/2,box.y()+6,active?Glass.TEXT:DIM,false);
        }
        label(ctx,"Pinned",x,y+89,DIM,false,homeLeftWidth());
        var pins=homePins();
        for(int i=0;i<pins.size();i++) {
            var module=pins.get(i);var box=homePinBox(i);
            boolean hot=box.contains(mx,my);
            var state=new UiState(hot,modulePress.holds(module),false,false);
            var motion=tileMotion.computeIfAbsent(module,m->new TileMotion(m.isEnabled()))
                .update(module.isEnabled(),state,InterfaceOptions.reducedMotion(),System.nanoTime());
            Controls.pinTile(ctx,textRenderer,box.x(),box.y(),box.w(),box.h(),moduleLabel(module),moduleIcon(module),module.isEnabled(),state,motion);
        }
        var bindings=new LinkedHashMap<Integer,List<String>>();
        for(var module:ModuleManager.all())if(module.bind().isBound())
            bindings.computeIfAbsent(module.bind().key(),unused->new ArrayList<>()).add(module.name());
        int keysX=x+homeLeftWidth()+15,keysY=preset.y()+2,keysW=cw-homeLeftWidth()-15;
        label(ctx,"Keys",keysX,preset.y()-15,DIM,false,keysW);
        KeyboardMap.draw(ctx,textRenderer,new Box(keysX,keysY,keysW,66),bindings);
        int by=keysY+78;
        if(bindings.isEmpty())label(ctx,"No keys bound",keysX,by,DIM,false,keysW);
        int i=0;
        for(var entry:bindings.entrySet()) {
            if(i>=3)break;
            String key=entry.getKey()>=32&&entry.getKey()<127?Character.toString((char)(int)entry.getKey()):keyName(entry.getKey());
            int keyW=Math.max(16,NvgCanvas.width(styled(key,true))+6);
            label(ctx,key,keysX,by+i*14,Palette.LAVA,true,keyW);
            label(ctx,String.join(", ",entry.getValue()),keysX+keyW,by+i*14,Glass.TEXT,false,keysW-keyW);i++;
        }
        long seconds=UniqueHud.sessionSeconds();
        var pos=client.player.getBlockPos();
        String[] values={seconds/60+":"+String.format(Locale.ROOT,"%02d",seconds%60),
            String.format(Locale.ROOT,"%.0f",client.player.getHealth()),Integer.toString(client.getCurrentFps()),pos.getX()+" "+pos.getY()+" "+pos.getZ()};
        String[] captions={"Played","Health","FPS","XYZ"};
        int sw=(cw-15)/4;
        for(i=0;i<4;i++) {
            int sx=x+i*(sw+5),sy=layout.bottom()-41;
            Glass.panel(ctx,sx,sy,sw,41,8,GLASS);
            label(ctx,values[i],sx+10,sy+8,Glass.TEXT,true,sw-20,1.47f);
            label(ctx,captions[i],sx+10,sy+25,DIM,false,sw-20,.9f);
        }
    }

	private void renderModules(DrawContext ctx, int mx, int my) {
		List<Module> modules = ModuleManager.in(tab.category);
		if (modules.isEmpty()) label(ctx, "No modules", contentX(), contentY() + 4, Glass.DIM, false, contentWidth());
		float sScroll = scrollAnim.update(scroll, InterfaceOptions.reducedMotion(), System.nanoTime());
		scroll = Math.clamp(scroll, 0, Math.max(0, tileRows(modules.size()) - shownTileRows()));
		ctx.enableScissor(contentX() - 4, contentY() - 4, contentX() + listWidth() + 4, tileListBottom() + 4);
		try {
			for (int i = 0; i < modules.size(); i++) {
				Box tile = tileBox(i, sScroll);
				if (tile.bottom() < contentY() || tile.y() > tileListBottom()) continue;
				Module module = modules.get(i);
				UiState state = new UiState(tile.contains(mx, my), modulePress.holds(module), false, false);
				TileMotion.Frame motion = tileMotion.computeIfAbsent(module, unused -> new TileMotion(module.isEnabled()))
					.update(module.isEnabled(), state, InterfaceOptions.reducedMotion(), System.nanoTime());
				Controls.tile(ctx, textRenderer, tile.x(), tile.y(), tile.w(), tile.h(), moduleLabel(module),
					module.bind().isBound() ? keyName(module.bind().key()) : "", moduleIcon(module), module.isEnabled(), module == selected, state, motion);
			}
		} finally {
			ctx.disableScissor();
		}
		drawScrollbar(ctx, contentX() + listWidth() + 3, contentY(), tileListBottom() - contentY(), tileRows(modules.size()), shownTileRows(), sScroll, mx, my, draggingScroll == 1);
		if (tab.category == Category.HUD) renderHudFooter(ctx, mx, my);
		if (selected == null) return;
		NvgCanvas.fill(ctx, paneX() - 13, layout.innerTop(),
			paneX() - 13 + 1, layout.bottom(), HAIRLINE);
		moduleIcon(selected).draw(ctx,paneX(),layout.innerTop()+2,13,Glass.TEXT);
        label(ctx,moduleLabel(selected),paneX()+18,layout.innerTop()+1,Glass.TEXT,true,paneWidth()-18,1.18f);
		int y = contentY();
		var bind = selected.bind();
		String key = listening ? "Press a key" : (bind.isBound() ? keyName(bind.key()) : "None") + " / " + bind.mode().name().toLowerCase(Locale.ROOT);
		int bindW = Math.min(paneWidth(), NvgCanvas.width("Bind") + NvgCanvas.width(key) + 22);
		Box bindBox = new Box(paneX(), y + 2, bindW, 21);
		boolean bindHot = !choices.active() && !colorPicker.active() && bindBox.contains(mx, my);
		if (bindHot) NvgCanvas.glass(ctx, bindBox.x(), bindBox.y(), bindBox.w(), bindBox.h(), 8, 12.5f, 0x681A1622, .45f);
		pair(ctx, bindBox, "Bind", key, listening);
		List<Setting<?>> visible = selected.settings().stream().filter(Setting::isVisible).toList();
		settingsScroll = Math.min(settingsScroll, Math.max(0, visible.size() - visibleSettings()));
		long now = System.nanoTime();
		boolean reduced = InterfaceOptions.reducedMotion();
		float sSetScroll = settingsScrollAnim.update(settingsScroll, reduced, now);
		ctx.enableScissor(paneX() - 2, y + ROW, paneX() + paneWidth() + 2, y + ROW + visibleSettings() * ROW);
		try {
			for (int i = 0; i < visible.size(); i++) {
				Setting<?> setting = visible.get(i);
				int sy = Math.round(y + ROW * (i - sSetScroll + 1));
				if (sy + ROW < y + ROW || sy > y + ROW * (visibleSettings() + 1)) continue;
			Box box = settingBox(setting, sy + 2);
			boolean hot = !choices.active() && !colorPicker.active() && box.contains(mx, my);
			boolean focused = keyboardSettingsFocus && settingsFocus == i;
			UiState rowState = new UiState(hot, hot && pressedSetting == setting, focused, false);
			float scale = settingMotion.computeIfAbsent(setting, unused -> new ButtonMotion()).update(rowState, reduced, now);
			atScale(ctx, box, scale, () -> {
				if (setting instanceof NumberSetting number) {
					if (hot || focused) NvgCanvas.glass(ctx, box.x(), box.y(), box.w(), box.h(), 8, 12.5f, 0x681A1622, .45f);
					int trackWidth = 54;
					boolean showVal = hot || dragging == number || focused;
					String val = showVal ? String.format(Locale.ROOT, "%.1f", number.get()) : "";
					int valW = showVal ? Math.round(NvgCanvas.width(val) * .85f) + 6 : 0;
					label(ctx, setting.name(), box.x() + 6, box.y() + 6, hot || focused ? Glass.TEXT : DIM, false, box.w() - trackWidth - valW - 18, .9f);
					if (showVal) {
						label(ctx, val, box.right() - trackWidth - valW - 4, box.y() + 7, Glass.TEXT, false, valW, .85f);
					}
					float shownFrac = sliderMotion.computeIfAbsent(number, n -> new Transition(90_000_000L, (float) n.fraction()))
						.update((float) number.fraction(), reduced, now);
					Controls.slider(ctx, box.right() - trackWidth - 6, box.y() + 9, trackWidth, 3, shownFrac,
						new UiState(hot, dragging == number, false, false));
				} else if (setting instanceof BoolSetting bool) {
					if (hot || focused) NvgCanvas.glass(ctx, box.x(), box.y(), box.w(), box.h(), 8, 12.5f, 0x681A1622, .45f);
					label(ctx, setting.name(), box.x() + 6, box.y() + 6, hot || focused ? Glass.TEXT : DIM, false, box.w() - 36);
					Controls.toggle(ctx, box.right() - 29, box.y() + 4, 23, 13, bool.on(),
						new UiState(hot, false, false, false));
				} else if (setting instanceof ColorSetting color) {
					if (hot || focused) NvgCanvas.glass(ctx, box.x(), box.y(), box.w(), box.h(), 8, 12.5f, 0x681A1622, .45f);
					label(ctx, setting.name(), box.x() + 6, box.y() + 6, hot || focused ? Glass.TEXT : DIM, false, box.w() - 24);
					Controls.colorSwatch(ctx, box.right() - 10, box.y() + 10, 9, color.argb() | 0xFF000000);
				} else if (setting instanceof ModeSetting mode) {
					ChoiceList.anchor(ctx, textRenderer, box, setting.name(), mode.get(), hot || focused, 0, choices.isOpenFor(mode));
				} else {
					if (hot || focused) NvgCanvas.glass(ctx, box.x(), box.y(), box.w(), box.h(), 8, 12.5f, 0x681A1622, .45f);
					pair(ctx, box, setting.name(), String.valueOf(setting.get()), false);
				}
				if (focused) NvgCanvas.roundedOutline(ctx, box.x(), box.y(), box.w(), box.h(), 8, 1, Palette.FOCUS);
			});
		}
		} finally {
			ctx.disableScissor();
		}
		drawScrollbar(ctx, paneX() + paneWidth() + 3, y + ROW, visibleSettings() * ROW, visible.size(), visibleSettings(), sSetScroll, mx, my, draggingScroll == 2);
	}

	private Box settingBox(Setting<?> setting, int sy) {
		int w;
		if (setting instanceof BoolSetting) w = NvgCanvas.width(setting.name()) + 40;
		else if (setting instanceof ColorSetting) w = NvgCanvas.width(setting.name()) + 28;
		else if (setting instanceof ModeSetting mode) w = NvgCanvas.width(setting.name()) + NvgCanvas.width(mode.get()) + 40;
		else if (setting instanceof NumberSetting) return new Box(paneX(), sy, paneWidth(), 21);
		else w = NvgCanvas.width(setting.name()) + NvgCanvas.width(String.valueOf(setting.get())) + 24;
		return new Box(paneX(), sy, Math.clamp(w, 48, paneWidth()), 21);
	}

	private int visibleSettings() { return Math.max(0, (layout.bottom() - contentY()) / ROW - 1); }
	private int tileRows(int count) { return (count + columns() - 1) / columns(); }

	private Box tileBox(int i) {
		return tileBox(i, scroll);
	}

	private Box tileBox(int i, float scrollOffset) {
		int cols = columns(), w = (listWidth() - (cols - 1) * GAP) / cols;
		return new Box(contentX() + i % cols * (w + GAP), Math.round(contentY() + (i / cols - scrollOffset) * (tileHeight() + GAP)), w, tileHeight());
	}

	private int collectionRows() { return Math.max(0, (footerY() - contentY() - 4) / collectionStep()); }

	private Box collectionBox(int i) {
		int step = collectionStep();
		String left = profiles() ? profileNames.get(i) : Checkpoints.list(client).get(i).name();
		String right = profiles() ? (profileNames.get(i).equals(ProfileManager.current()) ? "Active" : "")
			: Checkpoints.list(client).get(i).distance(client) + " m";
		int w = NvgCanvas.width(left) + (right.isEmpty() ? 20 : NvgCanvas.width(right) + 32);
		return new Box(contentX(), contentY() + (i - scroll) * step, Math.clamp(w, 56, listWidth()), step - 3);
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
			Box box = collectionBox(i);
			boolean hot = hovered == i;
			float scale = collectionMotion.computeIfAbsent(i, unused -> new ButtonMotion())
				.update(new UiState(hot, false, collectionFocus == i, false), InterfaceOptions.reducedMotion(), System.nanoTime());
			int idx = i;
			atScale(ctx, box, scale, () -> {
				if (profiles()) {
					String name = profileNames.get(idx);
					row(ctx, box, name, name.equals(active) ? "Active" : "", name.equals(active), hot, collectionFocus == idx);
				} else {
					Checkpoints.Point point = points.get(idx);
					row(ctx, box, point.name(), point.distance(client) + " m", point.equals(tracked), hot, collectionFocus == idx);
				}
			});
		}
		drawListScroll(ctx, size);
		if (size == 0) label(ctx, profiles() ? "No saved configs" : "No checkpoints in this dimension",
			contentX() + 3, contentY() + 5, DIM, false, listWidth() - 5);
		if (profiles()) {
			String name = preview >= 0 ? profileNames.get(preview) : active;
			drawProfilePreview(ctx, name);
			var options=ModuleManager.get(InterfaceOptions.class);
			if(options!=null) {
				ChoiceList.anchor(ctx,textRenderer,themeBox(),"Theme",options.theme.get(),!colorPicker.active()&&themeBox().contains(mx,my),Palette.LAVA,choices.isOpenFor(options.theme));
				Box custom = customThemeBox();
				boolean hotCustom = !choices.active() && custom.contains(mx, my);
				float customScale = actionMotion.update(new UiState(hotCustom, false, options.theme.is("Custom"), false), InterfaceOptions.reducedMotion(), System.nanoTime());
				atScale(ctx, custom, customScale, () -> {
					if (hotCustom || options.theme.is("Custom")) {
						NvgCanvas.glass(ctx, custom.x(), custom.y(), custom.w(), custom.h(), 8, 12.5f, 0x681A1622, .45f);
					}
					Controls.colorSwatch(ctx, custom.x() + 10, custom.y() + custom.h() / 2, 7, options.customAccent.argb() | 0xFF000000);
					label(ctx, "Custom", custom.x() + 18, custom.y() + 6, hotCustom || options.theme.is("Custom") ? Glass.TEXT : DIM, options.theme.is("Custom"), custom.w() - 22);
				});
			}
		} else {
			drawCheckpointPreview(ctx, preview >= 0 ? points.get(preview) : tracked, tracked);
		}
		Box save = saveBox();
		boolean hoveredSave = save.contains(mx, my);
		String action = saveLabel();
		UiState state = new UiState(hoveredSave, hoveredSave && savePressed, false, false);
		atScale(ctx, save, saveMotion.update(state, InterfaceOptions.reducedMotion(), System.nanoTime()),
			() -> row(ctx, save, action, "", true, hoveredSave, false));
		if (!status.isEmpty()) label(ctx, status, paneX(), layout.bottom() - 9, DIM, false, paneWidth());
	}

	private void drawListScroll(DrawContext ctx, int size) {
		int shown = collectionRows();
		float sScroll = scrollAnim.update(scroll, InterfaceOptions.reducedMotion(), System.nanoTime());
		drawScrollbar(ctx, contentX() + listWidth() + 2, contentY(), shown * collectionStep() - 3, size, shown, sScroll, lastMouseX, lastMouseY, draggingScroll == 1);
	}

	private static void drawScrollbar(DrawContext ctx, int x, int y, int track, int total, int shown, float offset, int mx, int my, boolean dragging) {
		if (shown <= 0 || total <= shown || track <= 0) return;
		int length = Math.max(10, track * shown / total);
		float ratio = Math.clamp(offset, 0, total - shown) / (float) (total - shown);
		int thumb = Math.round((track - length) * ratio);
		boolean hot = dragging || (mx >= x - 3 && mx <= x + 7 && my >= y && my <= y + track);
		int w = hot ? 5 : 4;
		int rx = hot ? x - 1 : x;
		NvgCanvas.panel(ctx, rx, y, w, track, w / 2, GLASS);
		NvgCanvas.panel(ctx, rx, y + thumb, w, length, w / 2, hot ? Palette.LAVA : GLASS_HI);
	}

	private Box previewPanel() {
		int maxW = paneWidth() - 20;
		int h = Math.max(0, Math.min(maxW * 9 / 16, layout.bottom() - layout.innerTop() - 105));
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
				if (flag(settings, "Effects", true)) chip(ctx, panel, "Effects", 10, 70, 0);
				if (flag(settings, "Compass", true)) chip(ctx, panel, "W · N · E", panel.w() / 2, 12, 1);
				if (flag(settings, "Equipment", true)) {
					if (flag(settings, "Held item", true)) chip(ctx, panel, "Held item", 10, panel.h() - 39, 0);
					if (flag(settings, "Armor", true)) chip(ctx, panel, "Armor", 10, panel.h() - 19, 0);
				}
				if (flag(settings, "Inventory", true)) chip(ctx, panel, "Inventory", panel.w() - 10, panel.h() - 19, 2);
			}
			if (enabled(data, "Target HUD")) chip(ctx, panel, "Target HP", panel.w() * 3 / 5, panel.h() / 2, 0);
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

    private void drawCheckpointPreview(DrawContext ctx,Checkpoints.Point point,Checkpoints.Point tracked) {
        Box panel=previewPanel();
        previewHeader(ctx,panel,point==null?"Checkpoints":point.name(),"Compass preview");
        dev.unique.gui.overlay.PreviewScene.moonlit(ctx,panel.x(),panel.y(),panel.w(),panel.h());
        int compassX=panel.x()+27,compassY=panel.y()+35,compassW=panel.w()-54;
        Glass.panel(ctx,compassX,compassY,compassW,23,12,0xB0080C14);
        String[] allHeadings={"S","SW","W","NW","N","NE","E","SE"};
        int center=client.player==null?4:Math.floorMod(Math.round(client.player.getYaw()/45f),8);
        String[] headings=new String[5];
        for(int i=0;i<5;i++)headings[i]=allHeadings[Math.floorMod(center+i-2,8)];
        for(int i=0;i<5;i++) {
            int hx=compassX+22+i*(compassW-44)/4;
            String heading=headings[i];
            label(ctx,heading,hx-NvgCanvas.width(heading)/2,compassY+8,i==2?Glass.TEXT:DIM,i==2,20,.9f);
        }
        NvgCanvas.fill(ctx,compassX+compassW/2,compassY+3,compassX+compassW/2+1,compassY+6,Glass.TEXT);
        if(point!=null) {
            double bearing=client.player==null?0:dev.unique.gui.hud.HudGeometry.bearing(point.x()+.5-client.player.getX(),point.z()+.5-client.player.getZ());
            double relative=client.player==null?0:dev.unique.gui.hud.HudGeometry.relative(bearing,client.player.getYaw());
            int markerX=panel.x()+panel.w()/2+(int)Math.round(Math.clamp(relative/90,-1,1)*panel.w()*.28),markerY=panel.y()+panel.h()*44/100;
            CategoryIcon.CHECKPOINTS.draw(ctx,markerX-6,markerY,13,point.color());
            label(ctx,point.name(),markerX-NvgCanvas.width(point.name())/2,markerY+19,point.color(),true,Math.max(20,panel.right()-markerX));
        }
        label(ctx,point==null?"Add a point at your position":point.equals(tracked)?"Tracking":"Preview",panel.x(),panel.bottom()+10,DIM,false,panel.w()-50);
        if(point!=null) {
            String distance=point.distance(client)+" m";
            label(ctx,distance,panel.right()-NvgCanvas.width(distance),panel.bottom()+10,Glass.TEXT,true,50);
            Box colorBox = checkpointColorBox(panel);
            boolean hotColor = !colorPicker.active() && colorBox.contains(lastMouseX, lastMouseY);
            if (hotColor) NvgCanvas.glass(ctx, colorBox.x(), colorBox.y(), colorBox.w(), colorBox.h(), 8, 12.5f, 0x681A1622, .45f);
            Controls.colorSwatch(ctx, colorBox.x() + 10, colorBox.y() + colorBox.h() / 2, 7, point.color());
            label(ctx, "Color", colorBox.x() + 18, colorBox.y() + 6, hotColor ? Glass.TEXT : DIM, false, colorBox.w() - 22);
        }
    }

    private Box checkpointColorBox(Box panel) {
        int w = Math.min(panel.w(), NvgCanvas.width("Color") + 28);
        return new Box(panel.x(), layout.bottom() - 21, w, 21);
    }

    private Checkpoints.Point previewCheckpoint() {
        if (!checkpoints()) return null;
        var points = Checkpoints.list(client);
        int preview = collectionFocus >= 0 && collectionFocus < points.size() ? collectionFocus : -1;
        if (preview < 0) {
            for (int i = scroll; i < points.size() && i < scroll + collectionRows(); i++) {
                if (collectionBox(i).contains(lastMouseX, lastMouseY)) { preview = i; break; }
            }
        }
        return preview >= 0 ? points.get(preview) : Checkpoints.tracked(client);
    }

    private void syncPickerUpdates() {
        InterfaceOptions.syncTheme();
        if (editingCheckpoint != null) {
            editingCheckpoint = Checkpoints.setColor(client, editingCheckpoint, checkpointColor.argb());
        }
    }

	private void previewHeader(DrawContext ctx, Box panel, String name, String caption) {
		NvgCanvas.glass(ctx, paneX(), layout.innerTop(), paneWidth(), panel.h() + 65, 13, 12.5f, 0x50211C2C, .5f);
		int captionWidth = NvgCanvas.width(caption);
		label(ctx, name, panel.x(), layout.innerTop() + 10, Glass.TEXT, true, panel.w() - captionWidth - 10, 1.35f);
		label(ctx, caption, panel.right() - captionWidth, layout.innerTop() + 12, DIM, false, captionWidth);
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

	private String saveLabel() { return profiles() ? "Save config" : "Add here"; }

	private Box saveBox() {
		int w = Math.min(listWidth() - 40, Math.max(58, NvgCanvas.width(saveLabel()) + 22));
		return new Box(contentX() + listWidth() - w, footerY(), w, 21);
	}

	private void row(DrawContext ctx, Box box, String text, String trailing, boolean selected, boolean hovered, boolean focused) {
		if (focused) {
			Glass.panel(ctx, box.x(), box.y(), box.w(), box.h(), 10, Palette.LAVA);
			Glass.panel(ctx, box.x() + 1, box.y() + 1, box.w() - 2, box.h() - 2, 9, 0xFF271C28);
		} else if (selected || hovered) {
			NvgCanvas.glass(ctx, box.x(), box.y(), box.w(), box.h(), 8, 12.5f, 0x681A1622, .45f);
		} else {
			NvgCanvas.glass(ctx, box.x(), box.y(), box.w(), box.h(), 8, 12.5f, collection() ? 0x361A1622 : 0x4A1A1622, .45f);
		}
		int y = box.y() + (box.h() - 9) / 2;
		int tw = Math.min(box.w() / 2, NvgCanvas.width(trailing));
		if (tw > 0) label(ctx, trailing, box.right() - tw - 10, y, selected ? Palette.LAVA : DIM, false, tw);
		label(ctx, text, box.x() + 10, y, Glass.TEXT, selected, box.w() - tw - (tw == 0 ? 20 : 25));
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

	private void pair(DrawContext ctx, Box box, String name, String value, boolean active) {
		int maxValue = Math.max(18, box.w() * 48 / 100);
		String right = NvgCanvas.trim(value, maxValue);
		int x = box.right() - NvgCanvas.width(right) - 6;
		label(ctx, name, box.x() + 6, box.y() + (box.h() - 9) / 2, DIM, false, x - box.x() - 12);
		label(ctx, right, x, box.y() + (box.h() - 9) / 2, active ? Palette.LAVA : DIM, false, maxValue);
	}

	private void title(DrawContext ctx, String value, int x, int y, int maxWidth) {
		label(ctx, value, x, y, Glass.TEXT, true, maxWidth, layout.compact() ? 1.28f : 1.47f);
	}

	private void label(DrawContext ctx, String value, int x, int y, int color, boolean bold, int maxWidth) {
		label(ctx, value, x, y, color, bold, maxWidth, 1);
	}

	private void label(DrawContext ctx, String value, int x, int y, int color, boolean bold, int maxWidth, float scale) {
		if (maxWidth <= 0 || value.isEmpty()) return;
		Text text = styled(fitText(value, bold, (int) (maxWidth / scale)), bold);
		if (text.getString().isEmpty()) return;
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

	private static String fitText(String value, boolean bold, int maxWidth) {
		if (maxWidth <= 0 || value.isEmpty()) return "";
		if (NvgCanvas.width(styled(value, bold)) <= maxWidth) return value;
		int end = value.length();
		String candidate;
		do {
			end = value.offsetByCodePoints(end, -1);
			candidate = value.substring(0, end) + "…";
		} while (end > 0 && NvgCanvas.width(styled(candidate, bold)) > maxWidth);
		return NvgCanvas.width(styled(candidate, bold)) <= maxWidth ? candidate : "";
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
		choices.close();colorPicker.close();modulePress.cancel();profilePress.cancel();actionPress.cancel();pressedSetting=null;
		settingsFocus=-1;
		tab = next;
		lastTab = next;
		selected = tab.category == null || misc() ? null : ModuleManager.in(tab.category).stream().findFirst().orElse(null);
		lastModule = selected == null ? null : selected.name();
		scroll = settingsScroll = 0;
		collectionFocus = -1;
		listening = false;
		dragging = null;
		status = "";
		nameField.setText("");
		nameField.setWidth(Math.max(18, listWidth() - saveBox().w() - 3));
		nameField.setVisible(collection());
		updatePlaceholder();
		if (profiles()) refreshProfiles();
		setFocused(null);
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		keyboardSettingsFocus=false;
		click = localClick(click);
		double mx = click.x(), my = click.y();
		boolean leftClick = click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT;
		if(choices.press(mx,my,click.button())){InterfaceOptions.syncTheme();return true;}
		if(colorPicker.press(mx,my,click.button())){syncPickerUpdates();return true;}
		if (!colorPicker.active()) editingCheckpoint = null;
		for (int i = 0; leftClick && i < TABS.size(); i++) {
			if (layout.tab(i).contains(mx, my)) {
				pressedTab = TABS.get(i);
				return true;
			}
		}
        if (tab == TABS.getFirst()) {
            if (leftClick) {
                var names = homeProfiles();
                for (int i = 0; i < names.size(); i++) if (homeProfileChoice(i).contains(mx, my)) {
                    profilePress.press(names.get(i), homeProfileChoice(i), click.button());
                    return true;
                }
            }
            var pins = homePins();
            for (int i = 0; i < pins.size(); i++) if (homePinBox(i).contains(mx, my)) {
                if (leftClick) modulePress.press(pins.get(i), homePinBox(i), click.button());
                else if (click.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                    Module target = pins.get(i);
                    TABS.stream().filter(t -> t.category == target.category()).findFirst().ifPresent(t -> {
                        changeTab(t);
                        selected = target;
                    });
                }
                return true;
            }
        }
		if (misc()) {
			InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
			if (options != null) {
				List<Setting<?>> settings = List.<Setting<?>>of(options.reduceMotion);
				int w = Math.min(contentWidth(), 210);
				for (int i = 0; i < settings.size(); i++) {
					Box rowBox = new Box(contentX(), contentY() + ROW * i + 2, w, 21);
					if (!rowBox.contains(mx, my)) continue;
					Setting<?> s = settings.get(i);
					pressedSetting = s;
					if (s instanceof BoolSetting bool && leftClick) bool.toggle();
					else if (s instanceof ModeSetting mode) choices.open(mode, rowBox, choiceArea());
					else if (s instanceof ColorSetting color) colorPicker.open(color, rowBox, choiceArea());
					else if (s instanceof NumberSetting number && leftClick) {
						dragging = number;
						slide(mx);
					}
					return true;
				}
			}
			return super.mouseClicked(click, doubled);
		}
		if (leftClick && tab.category != null && !misc()) {
			int sbX = contentX() + listWidth() + 3;
			if (mx >= sbX - 3 && mx <= sbX + 7 && my >= contentY() && my <= layout.bottom() && tileRows(ModuleManager.in(tab.category).size()) > shownTileRows()) {
				draggingScroll = 1;
				dragScrollbar(my);
				return true;
			}
			int setX = paneX() + paneWidth() + 3;
			if (selected != null && mx >= setX - 3 && mx <= setX + 7 && my >= contentY() + ROW && my <= contentY() + ROW + visibleSettings() * ROW
				&& selected.settings().stream().filter(Setting::isVisible).count() > visibleSettings()) {
				draggingScroll = 2;
				dragScrollbar(my);
				return true;
			}
		}
		if (checkpoints() && leftClick) {
			Checkpoints.Point preview = previewCheckpoint();
			if (preview != null && checkpointColorBox(previewPanel()).contains(mx, my)) {
				editingCheckpoint = preview;
				checkpointColor.set(preview.color());
				colorPicker.open(checkpointColor, checkpointColorBox(previewPanel()), choiceArea());
				return true;
			}
		}
		if (leftClick && collection()) {
			int sbX = contentX() + listWidth() + 2;
			if (mx >= sbX - 3 && mx <= sbX + 7 && my >= contentY() && my <= contentY() + collectionRows() * collectionStep() && collectionSize() > collectionRows()) {
				draggingScroll = 1;
				dragScrollbar(my);
				return true;
			}
		}
		if (tab.category != null && !leftClick && click.button() != GLFW.GLFW_MOUSE_BUTTON_RIGHT) return false;
		if (tab.category != null) return clickModules(click, doubled, leftClick);
		if(profiles()&&themeBox().contains(mx,my)) {
			var options=ModuleManager.get(InterfaceOptions.class);
			if(options!=null)choices.open(options.theme,themeBox(),choiceArea());
			return true;
		}
		if (profiles() && customThemeBox().contains(mx, my)) {
			var options = ModuleManager.get(InterfaceOptions.class);
			if (options != null) {
				options.theme.set("Custom");
				InterfaceOptions.syncTheme();
				colorPicker.open(options.customAccent, customThemeBox(), choiceArea());
			}
			return true;
		}
		if (leftClick && tab.icon == CategoryIcon.SETTINGS && optionsBox().contains(mx, my)) {
			actionPress.press("options", optionsBox(), click.button());
			return true;
		}
		if (checkpoints() && leftClick) {
			Checkpoints.Point preview = previewCheckpoint();
			if (preview != null && checkpointColorBox(previewPanel()).contains(mx, my)) {
				editingCheckpoint = preview;
				checkpointColor.set(preview.color());
				colorPicker.open(checkpointColor, checkpointColorBox(previewPanel()), choiceArea());
				return true;
			}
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

	private Box hudFooterBox(int col, int row, boolean customColorVisible, boolean isColorSwatch) {
		int colW = (listWidth() - 6) / 2;
		int x = contentX() + col * (colW + 6);
		int y = layout.bottom() - (row == 0 ? 46 : 21);
		if (col == 1 && row == 1 && customColorVisible) {
			return isColorSwatch ? new Box(x + colW - 21, y, 21, 21) : new Box(x, y, colW - 25, 21);
		}
		return new Box(x, y, colW, 21);
	}

	private void renderHudFooter(DrawContext ctx, int mx, int my) {
		InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
		if (options == null) return;
		long now = System.nanoTime();
		boolean reduced = InterfaceOptions.reducedMotion();
		boolean custom = options.hudBlurColor.is("Custom");
		Setting<?>[] items = {options.hudScale, options.hudBlur, options.hudOpacity, options.hudBlurColor};
		for (int idx = 0; idx < items.length; idx++) {
			Setting<?> s = items[idx];
			Box box = hudFooterBox(idx % 2, idx / 2, custom, false);
			boolean hot = !choices.active() && !colorPicker.active() && box.contains(mx, my);
			UiState state = new UiState(hot, hot && pressedSetting == s, false, false);
			atScale(ctx, box, settingMotion.computeIfAbsent(s, unused -> new ButtonMotion()).update(state, reduced, now), () -> {
				if (s instanceof NumberSetting number) {
					if (hot || dragging == number) NvgCanvas.glass(ctx, box.x(), box.y(), box.w(), box.h(), 8, 12.5f, 0x681A1622, .45f);
					int trackWidth = 44;
					boolean showVal = hot || dragging == number;
					String val = showVal ? String.format(Locale.ROOT, s == options.hudScale ? "%.2f" : "%.0f", number.get()) : "";
					int valW = showVal ? Math.round(NvgCanvas.width(val) * .85f) + 4 : 0;
					label(ctx, s.name(), box.x() + 6, box.y() + 6, hot ? Glass.TEXT : DIM, false, box.w() - trackWidth - valW - 14, .88f);
					if (showVal) label(ctx, val, box.right() - trackWidth - valW - 3, box.y() + 7, Glass.TEXT, false, valW, .85f);
					float shownFrac = sliderMotion.computeIfAbsent(number, n -> new Transition(90_000_000L, (float) n.fraction()))
						.update((float) number.fraction(), reduced, now);
					Controls.slider(ctx, box.right() - trackWidth - 6, box.y() + 9, trackWidth, 3, shownFrac, new UiState(hot, dragging == number, false, false));
				} else if (s instanceof ModeSetting mode) {
					ChoiceList.anchor(ctx, textRenderer, box, custom ? "Color" : "Blur color", mode.get(), hot, 0, choices.isOpenFor(mode));
				}
			});
		}
		if (custom) {
			Box cBox = hudFooterBox(1, 1, true, true);
			boolean hot = !choices.active() && !colorPicker.active() && cBox.contains(mx, my);
			UiState state = new UiState(hot, hot && pressedSetting == options.hudCustomColor, false, false);
			atScale(ctx, cBox, settingMotion.computeIfAbsent(options.hudCustomColor, unused -> new ButtonMotion()).update(state, reduced, now), () -> {
				if (hot) NvgCanvas.glass(ctx, cBox.x(), cBox.y(), cBox.w(), cBox.h(), 8, 12.5f, 0x681A1622, .45f);
				Controls.colorSwatch(ctx, cBox.x() + cBox.w() / 2, cBox.y() + cBox.h() / 2, 9, options.hudCustomColor.argb() | 0xFF000000);
			});
		}
	}

	private boolean clickModules(Click click, boolean doubled, boolean leftClick) {
		if (tab.category == Category.HUD) {
			InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
			if (options != null) {
				boolean custom = options.hudBlurColor.is("Custom");
				Setting<?>[] items = {options.hudScale, options.hudBlur, options.hudOpacity, options.hudBlurColor};
				for (int idx = 0; idx < items.length; idx++) {
					Box box = hudFooterBox(idx % 2, idx / 2, custom, false);
					if (!box.contains(click.x(), click.y())) continue;
					Setting<?> s = items[idx];
					pressedSetting = s;
					if (s instanceof ModeSetting mode) choices.open(mode, box, choiceArea());
					else if (s instanceof NumberSetting number && leftClick) {
						dragging = number;
						slide(click.x());
					}
					return true;
				}
				if (custom) {
					Box cBox = hudFooterBox(1, 1, true, true);
					if (cBox.contains(click.x(), click.y())) {
						pressedSetting = options.hudCustomColor;
						colorPicker.open(options.hudCustomColor, cBox, choiceArea());
						return true;
					}
				}
			}
		}
		List<Module> modules = ModuleManager.in(tab.category);
		for (int i = 0; i < modules.size(); i++) {
			Box tile = tileBox(i);
			if (tile.y() < contentY() || tile.bottom() > layout.bottom() || !tile.contains(click.x(), click.y())) continue;
			if (leftClick) modulePress.press(modules.get(i),tile,click.button());
			else {
				selected = modules.get(i);
				lastModule = selected.name();
				settingsScroll = 0;
				settingsFocus=-1;
			}
			listening = false;
			return true;
		}
		if (selected == null) return super.mouseClicked(click, doubled);
		int bindY = contentY();
		if (new Box(paneX(), bindY, paneWidth(), ROW).contains(click.x(), click.y())) {
			var bind = selected.bind();
			if (leftClick) listening = true;
			else bind.setMode(bind.mode() == BindSetting.Mode.TOGGLE ? BindSetting.Mode.HOLD : BindSetting.Mode.TOGGLE);
			return true;
		}
		List<Setting<?>> settings = selected.settings().stream().filter(Setting::isVisible).toList();
		for (int i = settingsScroll; i < settings.size() && i < settingsScroll + visibleSettings(); i++) {
			Setting<?> s = settings.get(i);
			Box rowBox = settingBox(s, bindY + ROW * (i - settingsScroll + 1));
			if (!rowBox.contains(click.x(), click.y())) continue;
			settingsFocus=i;
			pressedSetting = s;
			if (s instanceof BoolSetting bool && leftClick) bool.toggle();
			else if (s instanceof ModeSetting mode) choices.open(mode, rowBox, choiceArea());
			else if (s instanceof ColorSetting color) colorPicker.open(color, rowBox, choiceArea());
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
		if(choices.active())return choices.scroll(v);
		if(colorPicker.active())return true;
		x /= viewportScale;
		y = y/viewportScale-openingOffset;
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

	private void slide(double x) {
		InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
		if (tab.category == Category.HUD && options != null
			&& (dragging == options.hudScale || dragging == options.hudBlur || dragging == options.hudOpacity)) {
			int idx = dragging == options.hudScale ? 0 : dragging == options.hudBlur ? 1 : 2;
			Box box = hudFooterBox(idx % 2, idx / 2, options.hudBlurColor.is("Custom"), false);
			int track = 44;
			dragging.setFraction((x - (box.right() - track - 6)) / track);
			if (dragging == options.hudScale) {
				double val = options.hudScale.get();
				for (Module m : ModuleManager.in(Category.HUD)) {
					if (m instanceof HudModule hud) hud.scale.set(val);
				}
			}
			return;
		}
		int rightEdge = misc() ? contentX() + Math.min(contentWidth(), 210) : paneX() + paneWidth();
		int track = misc() ? 58 : 54;
		dragging.setFraction((x - (rightEdge - track - 6)) / track);
	}

	@Override
	public boolean mouseDragged(Click click, double dx, double dy) {
		click = localClick(click);
		if (colorPicker.drag(click.x(), click.y())) { syncPickerUpdates(); return true; }
		if (draggingScroll != 0) {
			dragScrollbar(click.y());
			return true;
		}
		if (dragging == null) return super.mouseDragged(click, dx / viewportScale, dy / viewportScale);
		slide(click.x());
		return true;
	}

	private void dragScrollbar(double my) {
		if (draggingScroll == 1) {
			int track = collection() ? collectionRows() * collectionStep() - 3 : layout.bottom() - contentY();
			int total = collection() ? collectionSize() : tileRows(ModuleManager.in(tab.category).size());
			int shown = collection() ? collectionRows() : shownTileRows();
			int max = Math.max(0, total - shown);
			if (max > 0 && track > 0) scroll = Math.clamp((int) Math.round((my - contentY()) / track * max), 0, max);
		} else if (draggingScroll == 2 && selected != null) {
			int y = contentY() + ROW;
			int track = visibleSettings() * ROW;
			int total = (int) selected.settings().stream().filter(Setting::isVisible).count();
			int max = Math.max(0, total - visibleSettings());
			if (max > 0 && track > 0) settingsScroll = Math.clamp((int) Math.round((my - y) / track * max), 0, max);
		}
	}

	@Override
	public boolean mouseReleased(Click click) {
		click = localClick(click);
		pressedSetting = null;
		draggingScroll = 0;
		if (colorPicker.release(click.button())) { syncPickerUpdates(); return true; }
		if(choices.active()){choices.release(click.x(),click.y(),click.button());InterfaceOptions.syncTheme();return true;}
		if(modulePress.active()&&click.button()==GLFW.GLFW_MOUSE_BUTTON_LEFT){
			Module activated=modulePress.release(click.x(),click.y(),click.button());
			if(activated!=null)activated.toggle();
			return true;
		}
		if (profilePress.active() && click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			String name = profilePress.release(click.x(), click.y(), click.button());
			if (name != null && !name.equals(ProfileManager.current())) {
				ProfileManager.loadResult(name);
				previewCache.clear();
			}
			return true;
		}
		if (actionPress.active() && click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			String action = actionPress.release(click.x(), click.y(), click.button());
			if ("misc".equals(action)) {
				InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
				if (options != null) options.reduceMotion.toggle();
			} else if ("options".equals(action)) {
				client.setScreen(new OptionsScreen(this, client.options));
			}
			return true;
		}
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
		if(choices.key(key)){InterfaceOptions.syncTheme();return true;}
		if(colorPicker.key(key))return true;
		if(profiles()&&!nameField.isFocused()&&collectionFocus<0&&(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_SPACE)) {
			var options=ModuleManager.get(InterfaceOptions.class);
			if(options!=null)choices.open(options.theme,themeBox(),choiceArea());
			return true;
		}
		if (misc() && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE)) {
			InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
			if (options != null) options.reduceMotion.toggle();
			return true;
		}
		if (tab.icon == CategoryIcon.SETTINGS && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE)) {
			client.setScreen(new OptionsScreen(this, client.options));
			return true;
		}
		if(tab.category!=null&&!misc()&&selected!=null&&!listening) {
			var visible=selected.settings().stream().filter(Setting::isVisible).toList();
			if(!visible.isEmpty()&&(key==GLFW.GLFW_KEY_TAB||key==GLFW.GLFW_KEY_DOWN||key==GLFW.GLFW_KEY_UP)) {
				keyboardSettingsFocus=true;
				boolean backwards = key == GLFW.GLFW_KEY_UP || (key == GLFW.GLFW_KEY_TAB && (input.modifiers() & GLFW.GLFW_MOD_SHIFT) != 0);
				settingsFocus=Math.floorMod(settingsFocus+(backwards?-1:1),visible.size());
				if(settingsFocus<settingsScroll)settingsScroll=settingsFocus;
				if(settingsFocus>=settingsScroll+visibleSettings())settingsScroll=settingsFocus-visibleSettings()+1;
				return true;
			}
			if(keyboardSettingsFocus&&settingsFocus>=0&&settingsFocus<visible.size()&&(key==GLFW.GLFW_KEY_LEFT||key==GLFW.GLFW_KEY_RIGHT)) {
				if(visible.get(settingsFocus) instanceof NumberSetting number) {
					number.set(number.get()+(key==GLFW.GLFW_KEY_RIGHT?number.step():-number.step()));
					return true;
				}
			}
			if(settingsFocus>=0&&settingsFocus<visible.size()&&(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_SPACE)) {
				var setting=visible.get(settingsFocus);
				if(setting instanceof ModeSetting mode)choices.open(mode,new Box(paneX(),contentY()+ROW*(settingsFocus-settingsScroll+1),paneWidth(),ROW),choiceArea());
				else if(setting instanceof BoolSetting bool)bool.toggle();
				return true;
			}
		}
		if (listening && selected != null) {
			if (key != GLFW.GLFW_KEY_ESCAPE) {
				selected.bind().set(key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE ? BindSetting.NONE : key);
			}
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
		return new Click(click.x() / viewportScale, click.y() / viewportScale-openingOffset,
			new MouseInput(click.button(), click.modifiers()));
	}

	private static String keyName(int key) {
		if ((key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z) || (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9)) {
			return Character.toString((char) key);
		}
		return InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText().getString();
	}
}
