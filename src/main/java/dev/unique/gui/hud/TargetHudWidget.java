package dev.unique.gui.hud;

import dev.unique.gui.Palette;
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
    private static final int WIDTH = 114, HEIGHT = 46, GLASS = 0xC718121F;
    private static final TargetMemory<LivingEntity> RECENT = new TargetMemory<>(4_000_000_000L);
    private static final TargetHealthAnimation HEALTH = new TargetHealthAnimation();
    private static final float[][] TRACK = TargetHealthAnimation.stroke(1);
    private static LivingEntity animated;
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
        HEALTH.reset(0);
    }

    public static void draw(DrawContext ctx, MinecraftClient client, int width, int height, boolean motion) {
        LivingEntity entity = RECENT.current(client.world, System.nanoTime());
        if (!valid(client, entity)) return;
        int x = Math.min(width - WIDTH - 12, width / 2 + 60);
        int y = Math.min(height - HEIGHT - 70, height / 2 + 12);
        float health = Math.max(0, entity.getHealth()), maximum = Math.max(1, entity.getMaxHealth());
        float fraction = Math.clamp(health / maximum, 0, 1);
        long now = System.nanoTime();
        if (animated != entity) HEALTH.reset(fraction);
        else HEALTH.update(fraction, (now - lastFrame) / 1_000_000_000.0, motion);
        animated = entity;
        lastFrame = now;

        var matrices = ctx.getMatrices();
        matrices.pushMatrix();
        matrices.translate(x, y);
        matrices.scale(.5f, .5f);
        NvgCanvas.glass(ctx, 0, 0, 228, 92, 20, 20, GLASS);
        NvgCanvas.panel(ctx, 24, 20, 44, 44, 8, 0x14FFFFFF);
        if (entity instanceof AbstractClientPlayerEntity player) {
            PlayerSkinDrawer.draw(ctx, player.getSkin(), 24, 20, 44);
        } else {
            String initial = entity.getDisplayName().getString().strip();
            initial = initial.isEmpty() ? "?" : initial.substring(0, initial.offsetByCodePoints(0, 1));
            label(ctx, client, initial, 46 - NvgCanvas.width(Text.literal(initial).formatted(Formatting.BOLD)) * 22 / 17f,
                29, 22, Palette.TEXT, true);
        }
        int color = fraction <= .2f ? 0xFFFF637C : Palette.LAVA;
        NvgCanvas.stroke(ctx, 12, 12, 68, 2.5f * 20 / 68, 0x2EF4F1F6, TRACK);
        NvgCanvas.stroke(ctx, 12, 12, 68, 2.5f * 20 / 68, color, TargetHealthAnimation.stroke(HEALTH.shown()));
        for (var chip : HEALTH.chips) {
            float remaining = chip.remaining();
            int tint = ((int)(remaining * 255) << 24) | ((chip.low ? 0xFF637C : Palette.LAVA) & 0xFFFFFF);
            matrices.pushMatrix();
            matrices.translate(12 + chip.x(), 12 + chip.y());
            matrices.rotate(chip.spin * chip.age * 3);
            float size = chip.size * (.45f + .55f * remaining);
            matrices.scale(size / 2, size / 2);
            NvgCanvas.panel(ctx, -1, -1, 2, 2, 0, tint);
            matrices.popMatrix();
        }
        String name = entity.getDisplayName().getString();
        while (!name.isEmpty() && NvgCanvas.width(Text.literal(name).formatted(Formatting.BOLD)) * 15 / 8.5f > 120) {
            name = name.substring(0, name.offsetByCodePoints(name.length(), -1));
        }
        label(ctx, client, name, 96, 17, 15, Palette.TEXT, true);
        String hp = String.format(Locale.ROOT, "%.1f", HEALTH.shown() * maximum);
        String limit = "/ " + amount(maximum);
        float limitWidth = NvgCanvas.width(limit) * 11 / 8.5f;
        float numberSize = Math.min(30, (114 - limitWidth - 6) * 8.5f /
            Math.max(1, NvgCanvas.width(Text.literal(hp).formatted(Formatting.BOLD))));
        float numberWidth = NvgCanvas.width(Text.literal(hp).formatted(Formatting.BOLD)) * numberSize / 8.5f;
        label(ctx, client, hp, 96, 44 + (30 - numberSize), numberSize, Palette.TEXT, true);
        label(ctx, client, limit, 102 + numberWidth, 47, 11, 0xFFCFC7D6, false);
        float absorption = Math.max(0, entity.getAbsorptionAmount());
        label(ctx, client, absorption > 0 ? "HP + " + amount(absorption) : "HP", 102 + numberWidth, 61, 9,
            absorption > 0 ? 0xFFE6BE75 : 0xFFCFC7D6, false);
        matrices.popMatrix();
    }

    private static void label(DrawContext ctx, MinecraftClient client, String value, float x, float y,
                              float size, int color, boolean bold) {
        var matrices = ctx.getMatrices();
        matrices.pushMatrix();
        matrices.translate(x, y);
        matrices.scale(size / 8.5f, size / 8.5f);
        NvgCanvas.text(ctx, client.textRenderer, bold ? Text.literal(value).formatted(Formatting.BOLD) : Text.literal(value),
            0, 0, color, false);
        matrices.popMatrix();
    }

    private static String amount(float value) {
        return Math.abs(value - Math.round(value)) < .05f ? Integer.toString(Math.round(value))
            : String.format(Locale.ROOT, "%.1f", value);
    }
}
