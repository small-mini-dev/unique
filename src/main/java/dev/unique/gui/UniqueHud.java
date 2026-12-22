package dev.unique.gui;

import dev.unique.config.Checkpoints;
import dev.unique.gui.component.icons.CategoryIcon;
import dev.unique.gui.hud.EffectWidgets;
import dev.unique.gui.hud.HudGeometry;
import dev.unique.gui.hud.ItemWidgets;
import dev.unique.gui.hud.TargetHudWidget;
import dev.unique.module.Module;
import dev.unique.module.ModuleManager;
import dev.unique.module.impl.hud.Compass;
import dev.unique.module.impl.hud.Coordinates;
import dev.unique.module.impl.hud.EffectsHud;
import dev.unique.module.impl.hud.EquipmentHud;
import dev.unique.module.impl.hud.InventoryHud;
import dev.unique.module.impl.hud.ModuleList;
import dev.unique.module.impl.hud.TargetHud;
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
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

public final class UniqueHud {
	private static final int EDGE = 12;
	private static final int DIM = 0xB4F4F1F6, GREEN = 0xFF6CC04A;
	private static final String[] HEADINGS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
	private static final EffectWidgets EFFECTS = new EffectWidgets();
	private static final Map<Module, Long> MODULE_APPEARED = new HashMap<>();
	private static long sessionStarted;
	private static ClientWorld sessionWorld;
	private static ClientPlayerEntity effectsPlayer;

	private UniqueHud() {}
	public static long sessionSeconds() { return sessionStarted == 0 ? 0 : Math.max(0, (System.nanoTime() - sessionStarted) / 1_000_000_000L); }

	public static void tick(MinecraftClient client) {
		TargetHud targetHud = ModuleManager.get(TargetHud.class);
		TargetHudWidget.tick(client, targetHud != null && targetHud.isEnabled());
		if (client.world != sessionWorld) {
			if (sessionWorld == null && client.world != null) sessionStarted = System.nanoTime();
			if (client.world == null) sessionStarted = 0;
			sessionWorld = client.world;
			EFFECTS.clear();
			MODULE_APPEARED.clear();
		}
		boolean inWorld = client.world != null && client.player != null && client.player.isAlive() && !client.options.hudHidden;
		EffectsHud effects = ModuleManager.get(EffectsHud.class);
		boolean showEffects = inWorld && effects != null && effects.isEnabled();
		if (effectsPlayer != client.player || !showEffects) {
			EFFECTS.clear();
			effectsPlayer = inWorld ? client.player : null;
		}
		if (showEffects) EFFECTS.tick(client);
	}

