package dev.unique.gui.component;

import dev.unique.gui.Palette;
import dev.unique.gui.title.VideoBackground;
import dev.unique.module.impl.misc.InterfaceOptions;
import dev.unique.render.NvgCanvas;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.lwjgl.glfw.GLFW;

public final class CleanVanillaWidgets {
	private static final Map<ClickableWidget, ButtonMotion> MOTIONS = new WeakHashMap<>();
	private static final Map<Object, ButtonMotion> ENTRY_MOTIONS = new WeakHashMap<>();

	private CleanVanillaWidgets() {}

	public static boolean isEnabled() {
		return InterfaceOptions.customVanillaGui();
	}

	public static void renderButton(PressableWidget widget, DrawContext ctx) {
		render(widget, ctx, -1);
	}

	public static void renderSlider(SliderWidget widget, DrawContext ctx, double value) {
		render(widget, ctx, Math.clamp(value, 0, 1));
	}

	public static void renderTextField(TextFieldWidget field, DrawContext ctx, AnimatedFieldText animated,
			String placeholder, int selectionEnd, boolean editable) {
		int x = field.getX(), y = field.getY(), w = field.getWidth(), h = field.getHeight();
		if (w <= 0 || h <= 0) return;
		var client = MinecraftClient.getInstance();
		boolean focused = field.isFocused();
		boolean hot = field.active && field.isHovered();
		int tint = !field.active ? 0x2E16131E : focused ? 0x6E262132 : hot ? 0x5C201C2A : 0x461A1624;
		int r = Math.min(8, h / 3);
		String value = field.getText();
		int cursor = Math.clamp(field.getCursor(), 0, value.length());
		int selEnd = Math.clamp(selectionEnd, 0, value.length());
		int pad = Math.clamp(h / 4, 2, 8);
		int avail = Math.max(0, w - pad * 2 - 1);
		int caretPx = NvgCanvas.width(value.substring(0, cursor));
		int totalPx = NvgCanvas.width(value);
		int scroll = !focused || totalPx <= avail ? 0 : Math.clamp(caretPx - avail, 0, Math.max(0, totalPx - avail));

		withFrame(ctx, () -> {
			drawGlass(ctx, x, y, w, h, r, tint);
			animated.draw(ctx, client.textRenderer, value, placeholder, x, y, w, h, scroll, cursor, cursor, selEnd, focused, field.active, editable);
		});
	}

	public static void renderListBg(DrawContext ctx, int x, int y, int w, int h) {
		if (w <= 0 || h <= 0) return;
		withFrame(ctx, () -> NvgCanvas.panel(ctx, x, y, w, h, 0, 0x14080912));
	}

	public static void renderSelection(DrawContext ctx, int x, int y, int w, int h, boolean focused) {
		if (w <= 0 || h <= 0) return;
		withFrame(ctx, () -> drawGlass(ctx, x, y, w, h, 8, 0x60242030));
	}

