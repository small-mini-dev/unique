package dev.unique.gui.component;

import dev.unique.gui.Palette;
import dev.unique.module.impl.misc.InterfaceOptions;
import dev.unique.render.NvgCanvas;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.client.gui.widget.SliderWidget;

public final class CleanVanillaWidgets {
	private static final Map<ClickableWidget, ButtonMotion> MOTIONS = new WeakHashMap<>();

	private CleanVanillaWidgets() {}

	public static void renderButton(PressableWidget widget, DrawContext ctx) {
		render(widget, ctx, -1);
	}

	public static void renderSlider(SliderWidget widget, DrawContext ctx, double value) {
		render(widget, ctx, Math.clamp(value, 0, 1));
	}

	private static void render(ClickableWidget widget, DrawContext ctx, double sliderValue) {
		var client = MinecraftClient.getInstance();
		int x = widget.getX(), y = widget.getY(), w = widget.getWidth(), h = widget.getHeight();
		if (w <= 0 || h <= 0) return;
		boolean hot = widget.active && widget.isHovered();
		boolean focus = widget.active && widget.isFocused() && client.getNavigationType().isKeyboard();
		UiState state = new UiState(hot, false, focus, !widget.active);
		float scale = MOTIONS.computeIfAbsent(widget, unused -> new ButtonMotion())
			.update(state, InterfaceOptions.reducedMotion(), System.nanoTime());
		int r = Math.min(8, Math.max(3, h / 3));
		int tint = !widget.active ? 0x2614121C : hot ? 0x681A1622 : 0x4216131E;
		int textColor = !widget.active ? 0x66F4F1F6 : hot || focus ? 0xFFF4F1F6 : 0xC8F4F1F6;

		boolean ownFrame = !NvgCanvas.isActive();
		if (ownFrame) NvgCanvas.begin(ctx);
		var matrices = ctx.getMatrices();
		matrices.pushMatrix();
		try {
			float cx = x + w / 2f, cy = y + h / 2f;
			matrices.translate(cx, cy).scale(scale).translate(-cx, -cy);
			NvgCanvas.glass(ctx, x, y, w, h, r, 10f, tint, .45f);
			if (focus) NvgCanvas.roundedOutline(ctx, x - 1, y - 1, w + 2, h + 2, r + 1, 1, Palette.LAVA);
			String label = NvgCanvas.trim(widget.getMessage().getString(), Math.max(12, w - 12));
			if (sliderValue >= 0) {
				NvgCanvas.centeredText(ctx, client.textRenderer, label, x + w / 2, y + Math.max(2, (h - 13) / 2), textColor);
				if (w >= 28) {
					Controls.slider(ctx, x + 8, y + h - 5, w - 16, 2, (float) sliderValue, new UiState(hot, hot, false, !widget.active));
				}
			} else {
				NvgCanvas.centeredText(ctx, client.textRenderer, label, x + w / 2, y + (h - 9) / 2, textColor);
			}
		} finally {
			matrices.popMatrix();
			if (ownFrame) NvgCanvas.end();
		}
	}
}