	public static void render(DrawContext ctx, MinecraftClient client) {
		if (client.player == null || client.world == null || !client.player.isAlive() || client.options.hudHidden
			|| (client.currentScreen != null && !(client.currentScreen instanceof OverlayScreen))) return;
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
			if (watermark != null && watermark.isEnabled()) {
				float wScale = watermark.scale.asFloat();
				matrices.pushMatrix();
				matrices.translate(w - EDGE, nextY).scale(wScale).translate(-(w - EDGE), -nextY);
				watermark(ctx, client, w, nextY, watermark, now);
				matrices.popMatrix();
				nextY += Math.round(24 * wScale);
			}
			ModuleList moduleList = ModuleManager.get(ModuleList.class);
			if (moduleList != null && moduleList.isEnabled()) {
				float mlScale = moduleList.scale.asFloat();
				matrices.pushMatrix();
				matrices.translate(w - EDGE, nextY).scale(mlScale).translate(-(w - EDGE), -nextY);
				modules(ctx, client, w, h, nextY, moduleList, now, motion);
				matrices.popMatrix();
			}
			else MODULE_APPEARED.clear();
			TargetHud targetHud = ModuleManager.get(TargetHud.class);
			if (targetHud != null && targetHud.isEnabled()) TargetHudWidget.draw(ctx, client, w, h, motion);
			Coordinates coords = ModuleManager.get(Coordinates.class);
			Compass compassMod = ModuleManager.get(Compass.class);
			InventoryHud inv = ModuleManager.get(InventoryHud.class);
			EquipmentHud equip = ModuleManager.get(EquipmentHud.class);
			EffectsHud effects = ModuleManager.get(EffectsHud.class);
			int y = EDGE;
			if (coords != null && coords.isEnabled()) {
				float cScale = coords.scale.asFloat();
				matrices.pushMatrix();
				matrices.translate(EDGE, y).scale(cScale).translate(-EDGE, -y);
				worldCard(ctx, client, EDGE, y, coords);
				matrices.popMatrix();
				y += Math.round(54 * cScale);
			}
			Checkpoints.Point point = Checkpoints.tracked(client);
			if (effects != null && effects.isEnabled()) {
				float eScale = effects.scale.asFloat();
				matrices.pushMatrix();
				matrices.translate(EDGE, y).scale(eScale).translate(-EDGE, -y);
				EFFECTS.draw(ctx, client, EDGE, y, pulse);
				matrices.popMatrix();
			}
			if (compassMod != null && compassMod.isEnabled()) {
				float compScale = compassMod.scale.asFloat();
				int compassX = w / 2 - 100;
				Checkpoints.Point cp = compassMod.waypoints.on() ? point : null;
				matrices.pushMatrix();
				matrices.translate(w / 2f, 10).scale(compScale).translate(-w / 2f, -10);
				compass(ctx, client, compassX, 10, 200, cp, false, compassMod.blurRadius(), compassMod.glassTint());
				if (cp != null) {
					int marker = waypointX(client, compassX, 200, cp);
					String label = NvgCanvas.trim(cp.name(), 100) + " · " + cp.distance(client) + " m";
					int inset = NvgCanvas.width(label) / 2;
					int labelX = Math.clamp(marker, compassX + inset, compassX + 200 - inset);
					NvgCanvas.centeredText(ctx, client.textRenderer, label, labelX, 35, cp.color());
				}
				matrices.popMatrix();
				if (cp != null && cp.distance(client) <= 200) {
					renderWorldWaypoint(ctx, client, w, h, cp, compassMod.blurRadius(), compassMod.glassTint());
				}
			}
			if (inv != null && inv.isEnabled()) ItemWidgets.inventory(ctx, client, w - EDGE, h - EDGE, inv.scale.asFloat(), inv.blurRadius(), inv.glassTint());
			if (equip != null && equip.isEnabled()) ItemWidgets.equipment(ctx, client, EDGE, h - EDGE, pulse, equip.heldItem.on(), equip.armor.on(), equip.scale.asFloat(), equip.blurRadius(), equip.glassTint());
		} finally {
			matrices.popMatrix();
			NvgCanvas.end();
		}
	}

	private static void worldCard(DrawContext ctx, MinecraftClient client, int x, int y, Coordinates config) {
		boolean showBiome = config.showBiome.on();
		boolean showDay = config.showDay.on();
		var pos = client.player.getBlockPos();
		String coords = pos.getX() + "  " + pos.getY() + "  " + pos.getZ();
		String biome = showBiome ? client.world.getBiome(pos).getKey()
			.map(key -> Text.translatable(key.getValue().toTranslationKey("biome")).getString()).orElse("-") : "";
		long ticks = client.world.getTimeOfDay();
		int minutes = (int) (Math.floorMod(ticks + 6000, 24000L) * 1440 / 24000);
		String time = showDay ? (Math.floorDiv(ticks, 24000L) + 1) + " · " + twoDigits(minutes / 60) + ":" + twoDigits(minutes % 60) : "";
		biome = NvgCanvas.trim(biome, 115);
		int length = Math.max(NvgCanvas.width(coords), Math.max(NvgCanvas.width(biome), NvgCanvas.width(time)));
		int rows = 1 + (showBiome ? 1 : 0) + (showDay ? 1 : 0);
		NvgCanvas.glass(ctx, x, y, length + 40, 6 + rows * 12, 10, config.blurRadius(), config.glassTint());
		int ly = y + 5;
		line(ctx, client, x, ly, "XYZ", coords);
		if (showBiome) { ly += 12; line(ctx, client, x, ly, "Biome", biome); }
		if (showDay) { ly += 12; line(ctx, client, x, ly, "Day", time); }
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
			+ (serverName.isEmpty() ? 0 : (ping >= 0 ? 11 : 7) + NvgCanvas.width(serverName));
		int x = width - EDGE - length;
		int glass = watermark.glassTint();
		int background = (int) Math.round(watermark.backgroundOpacity() * (glass >>> 24)) << 24 | (glass & 0xFFFFFF);
		NvgCanvas.glass(ctx, x, y, length, 18, 9, watermark.blurRadius(), background);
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
		if (!serverName.isEmpty()) NvgCanvas.text(ctx, client.textRenderer, serverName, at + (ping >= 0 ? 6 : 2), y + 4, DIM, false);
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
			int glass = config.glassTint();
			int maxAlpha = Math.max(0x14, glass >>> 24);
			NvgCanvas.glass(ctx, x, y, len, 14, 7, config.blurRadius(), ((alpha * maxAlpha / 255) << 24) | (glass & 0xFFFFFF));
			NvgCanvas.text(ctx, client.textRenderer, entry.module.name(), x + 6, y + 3, (alpha << 24) | 0xF4F1F6, false);
			NvgCanvas.panel(ctx, x + len - 8, y + 5, 4, 4, 2, (alpha << 24) | (Palette.LAVA & 0xFFFFFF));
			y += 16;
		}
	}

	private static void renderWorldWaypoint(DrawContext ctx, MinecraftClient client, int w, int h, Checkpoints.Point point, float blur, int tint) {
		var camera = client.gameRenderer.getCamera();
		Vec3d origin = camera.getCameraPos();
		Vec3d target = new Vec3d(point.x() + 0.5, point.y() + 1.5, point.z() + 0.5);
		Vector3f forward = new Vector3f(0, 0, -1).rotate(camera.getRotation());
		Vec3d rel = target.subtract(origin);
		if (rel.x * forward.x + rel.y * forward.y + rel.z * forward.z <= 0.1) return;
		Vec3d projected = client.gameRenderer.project(target);
		if (!Double.isFinite(projected.x) || !Double.isFinite(projected.y) || !Double.isFinite(projected.z)
			|| projected.z < -1 || projected.z > 1) return;
		float sx = (float) ((projected.x + 1) * w / 2.0);
		float sy = (float) ((1 - projected.y) * h / 2.0);
		int dist = point.distance(client);
		float markerScale = Math.clamp(1.15f - (float) (dist / 200.0) * 0.70f, 0.45f, 1.15f);
		String text = NvgCanvas.trim(point.name(), 90) + " · " + dist + " m";
		int pw = NvgCanvas.width(text) + 22;
		int ph = 16;
		int px = -pw / 2, py = -ph / 2;
		var matrices = ctx.getMatrices();
		matrices.pushMatrix();
		try {
			matrices.translate(sx, sy).scale(markerScale);
			NvgCanvas.glass(ctx, px, py, pw, ph, 8, blur, tint);
			CategoryIcon.CHECKPOINTS.draw(ctx, px + 5, py + 3, 10, point.color());
			NvgCanvas.text(ctx, client.textRenderer, text, px + 17, py + 4, point.color(), false);
		} finally {
			matrices.popMatrix();
		}
	}

	static void compass(DrawContext ctx, MinecraftClient client, int x, int y, int w, Checkpoints.Point point) {
		compass(ctx, client, x, y, w, point, false, InterfaceOptions.hudBlurRadius(), InterfaceOptions.hudGlassTint());
	}

	static void compassPreview(DrawContext ctx, MinecraftClient client, int x, int y, int w, Checkpoints.Point point) {
		compass(ctx, client, x, y, w, point, true, 0, 0);
	}

	private static void compass(DrawContext ctx, MinecraftClient client, int x, int y, int w, Checkpoints.Point point, boolean preview, float blur, int tint) {
		if (w < 38 || client.player == null) return;
		if (preview) NvgCanvas.panel(ctx, x, y, w, 18, 9, 0x28FFFFFF);
		else NvgCanvas.glass(ctx, x, y, w, 18, 9, blur, tint);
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
			NvgCanvas.panel(ctx, px - 2, y + 2, 4, 4, 2, point.color());
		}
	}

	private static int waypointX(MinecraftClient client, int x, int w, Checkpoints.Point point) {
		double east = point.x() + .5 - client.player.getX(), south = point.z() + .5 - client.player.getZ();
		double bearing = east == 0 && south == 0 ? client.player.getYaw() : HudGeometry.bearing(east, south);
		int dx = (int) Math.round(HudGeometry.relative(bearing, client.player.getYaw()) * w / 180);
		return x + w / 2 + Math.clamp(dx, -w / 2 + 5, w / 2 - 5);
	}
}
