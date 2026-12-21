package dev.unique.gui;

import dev.unique.config.Checkpoints;
import dev.unique.gui.hud.EffectWidgets;
import dev.unique.gui.hud.HudGeometry;
import dev.unique.gui.hud.ItemWidgets;
import dev.unique.gui.hud.SurfaceMap;
import dev.unique.module.Module;
import dev.unique.module.ModuleManager;
import dev.unique.module.impl.hud.HudWidgets;
import dev.unique.module.impl.hud.ModuleList;
import dev.unique.module.impl.hud.Watermark;
import dev.unique.module.impl.misc.InterfaceOptions;
import dev.unique.render.NvgCanvas;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.text.Text;

public final class UniqueHud {
	private static final int EDGE = 12, GLASS = 0x60211C2C, MAP_SIZE = 64;
	private static final int DIM = 0xB4F4F1F6, GREEN = 0xFF6CC04A;
	private static final String[] HEADINGS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
	private static final SurfaceMap MAP = new SurfaceMap();
	private static final EffectWidgets EFFECTS = new EffectWidgets();
	private static final Map<Module, Long> MODULE_APPEARED = new HashMap<>();
	private static long sessionStarted;
	private static ClientWorld sessionWorld;
	private static ClientPlayerEntity effectsPlayer;

	private UniqueHud() {}
    public static long sessionSeconds() { return sessionStarted == 0 ? 0 : Math.max(0,(System.nanoTime()-sessionStarted)/1_000_000_000L); }

	public static void tick(MinecraftClient client) {
		if (client.world != sessionWorld) {
			if (sessionWorld == null && client.world != null) sessionStarted = System.nanoTime();
			if (client.world == null) sessionStarted = 0;
			sessionWorld = client.world;
			EFFECTS.clear();
			MODULE_APPEARED.clear();
		}
		HudWidgets widgets = ModuleManager.get(HudWidgets.class);
		boolean visible = client.world != null && client.player != null && client.player.isAlive()
			&& !client.options.hudHidden && widgets != null && widgets.isEnabled();
		if (visible && widgets.minimap.on()) MAP.tick(client.world, client.player);
		else MAP.clear();
		if (effectsPlayer != client.player || !visible || !widgets.effects.on()) {
			EFFECTS.clear();
			effectsPlayer = visible ? client.player : null;
		}
		if (visible && widgets.effects.on()) EFFECTS.tick(client);
	}

	public static void render(DrawContext ctx, MinecraftClient client) {
		if (client.player == null || client.world == null || !client.player.isAlive() || client.options.hudHidden || client.currentScreen != null) return;
		int actualW = client.getWindow().getScaledWidth(), actualH = client.getWindow().getScaledHeight();
		float scale = HudGeometry.viewportScale(actualW, actualH);
		if (scale <= 0) return;
		int w = (int) (actualW / scale), h = (int) (actualH / scale);
		long now = System.nanoTime();
		boolean motion = !InterfaceOptions.reducedMotion();
		double pulse = motion ? .80 + .20 * Math.cos((now % 1_200_000_000L) / 1_200_000_000.0 * Math.TAU) : 1;
		var matrices = ctx.getMatrices();
		NvgCanvas.begin(ctx);
		matrices.pushMatrix();
		try {
			matrices.scale(scale);
			Watermark watermark = ModuleManager.get(Watermark.class);
			int nextY = EDGE;
			if (watermark != null && watermark.isEnabled()) nextY = watermark(ctx, client, w, nextY, watermark, now);
			ModuleList moduleList = ModuleManager.get(ModuleList.class);
			if (moduleList != null && moduleList.isEnabled()) modules(ctx, client, w, h, nextY, moduleList, now, motion);
			else MODULE_APPEARED.clear();
			HudWidgets widgets = ModuleManager.get(HudWidgets.class);
			if (widgets == null || !widgets.isEnabled()) return;
			int y = EDGE;
			if (widgets.coordinates.on()) {
				worldCard(ctx, client, EDGE, y);
				y = 66;
			}
			Checkpoints.Point point = Checkpoints.tracked(client);
			if (widgets.minimap.on()) {
				minimap(ctx, client, EDGE, y, point);
				y += MAP_SIZE + 8;
			}
			if (widgets.effects.on()) EFFECTS.draw(ctx, client, EDGE, y, pulse);
			if (widgets.compass.on()) {
				int compassX = w / 2 - 100;
				compass(ctx, client, compassX, 10, 200, point);
				if (point != null) {
					int marker = waypointX(client, compassX, 200, point);
					String label = NvgCanvas.trim(point.name(), 100) + " · " + point.distance(client) + " m";
					int inset = NvgCanvas.width(label) / 2;
					int labelX = Math.clamp(marker, compassX + inset, compassX + 200 - inset);
					NvgCanvas.centeredText(ctx, client.textRenderer, label, labelX, 35, Palette.SOUL);
				}
			}
			if (widgets.inventory.on()) ItemWidgets.inventory(ctx, client, w - EDGE, h - EDGE);
			if (widgets.equipment.on()) ItemWidgets.equipment(ctx, client, EDGE, h - EDGE, pulse, widgets.heldItem.on(), widgets.armor.on());
		} finally {
			matrices.popMatrix();
			NvgCanvas.end();
		}
	}

