package dev.unique.gui.hud;

import dev.unique.gui.Palette;
import dev.unique.module.impl.misc.InterfaceOptions;
import dev.unique.render.NvgCanvas;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;

public final class ItemWidgets {
	private static final int GLASS = 0x14FFFFFF, SLOT = 0x1CFFFFFF, GREEN = 0xFF6CC04A;
	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private ItemWidgets() {}

	public static void inventory(DrawContext ctx, MinecraftClient client, int right, int bottom) {
		inventory(ctx, client, right, bottom, 1f, InterfaceOptions.hudBlurRadius(), InterfaceOptions.hudGlassTint());
	}

	public static void inventory(DrawContext ctx, MinecraftClient client, int right, int bottom, float widgetScale, float blur, int tint) {
		var matrices = ctx.getMatrices();
		matrices.pushMatrix();
		try {
			float scale = HudGeometry.INVENTORY_SCALE * (1.3f / 0.9f) * widgetScale;
			matrices.translate(right - HudGeometry.INVENTORY_WIDTH * scale, bottom - HudGeometry.INVENTORY_HEIGHT * scale).scale(scale);
			NvgCanvas.glass(ctx, 0, 0, HudGeometry.INVENTORY_WIDTH, HudGeometry.INVENTORY_HEIGHT, 8, blur, tint);
			for (int i = 0; i < HudGeometry.COLUMNS * HudGeometry.ROWS; i++) {
				int x = HudGeometry.INSET + i % HudGeometry.COLUMNS * (HudGeometry.SLOT + HudGeometry.GAP);
				int y = HudGeometry.INSET + i / HudGeometry.COLUMNS * (HudGeometry.SLOT + HudGeometry.GAP);
				// The player inventory stores the hotbar at 0–8 and the 27 carried slots at 9–35.
				slot(ctx, client, client.player.getInventory().getStack(i + 9), x, y, false, 1);
			}
		} finally {
			matrices.popMatrix();
		}
	}

	public static void equipment(DrawContext ctx, MinecraftClient client, int x, int bottom, double pulse, boolean held, boolean armor) {
		equipment(ctx, client, x, bottom, pulse, held, armor, 1f, InterfaceOptions.hudBlurRadius(), InterfaceOptions.hudGlassTint());
	}

	public static void equipment(DrawContext ctx, MinecraftClient client, int x, int bottom, double pulse, boolean held, boolean armor, float widgetScale, float blur, int tint) {
		var matrices = ctx.getMatrices();
		matrices.pushMatrix();
		try {
			matrices.translate(x, bottom).scale(widgetScale).translate(-x, -bottom);
			if (armor) {
				NvgCanvas.glass(ctx, x, bottom - 22, 79, 22, 6, blur, tint);
				for (int i = 0; i < ARMOR.length; i++) {
					ItemStack stack = client.player.getEquippedStack(ARMOR[i]);
					slot(ctx, client, stack, x + 3 + i * 19, bottom - 19, true, pulse);
				}
			}
			ItemStack stack = client.player.getMainHandStack();
			if (!held || stack.isEmpty()) return;
			int y = bottom - (armor ? 54 : 26);
			String name = NvgCanvas.trim(stack.getName().getString(), 115);
			boolean durable = stack.isDamageable() && stack.getMaxDamage() > 0;
			int width = 32 + Math.max(durable ? 65 : 0, NvgCanvas.width(name));
			NvgCanvas.glass(ctx, x, y, width, 25, 9, blur, tint);
			slot(ctx, client, stack, x + 4, y + 4, false, 1);
			NvgCanvas.text(ctx, client.textRenderer, name, x + 26, y + (durable ? 4 : 8), Palette.QUARTZ, false);
			if (durable) bar(ctx, stack, x + 26, y + 16, width - 32, 2);
		} finally {
			matrices.popMatrix();
		}
	}

	private static void slot(DrawContext ctx, MinecraftClient client, ItemStack stack, int x, int y, boolean armor, double pulse) {
		boolean durable = !stack.isEmpty() && stack.isDamageable() && stack.getMaxDamage() > 0;
		boolean low = armor && durable && HudGeometry.durability(stack.getDamage(), stack.getMaxDamage()) < .1f;
		if (low) NvgCanvas.panel(ctx, x, y, 16, 16, 4, ((int) Math.round(220 * pulse) << 24) | (Palette.BLOOD & 0xFFFFFF));
		NvgCanvas.panel(ctx, x + (low ? 1 : 0), y + (low ? 1 : 0), low ? 14 : 16, low ? 14 : 16, 3, low ? 0xEF211C2C : SLOT);
		if (stack.isEmpty()) return;
		var matrices = ctx.getMatrices();
		matrices.pushMatrix();
		try {
			matrices.translate(x + 3, y + 2).scale(.625f);
			ctx.drawItem(stack, 0, 0);
		} finally {
			matrices.popMatrix();
		}
		if (durable) bar(ctx, stack, x + 3, y + 13, 10, 1);
		if (stack.getCount() > 1) {
			String count = Integer.toString(stack.getCount());
			matrices.pushMatrix();
			try {
				matrices.translate(x + 15, y + (durable ? 7 : 9)).scale(.75f);
				ctx.drawTextWithShadow(client.textRenderer, count, -client.textRenderer.getWidth(count), 0, 0xFFFFFFFF);
			} finally {
				matrices.popMatrix();
			}
		}
	}

	private static void bar(DrawContext ctx, ItemStack stack, int x, int y, int width, int height) {
		float fraction = HudGeometry.durability(stack.getDamage(), stack.getMaxDamage());
		ctx.fill(x, y, x + width, y + height, 0xA0000000);
		int filled = Math.round(fraction * width);
		if (filled > 0) ctx.fill(x, y, x + filled, y + height, fraction < .1f ? Palette.BLOOD : GREEN);
	}
}
