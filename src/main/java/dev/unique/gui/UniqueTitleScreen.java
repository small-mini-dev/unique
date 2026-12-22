package dev.unique.gui;

import dev.unique.gui.component.ButtonMotion;
import dev.unique.gui.component.Controls;
import dev.unique.gui.component.UiState;
import dev.unique.gui.title.TitleChangelog;
import dev.unique.gui.title.TitleLayout;
import dev.unique.gui.title.TitleScene;
import dev.unique.gui.title.TitleText;
import dev.unique.module.impl.misc.InterfaceOptions;
import dev.unique.render.NvgCanvas;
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
	private final String versions = versionLabel();
	private TitleLayout layout;
	private TitleChangelog changelog;
	private MenuButton play, pressedButton;

	public UniqueTitleScreen() {
		super(Text.literal("Unique"));
	}

	@Override
	protected void init() {
		layout = TitleLayout.fit(width, height, client.getWindow().getScaleFactor());
		pressedButton = null;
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
		NvgCanvas.begin(ctx);
		try {
			TitleScene.render(ctx, width, height);
			NvgCanvas.useCanvasBackdrop(ctx);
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
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) pressedButton = null;
		return super.mouseClicked(click, doubled);
	}

	@Override
	public boolean mouseReleased(Click click) {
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
				int tint = primary ? 0x24FFFFFF : 0x14FFFFFF;
				if (keyboardFocus && active) {
					int ring = layout.px(2);
					// Translucent surface must not cover an opaque focus background.
					NvgCanvas.fill(ctx, x + radius, y - ring, x + w - radius, y, Palette.LAVA);
					NvgCanvas.fill(ctx, x + radius, y + h, x + w - radius, y + h + ring, Palette.LAVA);
					NvgCanvas.fill(ctx, x - ring, y + radius, x, y + h - radius, Palette.LAVA);
					NvgCanvas.fill(ctx, x + w, y + radius, x + w + ring, y + h - radius, Palette.LAVA);
				}
				Controls.glass(ctx, x, y, w, h, radius, 16 * layout.scale(), tint);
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