	private static void worldCard(DrawContext ctx, MinecraftClient client, int x, int y) {
		var pos = client.player.getBlockPos();
		String coords = pos.getX() + "  " + pos.getY() + "  " + pos.getZ();
		String biome = client.world.getBiome(pos).getKey()
			.map(key -> Text.translatable(key.getValue().toTranslationKey("biome")).getString()).orElse("—");
		long ticks = client.world.getTimeOfDay();
		int minutes = (int) (Math.floorMod(ticks + 6000, 24000L) * 1440 / 24000);
		String time = (Math.floorDiv(ticks, 24000L) + 1) + " · " + twoDigits(minutes / 60) + ":" + twoDigits(minutes % 60);
		biome = NvgCanvas.trim(biome, 115);
		int length = Math.max(NvgCanvas.width(coords), Math.max(NvgCanvas.width(biome), NvgCanvas.width(time)));
		NvgCanvas.glass(ctx, x, y, length + 40, 42, 10, 10, GLASS);
		line(ctx, client, x, y + 5, "XYZ", coords);
		line(ctx, client, x, y + 17, "Biome", biome);
		line(ctx, client, x, y + 29, "Day", time);
	}

	private static String twoDigits(long n) { return (n < 10 ? "0" : "") + n; }

	private static void line(DrawContext ctx, MinecraftClient client, int x, int y, String label, String value) {
		NvgCanvas.text(ctx, client.textRenderer, label, x + 7, y, DIM, false);
		NvgCanvas.text(ctx, client.textRenderer, value, x + 34, y, Glass.TEXT, false);
	}

