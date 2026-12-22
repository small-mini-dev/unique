package dev.unique;

import dev.unique.config.ProfileManager;
import dev.unique.gui.OverlayScreen;
import dev.unique.gui.UniqueHud;
import dev.unique.gui.hud.TargetHudWidget;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import dev.unique.gui.UniqueTitleScreen;
import dev.unique.module.ModuleManager;
import dev.unique.module.impl.misc.InterfaceOptions;
import dev.unique.render.NvgGuiRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class UniqueClient implements ClientModInitializer {
	/** Opens the overlay. Fixed for now; becomes a setting with the Settings tab. */
	public static final int OVERLAY_KEY = GLFW.GLFW_KEY_RIGHT_SHIFT;

	private static boolean initialized;
	private boolean overlayKeyWasDown;

	@Override
	public void onInitializeClient() {
		if (initialized) return;
		initialized = true;
		ModuleManager.init();
		SpecialGuiElementRegistry.register(context -> new NvgGuiRenderer(context.vertexConsumers()));
		ProfileManager.init();
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && entity instanceof LivingEntity living) TargetHudWidget.track(MinecraftClient.getInstance(), living);
            return ActionResult.PASS;
        });
		HudElementRegistry.replaceElement(VanillaHudElements.STATUS_EFFECTS, original -> (context, tick) -> {
			var client = MinecraftClient.getInstance();
			var effects = ModuleManager.get(dev.unique.module.impl.hud.EffectsHud.class);
			boolean custom = effects != null && effects.isEnabled()
				&& client.player != null && (client.currentScreen == null || client.currentScreen instanceof OverlayScreen);
			if (!custom) original.render(context, tick);
		});
		HudElementRegistry.addLast(Identifier.of("unique", "hud"), (context, tick) ->
			UniqueHud.render(context, MinecraftClient.getInstance()));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			InterfaceOptions.syncTheme();
			if (InterfaceOptions.customTitleScreen() && client.currentScreen != null && client.currentScreen.getClass() == TitleScreen.class) {
				client.setScreen(new UniqueTitleScreen());
			}
			// Treat focus loss as an input barrier; a held key after refocus cannot open the overlay.
			boolean down = !client.isWindowFocused() || InputUtil.isKeyPressed(client.getWindow(), OVERLAY_KEY);
			if (client.isWindowFocused() && down && !overlayKeyWasDown && client.currentScreen == null && client.player != null) {
				client.setScreen(new OverlayScreen());
			}
			overlayKeyWasDown = down;
			ModuleManager.tick(client);
			UniqueHud.tick(client);
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ProfileManager.saveOnExit());
	}
}