	public static float renderEntryCard(Object key, DrawContext ctx, int x, int y, int w, int h, boolean hovered) {
		if (w <= 0 || h <= 0) return 1f;
		var client = MinecraftClient.getInstance();
		boolean pressed = hovered && GLFW.glfwGetMouseButton(client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
		UiState state = new UiState(hovered, pressed, false, false);
		float scale = ENTRY_MOTIONS.computeIfAbsent(key, unused -> new ButtonMotion())
			.update(state, InterfaceOptions.reducedMotion(), System.nanoTime());
		int tint = pressed ? 0x782C263A : hovered ? 0x62242030 : 0x421A1624;
		withFrame(ctx, () -> drawGlass(ctx, x - 3, y - 2, w + 6, h + 4, 8, tint));
		return scale;
	}

	public static void renderRoundedIcon(DrawContext ctx, net.minecraft.util.Identifier texture, int x, int y, int w, int h) {
		if (w <= 0 || h <= 0) return;
		withFrame(ctx, () -> {
			NvgCanvas.roundedFullTexture(ctx, texture, x, y, w, h, 6);
			NvgCanvas.roundedOutline(ctx, x, y, w, h, 6, 1, 0x26FFFFFF);
		});
	}

	public static void renderIconHoverOverlay(DrawContext ctx, int x, int y, int w, int h, int color) {
		if (w <= 0 || h <= 0) return;
		withFrame(ctx, () -> NvgCanvas.panel(ctx, x, y, w, h, 6, color));
	}

	public static void renderIconPlayButton(DrawContext ctx, int x, int y, int w, int h, boolean highlighted) {
		if (w <= 0 || h <= 0) return;
		withFrame(ctx, () -> NvgCanvas.roundedPlayIcon(ctx, x + 5, y + 5, Math.min(w, h) - 10, highlighted ? 0xFFF4F1F6 : 0xD0F4F1F6));
	}

	public static void renderScrollbar(DrawContext ctx, int x, int trackY, int trackH, int thumbY, int thumbH, boolean hot) {
		if (trackH <= 0 || thumbH <= 0) return;
		int w = hot ? 5 : 4;
		int rx = hot ? x - 1 : x;
		withFrame(ctx, () -> {
			NvgCanvas.panel(ctx, rx, trackY, w, trackH, w / 2, 0x28FFFFFF);
			NvgCanvas.panel(ctx, rx, thumbY, w, thumbH, w / 2, hot ? Palette.LAVA : 0x68FFFFFF);
		});
	}

	public static boolean renderTextWidget(net.minecraft.client.gui.widget.AbstractTextWidget widget, DrawContext ctx) {
		if (!isEnabled()) return false;
		var client = MinecraftClient.getInstance();
		if (client.currentScreen == null || client.currentScreen instanceof dev.unique.gui.OverlayScreen
			|| client.currentScreen instanceof dev.unique.gui.UniqueTitleScreen) return false;
		String text = widget.getMessage().getString();
		if (text == null || text.isEmpty()) return true;
		int x = widget.getX(), y = widget.getY(), w = widget.getWidth(), h = widget.getHeight();
		float textScale = 1.2f;
		int tw = Math.round(NvgCanvas.width(text) * textScale);
		int drawX = x + Math.max(0, (w - tw) / 2);
		int drawY = y + Math.max(0, (h - Math.round(9 * textScale)) / 2);
		withFrame(ctx, () -> {
			var m = ctx.getMatrices();
			m.pushMatrix();
			try {
				m.translate(drawX, drawY).scale(textScale);
				NvgCanvas.text(ctx, client.textRenderer, text, 0, 0, Palette.TEXT, false);
			} finally {
				m.popMatrix();
			}
		});
		return true;
	}

	public static boolean renderRubikText(DrawContext ctx, TextRenderer font, String text, int x, int y, int color, boolean shadow) {
		if (!isEnabled()) return false;
		var client = MinecraftClient.getInstance();
		if (client.currentScreen == null || client.currentScreen instanceof dev.unique.gui.OverlayScreen
			|| client.currentScreen instanceof dev.unique.gui.UniqueTitleScreen) return false;
		if (text == null || text.isEmpty()) return true;
		int argb = (color >>> 24) == 0 ? (0xFF000000 | color) : color;
		withFrame(ctx, () -> {
			var m = ctx.getMatrices();
			m.pushMatrix();
			try {
				m.translate(x, y - 0.25f).scale(1.06f);
				NvgCanvas.text(ctx, font, text, 0, 0, argb, false);
			} finally {
				m.popMatrix();
			}
		});
		return true;
	}

	private static void drawGlass(DrawContext ctx, int x, int y, int w, int h, int r, int tint) {
		var client = MinecraftClient.getInstance();
		if (client.world != null) {
			NvgCanvas.panel(ctx, x, y, w, h, r, tint);
		} else {
			int glId = VideoBackground.blurGlId();
			if (glId > 0) NvgCanvas.blurredBackdrop(ctx, x, y, w, h, r, glId, VideoBackground.BLUR_W, VideoBackground.BLUR_H, tint, .55f);
			else NvgCanvas.panel(ctx, x, y, w, h, r, tint);
		}
	}

	private static void withFrame(DrawContext ctx, Runnable draw) {
		boolean ownFrame = !NvgCanvas.isActive();
		if (ownFrame) NvgCanvas.begin(ctx);
		try {
			draw.run();
		} finally {
			if (ownFrame) NvgCanvas.end();
		}
	}

	private static void render(ClickableWidget widget, DrawContext ctx, double sliderValue) {
		var client = MinecraftClient.getInstance();
		int x = widget.getX(), y = widget.getY(), w = widget.getWidth(), h = widget.getHeight();
		if (w <= 0 || h <= 0) return;
		boolean hot = widget.active && widget.isHovered();
		boolean pressed = hot && GLFW.glfwGetMouseButton(client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
		boolean focus = widget.active && widget.isFocused() && client.getNavigationType().isKeyboard();
		UiState state = new UiState(hot, pressed, focus, !widget.active);
		float scale = MOTIONS.computeIfAbsent(widget, unused -> new ButtonMotion())
			.update(state, InterfaceOptions.reducedMotion(), System.nanoTime());
		int r = Math.min(8, Math.max(3, h / 3));
		int tint = !widget.active ? 0x3016131E : pressed ? 0x802C263A : hot ? 0x70242030 : 0x521B1725;
		int textColor = !widget.active ? 0x66F4F1F6 : hot || focus ? 0xFFF4F1F6 : 0xD2F4F1F6;

		withFrame(ctx, () -> {
			var matrices = ctx.getMatrices();
			matrices.pushMatrix();
			try {
				float cx = x + w / 2f, cy = y + h / 2f;
				matrices.translate(cx, cy).scale(scale).translate(-cx, -cy);
				drawGlass(ctx, x, y, w, h, r, tint);
				if (focus) NvgCanvas.roundedOutline(ctx, x, y, w, h, r, 1, Palette.LAVA);
				String label = NvgCanvas.trim(widget.getMessage().getString(), Math.max(12, w - 12));
				if (sliderValue >= 0) {
					NvgCanvas.centeredText(ctx, client.textRenderer, label, x + w / 2, y + Math.max(2, (h - 13) / 2), textColor);
					if (w >= 28) {
						Controls.slider(ctx, x + 8, y + h - 5, w - 16, 2, (float) sliderValue, new UiState(hot, pressed, false, !widget.active));
					}
				} else {
					NvgCanvas.centeredText(ctx, client.textRenderer, label, x + w / 2, y + (h - 9) / 2, textColor);
				}
			} finally {
				matrices.popMatrix();
			}
		});
	}
}