	private static int watermark(DrawContext ctx, MinecraftClient client, int width, int y, Watermark watermark, long now) {
		var handler = client.getNetworkHandler();
		var player = handler == null ? null : handler.getPlayerListEntry(client.player.getUuid());
		var server = client.getCurrentServerEntry();
		var text = new StringBuilder("unique");
		if (watermark.showPerformance()) text.append("   ").append(client.getCurrentFps()).append(" fps");
		int ping = watermark.showPerformance() && player != null && server != null ? player.getLatency() : -1;
		String pingText = ping >= 0 ? ping + " ms" : "";
		String serverName = watermark.showServer() ? server != null ? NvgCanvas.trim(server.address, 73)
			: client.isInSingleplayer() ? "Singleplayer" : "" : "";
		if (watermark.showSessionTime() && sessionStarted != 0) {
			long seconds = Math.max(0, (now - sessionStarted) / 1_000_000_000L);
			text.append("   ").append(seconds / 60).append(':').append(twoDigits(seconds % 60));
		}
		Text label = Text.literal(text.toString()).styled(style -> style.withBold(true));
		int labelWidth = NvgCanvas.width(label);
		int length = 27 + labelWidth + (ping >= 0 ? 17 + NvgCanvas.width(pingText) : 0)
			+ (serverName.isEmpty() ? 0 : 7 + NvgCanvas.width(serverName));
		int x = width - EDGE - length;
		int background = (int) Math.round(watermark.backgroundOpacity() * 96) << 24 | 0x211C2C;
		NvgCanvas.glass(ctx, x, y, length, 18, 9, 10, background);
		NvgCanvas.panel(ctx, x + 2, y + 2, 14, 14, 7, Palette.LAVA);
		Glass.logo(ctx, client, x + 5, y + 5, 8);
		int at = x + 21;
		NvgCanvas.text(ctx, client.textRenderer, label, at, y + 4, Glass.TEXT, false);
		at += labelWidth + 5;
		if (ping >= 0) {
			int level = ping < 75 ? 4 : ping < 150 ? 3 : ping < 300 ? 2 : 1;
			for (int i = 0; i < 4; i++) NvgCanvas.fill(ctx, at + i * 2, y + 13 - i - 2, at + i * 2 + 1, y + 13, i < level ? GREEN : DIM);
			at += 11;
			NvgCanvas.text(ctx, client.textRenderer, pingText, at, y + 4, Glass.TEXT, false);
			at += NvgCanvas.width(pingText);
		}
		if (!serverName.isEmpty()) NvgCanvas.text(ctx, client.textRenderer, serverName, at + 2, y + 4, DIM, false);
		float fraction = switch (watermark.seamMode()) {
			case "Attack cooldown" -> client.player.getAttackCooldownProgress(0);
			case "Session hour" -> sessionStarted == 0 ? 0 : (now - sessionStarted) % 3_600_000_000_000L / 3_600_000_000_000f;
			default -> 0;
		};
		if (fraction > 0) NvgCanvas.fill(ctx, x + 21, y + 15, x + 21 + Math.round((length - 27) * fraction), y + 16, Palette.LAVA);
		return y + 24;
	}

	private record Listed(Module module, int width) {}

	private static void modules(DrawContext ctx, MinecraftClient client, int w, int h, int y, ModuleList config, long now, boolean animate) {
		var entries = new ArrayList<Listed>();
		for (Module module : ModuleManager.all()) {
			if (!module.isEnabled() || module.hiddenInList()) {
				MODULE_APPEARED.remove(module);
				continue;
			}
			entries.add(new Listed(module, NvgCanvas.width(module.name())));
			MODULE_APPEARED.putIfAbsent(module, now);
		}
		Comparator<Listed> alphabetic = Comparator.comparing(entry -> entry.module.name(), String.CASE_INSENSITIVE_ORDER);
		entries.sort(config.sortAlphabetically() ? alphabetic : Comparator.comparingInt(Listed::width).reversed().thenComparing(alphabetic));
		for (Listed entry : entries) {
			if (y > h / 3) break;
			double t = animate ? Math.clamp((now - MODULE_APPEARED.get(entry.module)) / 360_000_000.0, 0, 1) : 1;
			double remaining = (1 - t) * (1 - t) * (1 - t);
			int len = entry.width + 19, x = w - EDGE - len + (int) Math.round(remaining * 6);
			int alpha = (int) Math.round((1 - remaining) * 255);
			NvgCanvas.panel(ctx, x, y, len, 14, 7, ((alpha * 115 / 255) << 24) | 0x140E1A);
			NvgCanvas.text(ctx, client.textRenderer, entry.module.name(), x + 6, y + 3, (alpha << 24) | 0xF4F1F6, false);
			NvgCanvas.panel(ctx, x + len - 8, y + 5, 4, 4, 2, (alpha << 24) | 0xFF8F4A);
			y += 16;
		}
	}

