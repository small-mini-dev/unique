package dev.unique.gui;

import dev.unique.gui.Palette;
import dev.unique.gui.component.ButtonMotion;
import dev.unique.gui.component.Controls;
import dev.unique.gui.component.Transition;
import dev.unique.gui.component.UiState;
import dev.unique.gui.component.icons.CategoryIcon;
import dev.unique.gui.title.TitleChangelog;
import dev.unique.gui.title.TitleLayout;
import dev.unique.gui.title.TitleScene;
import dev.unique.gui.title.TitleText;
import dev.unique.gui.title.VideoBackground;
import dev.unique.module.ModuleManager;
import dev.unique.module.impl.misc.InterfaceOptions;
import dev.unique.render.NvgCanvas;
import dev.unique.setting.NumberSetting;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerWarningScreen;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class UniqueTitleScreen extends Screen {
	private static final int TEXT = 0xFFF4F1F6, DIM = 0x9EF4F1F6;
	private static final float[][] PLAY_MARK = {{6, 4, 16, 10, 6, 16, 6, 4}};
	private static final float[][] BG_ICON = {
		{3, 4, 17, 4, 17, 16, 3, 16, 3, 4},
		{4, 14, 8, 10, 11, 13, 14, 9, 16, 14}
	};
	private enum CornerPanel { NONE, SETTINGS, BACKGROUNDS }
	private final String versions = versionLabel();
	private TitleLayout layout;
	private TitleChangelog changelog;
	private MenuButton play, pressedButton;
	private CornerPanel activePanel = CornerPanel.NONE;
	private NumberSetting draggingSetting;
	private final ButtonMotion leftCircleMotion = new ButtonMotion();
	private final ButtonMotion rightCircleMotion = new ButtonMotion();
	private final Transition settingsOpen = new Transition(170_000_000L, 0f);
	private final Transition backgroundOpen = new Transition(170_000_000L, 0f);
	private final Transition mainMenuToggle = new Transition(120_000_000L, 1f);
	private final Transition cleanButtonsToggle = new Transition(120_000_000L, 1f);
	private final Map<NumberSetting, Transition> sliderMotion = new IdentityHashMap<>();

	public UniqueTitleScreen() {
		super(Text.literal("Unique"));
	}

	@Override
	protected void init() {
		layout = TitleLayout.fit(width, height, client.getWindow().getScaleFactor(), InterfaceOptions.titleButtonScale());
		pressedButton = null;
		draggingSetting = null;
		clearChildren();
		int y = layout.menuY();
		play = addDrawableChild(new MenuButton(y, layout.playHeight(), "Play", true, this::openMultiplayer));
		updateMultiplayerButton();
		y += layout.playHeight() + layout.gap();
		int rowStep = layout.rowHeight() + layout.gap();
		addDrawableChild(new MenuButton(y, layout.rowHeight(), "Singleplayer", false,
			() -> client.setScreen(new SelectWorldScreen(this))));
		addDrawableChild(new MenuButton(y + rowStep, layout.rowHeight(), "Settings", false,
			() -> client.setScreen(new OptionsScreen(this, client.options))));
		addDrawableChild(new MenuButton(y + 2 * rowStep, layout.rowHeight(), "Quit", false, client::scheduleStop));
		changelog = addDrawableChild(new TitleChangelog(layout, textRenderer, changelog == null ? 0 : changelog.scroll()));
	}

	private void openMultiplayer() {
		if (!client.isMultiplayerEnabled()) return;
		client.setScreen(client.options.skipMultiplayerWarning
			? new MultiplayerScreen(this) : new MultiplayerWarningScreen(this));
	}

	@Override
	public void tick() {
		super.tick();
		if (play != null && play.active != client.isMultiplayerEnabled()) updateMultiplayerButton();
	}

	private void updateMultiplayerButton() {
		play.active = client.isMultiplayerEnabled();
		play.setTooltip(play.active ? null : Tooltip.of(Text.literal("Multiplayer is unavailable.")));
	}

	private static String versionLabel() {
		String mod = FabricLoader.getInstance().getModContainer("unique")
			.map(container -> container.getMetadata().getVersion().getFriendlyString()).orElse("");
		String game = FabricLoader.getInstance().getModContainer("minecraft")
			.map(container -> container.getMetadata().getVersion().getFriendlyString()).orElse("");
		return mod.isEmpty() ? game : game.isEmpty() ? mod : mod + " · " + game;
	}

	@Override
	public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		String bg = InterfaceOptions.titleBackground();
		boolean video = VideoBackground.isVideo(bg);
		if (video) {
			VideoBackground.render(ctx, client, width, height, bg);
			ctx.createNewRootLayer();
		}
		NvgCanvas.begin(ctx);
		try {
			if (!video) TitleScene.render(ctx, width, height);
			else NvgCanvas.horizontalGradient(ctx, 0, 0, (int) (width * .65f), height, 0xA8080912, 0x00080912);
			int wordmarkX = layout.left() + layout.px(72);
			float logoSize = 80 * layout.scale();
			float logoWidth = Math.max(1, Math.min(248 * layout.scale(), layout.newsX() - wordmarkX - layout.px(16)));
			float logoCompression = logoWidth / (float) TitleText.width("unique", logoSize, true);
			TitleText.draw(ctx, textRenderer, "unique", wordmarkX, layout.logoY() + layout.px(12),
				logoSize, logoCompression, TEXT, true);
			float footerSize = 13 * layout.scale();
			float footerWidth = layout.newsX() - layout.left() - layout.px(12);
			float footerCompression = Math.min(1, footerWidth / (float) Math.max(1, TitleText.width(versions, footerSize, false)));
			TitleText.draw(ctx, textRenderer, versions, layout.left(), layout.footerY(),
				footerSize, footerCompression, DIM, false);
			super.render(ctx, mouseX, mouseY, delta);
		} finally {
			NvgCanvas.end();
		}
		// The bundled mark is a vanilla GUI texture; draw it above the recorded NanoVG scene.
		ctx.createNewRootLayer();
		Glass.logo(ctx, client, layout.left(), layout.logoY() + layout.px(20), layout.px(56));
		NvgCanvas.begin(ctx);
		try {
			renderCornerControls(ctx, mouseX, mouseY);
		} finally {
			NvgCanvas.end();
		}
	}

	private int cornerMargin() { return Math.max(10, layout.px(16)); }
	private int cornerSize() { return Math.max(20, layout.px(26)); }
	private boolean inCircle(double mx, double my, int x, int y, int s) {
		return mx >= x && mx <= x + s && my >= y && my <= y + s;
	}

	private void renderCornerControls(DrawContext ctx, int mx, int my) {
		int m = cornerMargin(), s = cornerSize();
		int rx = width - m - s;
		long now = System.nanoTime();
		boolean reduced = InterfaceOptions.reducedMotion();
		float blur = InterfaceOptions.titleBlurRadius() * layout.scale();
		int tint = InterfaceOptions.titleGlassTint(false);

		boolean leftHot = inCircle(mx, my, m, m, s);
		float leftScale = leftCircleMotion.update(new UiState(leftHot, false, activePanel == CornerPanel.SETTINGS, false), reduced, now);
		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(m + s / 2f, m + s / 2f).scale(leftScale).translate(-(m + s / 2f), -(m + s / 2f));
		boolean leftActive = activePanel == CornerPanel.SETTINGS || leftHot;
		int glId = VideoBackground.blurGlId();
		if (glId > 0 && InterfaceOptions.titleBlurRadius() > 0) {
			NvgCanvas.blurredBackdrop(ctx, m, m, s, s, s / 2, glId, VideoBackground.BLUR_W, VideoBackground.BLUR_H, leftActive ? 0x70262132 : 0x521A1624, .55f);
		} else {
			NvgCanvas.panel(ctx, m, m, s, s, s / 2, leftActive ? 0x70262132 : 0x521A1624);
		}
		CategoryIcon.MISC.draw(ctx, m + s / 2 - 6, m + s / 2 - 6, 12, leftActive ? TEXT : DIM);
		ctx.getMatrices().popMatrix();

		boolean rightHot = inCircle(mx, my, rx, m, s);
		float rightScale = rightCircleMotion.update(new UiState(rightHot, false, activePanel == CornerPanel.BACKGROUNDS, false), reduced, now);
		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(rx + s / 2f, m + s / 2f).scale(rightScale).translate(-(rx + s / 2f), -(m + s / 2f));
		boolean rightActive = activePanel == CornerPanel.BACKGROUNDS || rightHot;
		if (glId > 0 && InterfaceOptions.titleBlurRadius() > 0) {
			NvgCanvas.blurredBackdrop(ctx, rx, m, s, s, s / 2, glId, VideoBackground.BLUR_W, VideoBackground.BLUR_H, rightActive ? 0x70262132 : 0x521A1624, .55f);
		} else {
			NvgCanvas.panel(ctx, rx, m, s, s, s / 2, rightActive ? 0x70262132 : 0x521A1624);
		}
		NvgCanvas.stroke(ctx, rx + s / 2 - 6, m + s / 2 - 6, 12, 1.4f, rightActive ? TEXT : DIM, BG_ICON);
		ctx.getMatrices().popMatrix();

		float settingsVis = settingsOpen.update(activePanel == CornerPanel.SETTINGS ? 1f : 0f, reduced, now);
		if (settingsVis > 0.01f) renderSettingsPanel(ctx, mx, my, m, m + s + 6, blur, glId, settingsVis, now, reduced);
		float bgVis = backgroundOpen.update(activePanel == CornerPanel.BACKGROUNDS ? 1f : 0f, reduced, now);
		if (bgVis > 0.01f) renderBackgroundPanel(ctx, mx, my, rx + s, m + s + 6, blur, glId, bgVis);
	}

	private int settingsPanelW() { return Math.max(176, layout.px(200)); }
	private int settingsPanelH() { return 132; }

	private void renderSettingsPanel(DrawContext ctx, int mx, int my, int px, int py, float blur, int glId, float vis, long now, boolean reduced) {
		InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
		if (options == null) return;
		int pw = settingsPanelW(), ph = settingsPanelH();
		float s = 0.90f + 0.10f * vis;
		ctx.enableScissor(px - 4, py - 2, px + pw + 4, py + Math.max(1, Math.round((ph + 6) * vis)));
		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(px, py).scale(s).translate(-px, -py);
		if (glId > 0 && InterfaceOptions.titleBlurRadius() > 0) {
			NvgCanvas.blurredBackdrop(ctx, px, py, pw, ph, 12, glId, VideoBackground.BLUR_W, VideoBackground.BLUR_H, 0x7016131E, .45f);
		} else {
			NvgCanvas.glass(ctx, px, py, pw, ph, 12, Math.max(12f, blur), 0x7016131E, .45f);
		}
		NumberSetting[] items = {options.titleOpacity, options.titleBlur, options.titleButtonScale};
		String[] names = {"Opacity", "Blur", "Button size"};
		for (int i = 0; i < items.length; i++) {
			NumberSetting n = items[i];
			int ry = py + 8 + i * 24;
			boolean hot = draggingSetting == n || (mx >= px + 6 && mx <= px + pw - 6 && my >= ry && my <= ry + 20);
			if (hot) NvgCanvas.glass(ctx, px + 6, ry, pw - 12, 20, 7, 10f, 0x551A1622, .45f);
			NvgCanvas.text(ctx, textRenderer, names[i], px + 12, ry + 6, hot ? TEXT : DIM, false);
			String val = String.format(Locale.ROOT, i == 2 ? "%.2f" : "%.0f", n.get());
			int trackW = 54;
			int trackX = px + pw - trackW - 14;
			int valW = NvgCanvas.width(val);
			NvgCanvas.text(ctx, textRenderer, val, trackX - valW - 6, ry + 6, hot ? TEXT : DIM, false);
			float frac = sliderMotion.computeIfAbsent(n, k -> new Transition(90_000_000L, (float) k.fraction()))
				.update((float) n.fraction(), reduced, now);
			Controls.slider(ctx, trackX, ry + 9, trackW, 3, frac, new UiState(hot, draggingSetting == n, false, false));
		}
		String[] toggleNames = {"Main menu", "Clean buttons"};
		boolean[] toggleStates = {options.customTitleScreen.on(), options.customVanillaGui.on()};
		Transition[] toggleMotions = {mainMenuToggle, cleanButtonsToggle};
		for (int i = 0; i < toggleNames.length; i++) {
			int ry = py + 8 + (3 + i) * 24;
			boolean hot = mx >= px + 6 && mx <= px + pw - 6 && my >= ry && my <= ry + 20;
			if (hot) NvgCanvas.glass(ctx, px + 6, ry, pw - 12, 20, 7, 10f, 0x551A1622, .45f);
			NvgCanvas.text(ctx, textRenderer, toggleNames[i], px + 12, ry + 6, hot ? TEXT : DIM, false);
			float pos = toggleMotions[i].update(toggleStates[i] ? 1f : 0f, reduced, now);
			int pillW = 24, pillH = 12, pillX = px + pw - pillW - 14, pillY = ry + 4;
			NvgCanvas.panel(ctx, pillX, pillY, pillW, pillH, pillH / 2, toggleStates[i] ? Palette.LAVA : 0x38FFFFFF);
			NvgCanvas.circle(ctx, pillX + 6 + pos * (pillW - 12), pillY + pillH / 2f, 4f, TEXT);
		}
		ctx.getMatrices().popMatrix();
		ctx.disableScissor();
	}

	private static final String[] BACKGROUNDS = {"Northern Lights", "Forest"};

	private void renderBackgroundPanel(DrawContext ctx, int mx, int my, int rightEdge, int py, float blur, int glId, float vis) {
		int pw = Math.max(138, layout.px(154)), ph = 28 + BACKGROUNDS.length * 22;
		int px = rightEdge - pw;
		String current = InterfaceOptions.titleBackground();
		float s = 0.90f + 0.10f * vis;
		ctx.enableScissor(px - 4, py - 2, rightEdge + 4, py + Math.max(1, Math.round((ph + 6) * vis)));
		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(rightEdge, py).scale(s).translate(-rightEdge, -py);
		if (glId > 0 && InterfaceOptions.titleBlurRadius() > 0) {
			NvgCanvas.blurredBackdrop(ctx, px, py, pw, ph, 12, glId, VideoBackground.BLUR_W, VideoBackground.BLUR_H, 0x7816131E, .45f);
		} else {
			NvgCanvas.glass(ctx, px, py, pw, ph, 12, Math.max(12f, blur), 0x7816131E, .45f);
		}
		NvgCanvas.text(ctx, textRenderer, "Background", px + 12, py + 8, DIM, false);
		for (int i = 0; i < BACKGROUNDS.length; i++) {
			int ry = py + 22 + i * 22;
			boolean selected = BACKGROUNDS[i].equals(current);
			boolean hot = mx >= px + 6 && mx <= px + pw - 6 && my >= ry && my <= ry + 20;
			if (hot || selected) NvgCanvas.glass(ctx, px + 6, ry, pw - 12, 20, 7, 10f, hot ? 0x68242030 : 0x481A1624, .45f);
			NvgCanvas.text(ctx, textRenderer, BACKGROUNDS[i], px + 12, ry + 6, hot || selected ? TEXT : DIM, false);
		}
		ctx.getMatrices().popMatrix();
		ctx.disableScissor();
	}

	private void slideTitleSetting(double mx) {
		if (draggingSetting == null) return;
		int px = cornerMargin();
		int pw = settingsPanelW();
		int trackW = 54;
		int trackX = px + pw - trackW - 14;
		draggingSetting.setFraction((mx - trackX) / trackW);
		InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
		if (options != null && draggingSetting == options.titleButtonScale) {
			layout = TitleLayout.fit(width, height, client.getWindow().getScaleFactor(), InterfaceOptions.titleButtonScale());
			init();
			draggingSetting = options.titleButtonScale;
		}
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		double mx = click.x(), my = click.y();
		boolean leftClick = click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT;
		if (leftClick) {
			pressedButton = null;
			int m = cornerMargin(), s = cornerSize();
			int rx = width - m - s;
			if (inCircle(mx, my, m, m, s)) {
				activePanel = activePanel == CornerPanel.SETTINGS ? CornerPanel.NONE : CornerPanel.SETTINGS;
				return true;
			}
			if (inCircle(mx, my, rx, m, s)) {
				activePanel = activePanel == CornerPanel.BACKGROUNDS ? CornerPanel.NONE : CornerPanel.BACKGROUNDS;
				return true;
			}
			if (activePanel == CornerPanel.SETTINGS) {
				int px = m, py = m + s + 6, pw = settingsPanelW(), ph = settingsPanelH();
				if (mx >= px && mx <= px + pw && my >= py && my <= py + ph) {
					InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
					if (options != null) {
						NumberSetting[] items = {options.titleOpacity, options.titleBlur, options.titleButtonScale};
						for (int i = 0; i < items.length; i++) {
							int ry = py + 8 + i * 24;
							if (my >= ry && my <= ry + 20) {
								draggingSetting = items[i];
								slideTitleSetting(mx);
								return true;
							}
						}
						int row3 = py + 8 + 3 * 24;
						if (my >= row3 && my <= row3 + 20) {
							options.customTitleScreen.toggle();
							if (!options.customTitleScreen.on()) {
								client.setScreen(new net.minecraft.client.gui.screen.TitleScreen());
							}
							return true;
						}
						int row4 = py + 8 + 4 * 24;
						if (my >= row4 && my <= row4 + 20) {
							options.customVanillaGui.toggle();
							return true;
						}
					}
					return true;
				}
				activePanel = CornerPanel.NONE;
			} else if (activePanel == CornerPanel.BACKGROUNDS) {
				int pw = Math.max(138, layout.px(154)), ph = 28 + BACKGROUNDS.length * 22;
				int px = rx + s - pw, py = m + s + 6;
				if (mx >= px && mx <= px + pw && my >= py && my <= py + ph) {
					InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
					if (options != null) {
						for (int i = 0; i < BACKGROUNDS.length; i++) {
							int ry = py + 22 + i * 22;
							if (my >= ry && my <= ry + 20) {
								options.titleBackground.set(BACKGROUNDS[i]);
								return true;
							}
						}
					}
					return true;
				}
				activePanel = CornerPanel.NONE;
			}
		}
		return super.mouseClicked(click, doubled);
	}

	@Override
	public boolean mouseDragged(Click click, double dx, double dy) {
		if (draggingSetting != null) {
			slideTitleSetting(click.x());
			return true;
		}
		return super.mouseDragged(click, dx, dy);
	}

	@Override
	public boolean mouseReleased(Click click) {
		draggingSetting = null;
		if (click.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT || pressedButton == null) return super.mouseReleased(click);
		// Release belongs to the button that received the press, even when the pointer leaves it.
		MenuButton button = pressedButton;
		pressedButton = null;
		setDragging(false);
		if (button.active && button.isMouseOver(click.x(), click.y())) button.action.run();
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double horizontalAmount, double verticalAmount) {
		return changelog != null && changelog.mouseScrolled(x, y, horizontalAmount, verticalAmount);
	}

	@Override
	public void removed() {
		pressedButton = null;
		super.removed();
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	private final class MenuButton extends ClickableWidget {
		private final boolean primary, dim;
		private final Runnable action;
		private final ButtonMotion motion = new ButtonMotion();

		MenuButton(int y, int height, String name, boolean primary, Runnable action) {
			super(layout.left(), y, layout.menuWidth(), height, Text.literal(name));
			this.primary = primary;
			this.dim = name.equals("Quit");
			this.action = action;
		}

		@Override
		protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
			boolean keyboardFocus = isFocused() && client.getNavigationType().isKeyboard();
			UiState state = new UiState(isHovered(), pressedButton == this, keyboardFocus, !active);
			float scale = motion.update(state, InterfaceOptions.reducedMotion(), System.nanoTime());
			int x = getX(), y = getY(), w = getWidth(), h = getHeight();
			int radius = layout.px(12);
			float centerX = x + w / 2f, centerY = y + h / 2f;
			var matrices = ctx.getMatrices();
			matrices.pushMatrix();
			try {
				matrices.translate(centerX, centerY).scale(scale).translate(-centerX, -centerY);
				int tint = InterfaceOptions.titleGlassTint(primary);
				if (keyboardFocus && active) {
					int ring = Math.max(1, layout.px(2));
					NvgCanvas.roundedOutline(ctx, x - ring, y - ring, w + ring * 2, h + ring * 2, radius + ring, ring, Palette.LAVA);
				}
				int glId = VideoBackground.blurGlId();
				if (glId > 0 && InterfaceOptions.titleBlurRadius() > 0) {
					NvgCanvas.blurredBackdrop(ctx, x, y, w, h, radius, glId, VideoBackground.BLUR_W, VideoBackground.BLUR_H, tint, .55f);
				} else {
					NvgCanvas.panel(ctx, x, y, w, h, radius, tint);
				}
				int labelX = x + layout.px(16);
				if (primary) {
					int icon = layout.px(20);
					NvgCanvas.stroke(ctx, labelX, y + (h - icon) / 2, icon, 1.8f,
						active ? Palette.LAVA : DIM, PLAY_MARK);
					labelX += layout.px(32);
				}
				float size = (primary ? 22 : 18) * layout.scale();
				int color = !active ? 0x70F4F1F6 : dim ? DIM : TEXT;
				TitleText.draw(ctx, textRenderer, getMessage().getString(), labelX, y + Math.round((h - size) / 2),
					size, color, primary);
			} finally {
				matrices.popMatrix();
			}
		}

		@Override
		public void onClick(Click click, boolean doubled) {
			pressedButton = this;
		}

		@Override
		public boolean keyPressed(KeyInput input) {
			if (!active || !isFocused() || !input.isEnterOrSpace()) return false;
			playDownSound(client.getSoundManager());
			action.run();
			return true;
		}

		@Override
		protected void appendClickableNarrations(NarrationMessageBuilder builder) {
			appendDefaultNarrations(builder);
		}
	}
}
