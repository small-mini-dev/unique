package dev.unique.gui.hud;

import dev.unique.gui.Palette;
import dev.unique.gui.component.icons.CategoryIcon;
import dev.unique.render.NvgCanvas;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class TargetHudWidget {
    private static final int WIDTH = 156, HEIGHT = 45, GLASS = 0x60211C2C;
    private static final TargetMemory<LivingEntity> RECENT = new TargetMemory<>(4_000_000_000L);
    private static LivingEntity animated;
    private static float shownHealth;
    private static long lastFrame;

    private TargetHudWidget() {}

    public static void track(MinecraftClient client, LivingEntity entity) {
        if (valid(client, entity)) RECENT.remember(client.world, entity, System.nanoTime());
    }

    public static void tick(MinecraftClient client, boolean enabled) {
        if (!enabled || client.player == null || client.world == null || !client.player.isAlive()) {
            clear();
            return;
        }
        if (client.currentScreen == null && client.targetedEntity instanceof LivingEntity entity) track(client, entity);
        LivingEntity current = RECENT.current(client.world, System.nanoTime());
        if (!valid(client, current)) clear();
    }

    private static boolean valid(MinecraftClient client, LivingEntity entity) {
        return entity != null && client.world != null && client.player != null && entity != client.player
            && entity.isAlive() && !entity.isRemoved() && client.world.getEntityById(entity.getId()) == entity
            && client.player.squaredDistanceTo(entity) <= 16 * 16 && client.player.canSee(entity);
    }

    private static void clear() {
        RECENT.clear();
        animated = null;
        lastFrame = 0;
    }

    public static void draw(DrawContext ctx, MinecraftClient client, int width, int height, boolean motion) {
        LivingEntity entity = RECENT.current(client.world, System.nanoTime());
        if (!valid(client, entity)) return;
        int x = Math.min(width - WIDTH - 12, width / 2 + 60);
        int y = Math.min(height - HEIGHT - 70, height / 2 + 12);
        float health = Math.max(0, entity.getHealth()), maximum = Math.max(1, entity.getMaxHealth());
        float fraction = Math.clamp(health / maximum, 0, 1);
        long now = System.nanoTime();
        if (animated != entity || !motion) shownHealth = fraction;
        else {
            double elapsed = Math.clamp((now - lastFrame) / 1_000_000_000.0, 0, .1);
            shownHealth += (fraction - shownHealth) * (float)(1 - Math.exp(-elapsed / .12));
        }
        animated = entity;
        lastFrame = now;

        NvgCanvas.glass(ctx, x, y, WIDTH, HEIGHT, 10, 10, GLASS);
        NvgCanvas.panel(ctx, x + 7, y + 7, 30, 30, 7, 0x14FFFFFF);
        if (entity instanceof AbstractClientPlayerEntity player) {
            PlayerSkinDrawer.draw(ctx, player.getSkin(), x + 10, y + 10, 24);
        } else {
            CategoryIcon.LOCK.draw(ctx, x + 14, y + 14, 16, Palette.LAVA);
        }

        int left = x + 45, right = x + WIDTH - 9, barWidth = right - left;
        String name = NvgCanvas.trim(entity.getDisplayName().getString(), barWidth - 4);
        NvgCanvas.text(ctx, client.textRenderer, Text.literal(name).formatted(Formatting.BOLD), left, y + 7, Palette.TEXT, false);
        String distance = String.format(Locale.ROOT, "%.1f m", client.player.distanceTo(entity));
        NvgCanvas.text(ctx, client.textRenderer, distance, left, y + 21, Palette.DIM, false);
        float absorption = Math.max(0, entity.getAbsorptionAmount());
        String hp = amount(health) + (absorption > 0 ? " + " + amount(absorption) : "") + " HP";
        NvgCanvas.text(ctx, client.textRenderer, hp, right - NvgCanvas.width(hp), y + 21, Palette.TEXT, false);
        NvgCanvas.panel(ctx, left, y + 34, barWidth, 3, 2, Palette.GLASS_HI);
        NvgCanvas.panel(ctx, left, y + 34, Math.round(barWidth * shownHealth), 3, 2, Palette.LAVA);
        if (absorption > 0) NvgCanvas.panel(ctx, left, y + 39,
            Math.round(barWidth * Math.clamp(absorption / maximum, 0, 1)), 1, 0, 0xFFE6BE75);
    }

    private static String amount(float value) {
        return Math.abs(value - Math.round(value)) < .05f ? Integer.toString(Math.round(value))
            : String.format(Locale.ROOT, "%.1f", value);
    }
}
