package dev.unique.gui;

import dev.unique.render.NvgCanvas;

import dev.unique.config.Checkpoints;
import dev.unique.module.Module;
import dev.unique.module.ModuleManager;
import dev.unique.module.impl.hud.HudWidgets;
import dev.unique.module.impl.hud.ModuleList;
import dev.unique.module.impl.hud.Watermark;
import java.util.Arrays;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.ChunkStatus;

public final class UniqueHud {
	private static final int GRID = 20, SAMPLE_STEP = 3, CELL = 3, MAP_SIZE = 70;
	private static final int[] TERRAIN = new int[GRID * GRID];
	private static ClientWorld sampledWorld;
	private static int centerX, centerZ;
	private static int ticks;
	private static long sessionStarted;

	private UniqueHud() {}

	public static void tick(MinecraftClient client) {
		HudWidgets widgets = ModuleManager.get(HudWidgets.class);
		if (client.world != sampledWorld) {
			if (sampledWorld == null) sessionStarted = System.nanoTime();
			sampledWorld = client.world;
			Arrays.fill(TERRAIN, 0);
			ticks = 0;
		}
		if (client.world == null || client.player == null || widgets == null || !widgets.isEnabled() || !widgets.minimap.on()) return;
		if (ticks++ % 10 != 0) return;
		var pos = client.player.getBlockPos();
		centerX = pos.getX();
		centerZ = pos.getZ();
		var block = new BlockPos.Mutable();
		for (int z = 0; z < GRID; z++) {
			for (int x = 0; x < GRID; x++) {
				int index = z * GRID + x;
				TERRAIN[index] = 0;
				double tx = x + .5 - GRID / 2.0, tz = z + .5 - GRID / 2.0;
				if (tx * tx + tz * tz > 77) continue;
				int wx = centerX + (x - GRID / 2) * SAMPLE_STEP;
				int wz = centerZ + (z - GRID / 2) * SAMPLE_STEP;
				var chunk = client.world.getChunkManager().getChunk(wx >> 4, wz >> 4, ChunkStatus.FULL, false);
				if (chunk == null) continue;
				int wy = chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE, wx & 15, wz & 15);
				if (wy < client.world.getBottomY()) continue;
				block.set(wx, wy, wz);
				int color = chunk.getBlockState(block).getMapColor(client.world, block).color;
				if (color != 0) TERRAIN[index] = 0x49FFFFFF & (0xFF000000 | color);
			}
		}
	}

	public static void render(DrawContext ctx, MinecraftClient client) {
		if (client.player == null || client.world == null || client.options.hudHidden || client.currentScreen != null) return;
		NvgCanvas.begin(ctx);
		try {
			int w = client.getWindow().getScaledWidth(), h = client.getWindow().getScaledHeight();
			Watermark watermark = ModuleManager.get(Watermark.class);
			int nextY = 7;
			if (watermark != null && watermark.isEnabled()) nextY = watermark(ctx, client, w, nextY, watermark);
			ModuleList moduleList = ModuleManager.get(ModuleList.class);
			if (moduleList != null && moduleList.isEnabled()) {
				for (Module module : ModuleManager.all()) {
					if (!module.isEnabled() || module.hiddenInList()) continue;
					int length = NvgCanvas.width(module.name());
					if (nextY > h / 3) break;
					Glass.panel(ctx, w - length - 17, nextY, length + 10, 13, 5, Glass.RAISED);
					NvgCanvas.text(ctx, client.textRenderer, module.name(), w - length - 12, nextY + 2, Glass.TEXT, false);
					nextY += 15;
				}
			}
			HudWidgets widgets = ModuleManager.get(HudWidgets.class);
			if (widgets == null || !widgets.isEnabled()) return;
			int y = 7;
			if (widgets.coordinates.on()) {
				var pos = client.player.getBlockPos();
				String text = "XYZ  " + pos.getX() + "  " + pos.getY() + "  " + pos.getZ();
				int length = NvgCanvas.width(text);
				Glass.panel(ctx, 7, y, length + 12, 16, 5, Glass.RAISED);
				NvgCanvas.text(ctx, client.textRenderer, text, 13, y + 4, Glass.TEXT, false);
				y += 21;
			}
			var point = Checkpoints.tracked(client);
			if (widgets.minimap.on()) {
				minimap(ctx, client, 7, y, point);
				y += MAP_SIZE + 5;
			}
			if (widgets.effects.on()) {
				int row = y;
				for (var effect : client.player.getStatusEffects()) {
					if (row + 13 > h - 54) break;
					String name = Text.translatable(effect.getTranslationKey()).getString();
					int seconds = Math.max(0, effect.getDuration() / 20);
					String time = effect.getDuration() < 0 ? "" : " " + seconds / 60 + ":" + String.format(java.util.Locale.ROOT, "%02d", seconds % 60);
					Glass.panel(ctx, 7, row, NvgCanvas.width(name + time) + 10, 12, 4, Glass.RAISED);
					NvgCanvas.text(ctx, client.textRenderer, name + time, 12, row + 2, Glass.TEXT, false);
					row += 14;
				}
			}
			if (widgets.compass.on() && w >= 390) compass(ctx, client, w / 2 - 54, 7, 108, point);
			if (widgets.inventory.on()) inventory(ctx, client, w - 84, h - 34);
			if (widgets.equipment.on()) equipment(ctx, client, 7, h - 27);
		} finally {
			NvgCanvas.end();
		}
	}

	private static int watermark(DrawContext ctx, MinecraftClient client, int width, int y, Watermark watermark) {
		var handler = client.getNetworkHandler();
		var player = handler == null ? null : handler.getPlayerListEntry(client.player.getUuid());
		String text = "unique";
		if (watermark.showPerformance()) {
			text += "  " + client.getCurrentFps() + " fps";
			if (player != null && client.getCurrentServerEntry() != null) text += "   " + player.getLatency() + " ms";
		}
		if (watermark.showSessionTime() && sessionStarted != 0) {
			long seconds = Math.max(0, (System.nanoTime() - sessionStarted) / 1_000_000_000L);
			text += String.format(java.util.Locale.ROOT, "   %d:%02d", seconds / 60, seconds % 60);
		}
		int length = NvgCanvas.width(text);
		int x = width - length - 26;
		int background = (int) Math.round(watermark.backgroundOpacity() * 200) << 24 | 0x241C30;
		Glass.panel(ctx, x, y, length + 19, 16, 7, background);
		Glass.logo(ctx, client, x + 3, y + 3, 10);
		NvgCanvas.text(ctx, client.textRenderer, text, x + 15, y + 4, Glass.TEXT, false);
		float fraction = switch (watermark.seamMode()) {
			case "Attack cooldown" -> client.player.getAttackCooldownProgress(0);
			case "Session hour" -> sessionStarted == 0 ? 0
				: (System.nanoTime() - sessionStarted) % 3_600_000_000_000L / 3_600_000_000_000f;
			default -> 0;
		};
		if (fraction > 0) NvgCanvas.fill(ctx, x + 7, y + 15, x + 7 + Math.round((length + 5) * fraction), y + 16, Palette.LAVA);
		return y + 19;
	}

	private static void minimap(DrawContext ctx, MinecraftClient client, int x, int y, Checkpoints.Point point) {
		Glass.panel(ctx, x, y, MAP_SIZE, MAP_SIZE, MAP_SIZE / 2, 0x33FFFFFF);
		Glass.panel(ctx, x + 1, y + 1, MAP_SIZE - 2, MAP_SIZE - 2, MAP_SIZE / 2 - 1, 0x30191423);
		int inner = (MAP_SIZE - GRID * CELL) / 2;
		for (int z = 0; z < GRID; z++) {
			for (int col = 0; col < GRID; col++) {
				int color = TERRAIN[z * GRID + col];
				if (color == 0) continue;
				int px = x + inner + col * CELL, py = y + inner + z * CELL;
				NvgCanvas.fill(ctx, px, py, px + CELL, py + CELL, color);
			}
		}
		int cx = x + MAP_SIZE / 2, cy = y + MAP_SIZE / 2;
		NvgCanvas.centeredText(ctx, client.textRenderer, "N", cx, y + 4, Glass.TEXT);
		NvgCanvas.centeredText(ctx, client.textRenderer, "S", cx, y + MAP_SIZE - 11, Glass.DIM);
		NvgCanvas.centeredText(ctx, client.textRenderer, "W", x + 7, cy - 4, Glass.DIM);
		NvgCanvas.centeredText(ctx, client.textRenderer, "E", x + MAP_SIZE - 7, cy - 4, Glass.DIM);
		if (point != null) {
			double dx = (point.x() - centerX) * (double) CELL / SAMPLE_STEP;
			double dz = (point.z() - centerZ) * (double) CELL / SAMPLE_STEP;
			double scale = Math.max(1, Math.hypot(dx, dz) / 24);
			int px = cx + (int) Math.round(dx / scale), py = cy + (int) Math.round(dz / scale);
			Glass.panel(ctx, px - 2, py - 2, 4, 4, 2, Palette.SOUL);
		}
		var matrices = ctx.getMatrices();
		matrices.pushMatrix();
		matrices.translate(cx, cy).rotate((float) Math.toRadians(client.player.getYaw() + 180));
		for (int i = 0; i < 4; i++) NvgCanvas.fill(ctx, -i / 2, i - 4, i / 2 + 1, i - 3, Glass.TEXT);
		NvgCanvas.fill(ctx, -2, 0, 3, 2, Glass.TEXT);
		matrices.popMatrix();
	}

	static void compass(DrawContext ctx, MinecraftClient client, int x, int y, int w, Checkpoints.Point point) {
		if (w < 38 || client.player == null) return;
		Glass.panel(ctx, x, y, w, 18, 8, Glass.RAISED);
		float yaw = client.player.getYaw();
		String[] headings = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
		int center = Math.round(yaw / 45);
		for (int i = -1; i <= 1; i++) {
			String heading = headings[Math.floorMod(center + i, headings.length)];
			NvgCanvas.centeredText(ctx, client.textRenderer, heading, x + w / 2 + i * w / 4, y + 5, i == 0 ? Glass.TEXT : Glass.DIM);
		}
		if (point != null) {
			double dx = point.x() + .5 - client.player.getX(), dz = point.z() + .5 - client.player.getZ();
			float bearing = (float) Math.toDegrees(Math.atan2(-dx, dz));
			float relative = Math.clamp(MathHelper.wrapDegrees(bearing - yaw) / 90, -1, 1);
			int px = x + w / 2 + Math.round(relative * (w / 2 - 4));
			NvgCanvas.fill(ctx, px - 1, y + 2, px + 2, y + 4, Palette.SOUL);
		}
	}

	private static void inventory(DrawContext ctx, MinecraftClient client, int x, int y) {
		Glass.panel(ctx, x, y, 77, 27, 5, Glass.RAISED);
		for (int i = 0; i < 27; i++) {
			int px = x + 3 + i % 9 * 8, py = y + 2 + i / 9 * 8;
			Glass.panel(ctx, px, py, 7, 7, 2, Glass.SURFACE);
			ItemStack stack = client.player.getInventory().getStack(i + 9);
			item(ctx, client, stack, px, py, .41f);
		}
	}

	private static void equipment(DrawContext ctx, MinecraftClient client, int x, int y) {
		EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		Glass.panel(ctx, x, y, 70, 20, 5, Glass.RAISED);
		for (int i = 0; i < slots.length; i++) {
			ItemStack stack = client.player.getEquippedStack(slots[i]);
			int px = x + 3 + i * 13;
			item(ctx, client, stack, px, y + 2, .75f);
			if (stack.isDamageable() && stack.getMaxDamage() > 0) {
				float remaining = 1 - stack.getDamage() / (float) stack.getMaxDamage();
				NvgCanvas.fill(ctx, px, y + 16, px + Math.round(11 * remaining), y + 17, remaining < .1f ? Palette.BLOOD : Palette.SOUL);
			}
		}
		item(ctx, client, client.player.getMainHandStack(), x + 55, y + 3, .70f);
	}

	private static void item(DrawContext ctx, MinecraftClient client, ItemStack stack, int x, int y, float scale) {
		if (stack.isEmpty()) return;
		var matrices = ctx.getMatrices();
		matrices.pushMatrix();
		matrices.translate(x, y).scale(scale);
		ctx.drawItem(stack, 0, 0);
		ctx.drawStackOverlay(client.textRenderer, stack, 0, 0);
		matrices.popMatrix();
	}
}
