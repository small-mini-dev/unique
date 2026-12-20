package dev.unique.gui;

import dev.unique.module.impl.misc.InterfaceOptions;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class UniqueTitleScreen extends Screen {
	private static final String[][] CHANGELOG = {
		{"0.3", "Preset previews and checkpoint tracking", "Frosted minimap and compact inventory"},
		{"0.2", "Low armor durability warnings", "Item outlines in the World concept"},
		{"0.1", "Watermark, coordinates, armor and effects", "Right Shift opens the overlay"}
	};
	private final String version = FabricLoader.getInstance().getModContainer("unique").orElseThrow()
		.getMetadata().getVersion().getFriendlyString();
	private int left, top, buttonWidth;

	public UniqueTitleScreen() {
		super(Text.literal("Unique"));
	}

	@Override
	protected void init() {
		left = Math.max(12, width / 14);
		top = Math.max(10, (height - 156) / 3);
		buttonWidth = Math.min(154, Math.max(68, width / 3));
		int y = top + 36;
		addDrawableChild(new MenuButton(y, "Play", true, () -> client.setScreen(new MultiplayerScreen(this))))
			.active = client.isMultiplayerEnabled();
		addDrawableChild(new MenuButton(y + 28, "Singleplayer", false, () -> client.setScreen(new SelectWorldScreen(this))));
		addDrawableChild(new MenuButton(y + 52, "Settings", false, () -> client.setScreen(new OptionsScreen(this, client.options))));
		addDrawableChild(new MenuButton(y + 76, "Quit", false, client::scheduleStop));
	}

	@Override
	public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		scene(ctx);
		Glass.logo(ctx, client, left, top + 1, 25);
		var matrices = ctx.getMatrices();
		matrices.pushMatrix();
		matrices.translate(left + 31, top + 5);
		matrices.scale(2.4f);
		ctx.drawText(textRenderer, "unique", 0, 0, Glass.TEXT, false);
		matrices.popMatrix();
		ctx.drawText(textRenderer, version + "  /  1.21.11", left, height - 19, Glass.DIM, false);
		renderChangelog(ctx);
		super.render(ctx, mouseX, mouseY, delta);
	}

	private void scene(DrawContext ctx) {
		ctx.fillGradient(0, 0, width, height, 0xFF101525, 0xFF476B70);
		int moon = Math.max(12, height / 7);
		ctx.fill(width * 3 / 4, height / 6, width * 3 / 4 + moon, height / 6 + moon, 0xFFD0DFCF);
		ctx.fill(width * 3 / 4, height / 6, width * 3 / 4 + moon, height / 6 + moon / 6, 0xFFE7EBDD);
		ridge(ctx, 0xFF27444C, 70, 67, 69, 64, 59, 52, 46, 52, 57, 64, 60, 55);
		ridge(ctx, 0xFF172C35, 66, 70, 75, 74, 72, 67, 70, 75, 77, 72, 65, 61);
		ridge(ctx, 0xFF0C1A21, 86, 86, 82, 82, 86, 84, 80, 77, 81, 79, 74, 74);
		ctx.fillGradient(0, 0, width, height, 0x2410111D, 0x3A081219);
	}

	private void ridge(DrawContext ctx, int color, int... heights) {
		for (int i = 0; i < heights.length; i++) {
			ctx.fill(width * i / heights.length, height * heights[i] / 100,
				width * (i + 1) / heights.length, height, color);
		}
	}

	private void renderChangelog(DrawContext ctx) {
		int x = left + buttonWidth + 18;
		int right = width - left;
		if (right - x < 82 || height < 148) return;
		int w = Math.min(182, right - x);
		x = right - w;
		int y = Math.max(8, height - 132);
		Glass.panel(ctx, x, y, w, 114, 8, Glass.RAISED);
		ctx.drawText(textRenderer, "Design changelog", x + 8, y + 8, Glass.TEXT, false);
		int rowY = y + 23;
		for (int i = 0; i < CHANGELOG.length; i++) {
			String[] entry = CHANGELOG[i];
			if (i != 0) ctx.fill(x + 8, rowY - 5, x + w - 8, rowY - 4, 0x24FFFFFF);
			ctx.drawText(textRenderer, entry[0], x + 8, rowY, i == 0 ? Palette.LAVA : Glass.TEXT, false);
			for (int j = 1; j < entry.length; j++) {
				String line = textRenderer.trimToWidth(entry[j], w - 34);
				ctx.drawText(textRenderer, line, x + 27, rowY + (j - 1) * 10, Glass.DIM, false);
			}
			rowY += 28;
		}
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	private final class MenuButton extends ClickableWidget {
		private final boolean primary;
		private final Runnable action;
		private boolean pressed;
		private float scale = 1;
		private long lastFrame;

		MenuButton(int y, String name, boolean primary, Runnable action) {
			super(left, y, buttonWidth, primary ? 25 : 21, Text.literal(name));
			this.primary = primary;
			this.action = action;
		}

		@Override
		protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
			long now = System.nanoTime();
			float step = lastFrame == 0 ? 1 : Math.min(1, (now - lastFrame) / 85_000_000f);
			lastFrame = now;
			float target = !active ? 1 : pressed ? .97f : isHovered() || isFocused() ? 1.035f : 1;
			scale = InterfaceOptions.reducedMotion() ? 1 : scale + (target - scale) * step;
			float x = getX() + getWidth() / 2f, y = getY() + getHeight() / 2f;
			var matrices = ctx.getMatrices();
			matrices.pushMatrix();
			matrices.translate(x, y).scale(scale).translate(-x, -y);
			Glass.panel(ctx, getX(), getY(), getWidth(), getHeight(), 6, primary ? Glass.SELECTED : Glass.RAISED);
			if (isFocused()) ctx.drawStrokedRectangle(getX(), getY(), getWidth(), getHeight(), Palette.LAVA);
			ctx.drawText(textRenderer, getMessage(), getX() + 8, getY() + (getHeight() - 8) / 2,
				active ? Glass.TEXT : Glass.DIM, false);
			matrices.popMatrix();
		}

		@Override
		public void onClick(Click click, boolean doubled) {
			pressed = true;
		}

		@Override
		public void onRelease(Click click) {
			if (pressed && isMouseOver(click.x(), click.y())) action.run();
			pressed = false;
		}

		@Override
		public boolean keyPressed(KeyInput input) {
			if (active && (input.key() == GLFW.GLFW_KEY_ENTER || input.key() == GLFW.GLFW_KEY_KP_ENTER || input.key() == GLFW.GLFW_KEY_SPACE)) {
				action.run();
				return true;
			}
			return false;
		}

		@Override
		protected void appendClickableNarrations(NarrationMessageBuilder builder) {
			appendDefaultNarrations(builder);
		}
	}
}
