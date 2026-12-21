package dev.unique.gui.hud;

import dev.unique.gui.Palette;
import dev.unique.render.NvgCanvas;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;

public final class EffectWidgets {
	private static final int LIMIT = 7, SEGMENTS = 24;
	private record Peak(int last, int max) {}
	private final Map<RegistryEntry<StatusEffect>, Peak> durations = new HashMap<>();

	public void clear() {
		durations.clear();
	}

	public void tick(MinecraftClient client) {
		durations.keySet().removeIf(type -> !client.player.hasStatusEffect(type));
		for (var effect : client.player.getStatusEffects()) {
			int ticks = effect.getDuration();
			var type = effect.getEffectType();
			Peak previous = durations.get(type);
			int max = previous == null || ticks > previous.last || previous.last < 0 ? ticks : previous.max;
			durations.put(type, new Peak(ticks, Math.max(1, max)));
		}
	}

	public void draw(DrawContext ctx, MinecraftClient client, int x, int y, double pulse) {
		int shown = 0;
		for (var effect : client.player.getStatusEffects()) {
			if (!effect.shouldShowIcon()) continue;
			if (shown >= LIMIT) break;
			drawEffect(ctx, client, effect, x + shown * 26, y, pulse);
			shown++;
		}
	}

	private void drawEffect(DrawContext ctx, MinecraftClient client, StatusEffectInstance effect, int x, int y, double pulse) {
		var type = effect.getEffectType();
		int ticks = effect.getDuration();
		Peak peak = durations.get(type);
		int lit = ticks < 0 || peak == null ? SEGMENTS : (int) Math.ceil(SEGMENTS * Math.clamp(ticks / (float) peak.max, 0, 1));
		int alpha = (int) Math.round((ticks >= 0 && ticks <= 200 ? pulse : 1) * 255);
		int color = (alpha << 24) | (type.value().getColor() & 0xFFFFFF);
		NvgCanvas.panel(ctx, x + 1, y + 1, 20, 20, 10, 0xB0140E1A);
		for (int i = 0; i < SEGMENTS; i++) {
			double angle = i * Math.TAU / SEGMENTS;
			int dx = (int) Math.round(Math.sin(angle) * 10), dy = (int) Math.round(-Math.cos(angle) * 10);
			NvgCanvas.panel(ctx, x + 10 + dx, y + 10 + dy, 2, 2, 1, i < lit ? color : 0x33FFFFFF);
		}
		type.getKey().ifPresent(key -> {
			Identifier id = key.getValue();
			ctx.drawGuiTexture(RenderPipelines.GUI_TEXTURED, Identifier.of(id.getNamespace(), "mob_effect/" + id.getPath()), x + 6, y + 6, 10, 10);
		});
		int seconds = Math.max(0, (int) ((ticks + 19L) / 20));
		int remainder = seconds % 60;
		String time = ticks < 0 ? "∞" : seconds / 60 + ":" + (remainder < 10 ? "0" : "") + remainder;
		NvgCanvas.centeredText(ctx, client.textRenderer, time, x + 11, y + 31, Palette.QUARTZ);
	}
}
