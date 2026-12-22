package dev.unique.gui.hud;

import dev.unique.gui.Palette;
import dev.unique.gui.component.PlayerAvatar;
import dev.unique.module.ModuleManager;
import dev.unique.module.impl.hud.TargetHud;
import dev.unique.module.impl.misc.InterfaceOptions;
import dev.unique.render.NvgCanvas;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Vector3f;

public final class TargetHudWidget {
    private static final int GLASS = 0x60211C2C;
    private static final double WORLD_WIDTH = 1.25;
    private static final TargetMemory<LivingEntity> RECENT = new TargetMemory<>(30_000_000_000L);
    private static final TargetHealthAnimation HEALTH = new TargetHealthAnimation();
    private static final float[][] TRACK = TargetHealthAnimation.stroke(1);
    private static LivingEntity animated;
    private static long lastFrame;
    private static LivingEntity sightTarget;
    private static long sightChecked;
    private static boolean sightClear;
    private static float contourHealth = -1;
    private static float[][] contourStroke = new float[0][];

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
        TargetHud config = ModuleManager.get(TargetHud.class);
        long lifetime = config == null ? 30_000_000_000L : Math.round(config.duration.get() * 1_000_000_000.0);
        LivingEntity current = RECENT.current(client.world, System.nanoTime(), lifetime);
        if (!valid(client, current)) clear();
    }

    private static boolean valid(MinecraftClient client, LivingEntity entity) {
        return present(client, entity) && client.player.canSee(entity);
    }

    private static boolean present(MinecraftClient client, LivingEntity entity) {
        return entity != null && client.world != null && client.player != null && entity != client.player
            && entity.isAlive() && !entity.isRemoved() && client.world.getEntityById(entity.getId()) == entity
            && client.player.squaredDistanceTo(entity) <= 16 * 16;
    }

    private static void clear() {
        RECENT.clear();
        animated = null;
        lastFrame = 0;
        HEALTH.reset(0);
        sightTarget = null;
        sightChecked = 0;
        sightClear = false;
        contourHealth = -1;
    }

    public static void draw(DrawContext ctx, MinecraftClient client, int width, int height, boolean motion) {
        TargetHud config = ModuleManager.get(TargetHud.class);
        long lifetime = config == null ? 30_000_000_000L : Math.round(config.duration.get() * 1_000_000_000.0);
        LivingEntity entity = RECENT.current(client.world, System.nanoTime(), lifetime);
        // Visibility is validated at tick rate; drawing never repeats the entity raycast per frame.
        if (!present(client, entity)) return;
        float health = Math.max(0, entity.getHealth()), maximum = Math.max(1, entity.getMaxHealth());
        float fraction = Math.clamp(health / maximum, 0, 1);
        long now = System.nanoTime();
        if (animated != entity) HEALTH.reset(fraction);
        else HEALTH.update(fraction, (now - lastFrame) / 1_000_000_000.0, motion);
        animated = entity;
        lastFrame = now;
        var position = config != null && config.followsEntity() ? besideEntity(client, entity, width, height)
            : TargetPlacement.screen(width, height);
        if (position == null) return;

        var matrices = ctx.getMatrices();
        float blur = config != null ? config.blurRadius() : InterfaceOptions.hudBlurRadius();
        int glassTint = config != null ? config.glassTint() : InterfaceOptions.hudGlassTint();
        float screenBlur = blur * (float)Math.sqrt(Math.abs(matrices.determinant()));
        float widgetScale = config != null ? config.scale.asFloat() : 1f;
        matrices.pushMatrix();
        matrices.translate(position.x(), position.y());
        matrices.scale(.5f * position.scale() * widgetScale, .5f * position.scale() * widgetScale);
        NvgCanvas.glassWithScreenBlur(ctx, 0, 0, 300, 84, 20, screenBlur, glassTint);
        NvgCanvas.panel(ctx, 24, 16, 44, 44, 6, 0x14FFFFFF);
        if (entity instanceof AbstractClientPlayerEntity player) {
            PlayerAvatar.draw(ctx, player.getSkin(), 24, 16, 44, 6);
        } else {
            String initial = entity.getDisplayName().getString().strip();
            initial = initial.isEmpty() ? "?" : initial.substring(0, initial.offsetByCodePoints(0, 1));
            label(ctx, client, initial, 46 - NvgCanvas.width(Text.literal(initial).formatted(Formatting.BOLD)) * 22 / 17f,
                25, 22, Palette.TEXT, true);
        }
        int color = fraction <= .2f ? 0xFFFF637C : Palette.LAVA;
        NvgCanvas.stroke(ctx, 12, 8, 68, 2.5f * 20 / 68, 0x2EF4F1F6, TRACK);
        if (contourHealth != HEALTH.shown()) {
            contourHealth = HEALTH.shown();
            contourStroke = TargetHealthAnimation.stroke(contourHealth);
        }
        NvgCanvas.stroke(ctx, 12, 8, 68, 2.5f * 20 / 68, color, contourStroke);
        for (var chip : HEALTH.chips) {
            float remaining = chip.remaining();
            int tint = ((int)(remaining * 255) << 24) | ((chip.low ? 0xFF637C : Palette.LAVA) & 0xFFFFFF);
            matrices.pushMatrix();
            matrices.translate(12 + chip.x(), 8 + chip.y());
            matrices.rotate(chip.spin * chip.age * 3);
            float size = chip.size * (.45f + .55f * remaining);
            matrices.scale(size / 2, size / 2);
            NvgCanvas.panel(ctx, -1, -1, 2, 2, 0, tint);
            matrices.popMatrix();
        }
        String name = entity.getDisplayName().getString();
        while (!name.isEmpty() && NvgCanvas.width(Text.literal(name).formatted(Formatting.BOLD)) * 15 / 8.5f > 192) {
            name = name.substring(0, name.offsetByCodePoints(name.length(), -1));
        }
        label(ctx, client, name, 96, 13, 15, Palette.TEXT, true);
        String hp = String.format(Locale.ROOT, "%.1f", HEALTH.shown() * maximum);
        String limit = "/ " + amount(maximum);
        float limitWidth = NvgCanvas.width(limit) * 11 / 8.5f;
        float numberSize = Math.min(30, Math.max(30, 186 - limitWidth - 6) * 8.5f /
            Math.max(1, NvgCanvas.width(Text.literal(hp).formatted(Formatting.BOLD))));
        float numberWidth = NvgCanvas.width(Text.literal(hp).formatted(Formatting.BOLD)) * numberSize / 8.5f;
        label(ctx, client, hp, 96, 40 + (30 - numberSize), numberSize, Palette.TEXT, true);
        label(ctx, client, limit, 102 + numberWidth, 43, 11, Palette.TEXT, false);
        float absorption = Math.max(0, entity.getAbsorptionAmount());
        label(ctx, client, absorption > 0 ? "HP + " + amount(absorption) : "HP", 102 + numberWidth, 57, 9,
            absorption > 0 ? 0xFFE6BE75 : Palette.TEXT, false);
        matrices.popMatrix();
    }

    private static TargetPlacement.Position besideEntity(MinecraftClient client, LivingEntity entity, int width, int height) {
        var camera = client.gameRenderer.getCamera();
        Vec3d origin = camera.getCameraPos();
        // Camera-facing plane: its width is measured in world units, so distance changes apparent size.
        Vector3f right = new Vector3f(1, 0, 0).rotate(camera.getRotation());
        Vec3d side = new Vec3d(right.x, right.y, right.z);
        Vec3d anchor = entity.getLerpedPos(camera.getLastTickProgress()).add(0, entity.getHeight() * .72, 0)
            .add(side.multiply(entity.getWidth() / 2 + .18 + WORLD_WIDTH / 2));
        Vector3f forward = new Vector3f(0, 0, -1).rotate(camera.getRotation());
        Vec3d relative = anchor.subtract(origin);
        if (relative.x * forward.x + relative.y * forward.y + relative.z * forward.z <= .05) return null;
        long now = System.nanoTime();
        if (sightTarget != entity || now - sightChecked >= 50_000_000L) {
            var obstruction = client.world.raycast(new RaycastContext(origin, anchor, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, client.player));
            sightClear = obstruction.getType() == HitResult.Type.MISS;
            sightTarget = entity;
            sightChecked = now;
        }
        if (!sightClear) return null;
        Vec3d projected = client.gameRenderer.project(anchor);
        Vec3d edge = client.gameRenderer.project(anchor.add(side.multiply(WORLD_WIDTH / 2)));
        return TargetPlacement.entity(projected.x, projected.y, projected.z, edge.x, width, height);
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