	private static void minimap(DrawContext ctx, MinecraftClient client, int x, int y, Checkpoints.Point point) {
		int cx = x + MAP_SIZE / 2, cy = y + MAP_SIZE / 2;
		NvgCanvas.glass(ctx, x, y, MAP_SIZE, MAP_SIZE, MAP_SIZE / 2, 8, GLASS);
		MAP.draw(ctx, client.world, client.player, cx, cy);
		NvgCanvas.centeredText(ctx, client.textRenderer, "N", cx, y + 3, Glass.TEXT);
		NvgCanvas.centeredText(ctx, client.textRenderer, "S", cx, y + MAP_SIZE - 12, DIM);
		NvgCanvas.centeredText(ctx, client.textRenderer, "W", x + 6, cy - 4, DIM);
		NvgCanvas.centeredText(ctx, client.textRenderer, "E", x + MAP_SIZE - 6, cy - 4, DIM);
		if (point != null) {
			var offset = HudGeometry.limit(point.x() + .5 - client.player.getX(), point.z() + .5 - client.player.getZ(), 22);
			int px = cx + (int) Math.round(offset.x()), py = cy + (int) Math.round(offset.z());
			if (offset.clamped()) NvgCanvas.panel(ctx, px - 3, py - 3, 6, 6, 3, 0x585FE0D8);
			NvgCanvas.panel(ctx, px - 2, py - 2, 4, 4, 2, Palette.SOUL);
		}
		var matrices = ctx.getMatrices();
		matrices.pushMatrix();
		try {
			matrices.translate(cx, cy).rotate((float) Math.toRadians(client.player.getYaw() + 180));
			for (int i = 0; i < 4; i++) NvgCanvas.fill(ctx, -i / 2, i - 4, i / 2 + 1, i - 3, Glass.TEXT);
			NvgCanvas.fill(ctx, -2, 0, 3, 2, Glass.TEXT);
		} finally {
			matrices.popMatrix();
		}
	}

	static void compass(DrawContext ctx, MinecraftClient client, int x, int y, int w, Checkpoints.Point point) {
		compass(ctx, client, x, y, w, point, false);
	}

	static void compassPreview(DrawContext ctx, MinecraftClient client, int x, int y, int w, Checkpoints.Point point) {
		compass(ctx, client, x, y, w, point, true);
	}

	private static void compass(DrawContext ctx, MinecraftClient client, int x, int y, int w, Checkpoints.Point point, boolean preview) {
		if (w < 38 || client.player == null) return;
		if (preview) NvgCanvas.panel(ctx, x, y, w, 18, 9, 0x28FFFFFF);
		else NvgCanvas.glass(ctx, x, y, w, 18, 9, 8, GLASS);
		double yaw = HudGeometry.relative(client.player.getYaw(), 0);
		int center = (int) Math.round(yaw / 45);
		for (int i = -4; i <= 4; i++) {
			int index = center + i;
			double relative = HudGeometry.relative(index * 45, yaw);
			int dx = (int) Math.round(relative * w / 180);
			if (Math.abs(dx) >= w / 2 - 10) continue;
			String heading = HEADINGS[Math.floorMod(index, HEADINGS.length)];
			int alpha = (int) Math.round(225 * (1 - .75 * Math.abs(dx) / (w / 2.0)));
			NvgCanvas.centeredText(ctx, client.textRenderer, heading, x + w / 2 + dx, y + 4, (alpha << 24) | 0xF4F1F6);
		}
		NvgCanvas.fill(ctx, x + w / 2, y + 1, x + w / 2 + 1, y + 4, Glass.TEXT);
		NvgCanvas.fill(ctx, x + w / 2, y + 14, x + w / 2 + 1, y + 17, Glass.TEXT);
		if (point != null) {
			int px = waypointX(client, x, w, point);
			NvgCanvas.panel(ctx, px - 2, y + 2, 4, 4, 2, Palette.SOUL);
		}
	}

	private static int waypointX(MinecraftClient client, int x, int w, Checkpoints.Point point) {
		double east = point.x() + .5 - client.player.getX(), south = point.z() + .5 - client.player.getZ();
		double bearing = east == 0 && south == 0 ? client.player.getYaw() : HudGeometry.bearing(east, south);
		int dx = (int) Math.round(HudGeometry.relative(bearing, client.player.getYaw()) * w / 180);
		return x + w / 2 + Math.clamp(dx, -w / 2 + 5, w / 2 - 5);
	}
}
