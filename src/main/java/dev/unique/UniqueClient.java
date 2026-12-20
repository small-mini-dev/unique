package dev.unique;

import dev.unique.config.ProfileManager;
import dev.unique.gui.OverlayScreen;
import dev.unique.gui.UniqueHud;
import dev.unique.gui.UniqueTitleScreen;
import dev.unique.render.NvgGuiRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry;
import dev.unique.module.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class UniqueClient implements ClientModInitializer {
	/** Opens the overlay. Fixed for now; becomes a setting with the Settings tab. */
	public static final int OVERLAY_KEY = GLFW.GLFW_KEY_RIGHT_SHIFT;

	private boolean overlayKeyWasDown;

	@Override
	public void onInitializeClient() {
		ModuleManager.init();
		SpecialGuiElementRegistry.register(context -> new NvgGuiRenderer(context.vertexConsumers()));
		ProfileManager.init();
		HudElementRegistry.addLast(Identifier.of("unique", "hud"), (context, tick) ->
			UniqueHud.render(context, MinecraftClient.getInstance()));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			ModuleManager.tick(client);
			UniqueHud.tick(client);
			if (client.currentScreen != null && client.currentScreen.getClass() == TitleScreen.class) {
				client.setScreen(new UniqueTitleScreen());
			}
			boolean down = InputUtil.isKeyPressed(client.getWindow(), OVERLAY_KEY);
			if (down && !overlayKeyWasDown && client.currentScreen == null && client.player != null) {
				client.setScreen(new OverlayScreen());
			}
			overlayKeyWasDown = down;
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ProfileManager.save(ProfileManager.current()));
	}
}
