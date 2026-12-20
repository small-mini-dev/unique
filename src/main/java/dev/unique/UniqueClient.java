package dev.unique;

import dev.unique.config.ProfileManager;
import dev.unique.gui.OverlayScreen;
import dev.unique.module.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class UniqueClient implements ClientModInitializer {
	/** Opens the overlay. Fixed for now; becomes a setting with the Settings tab. */
	public static final int OVERLAY_KEY = GLFW.GLFW_KEY_RIGHT_SHIFT;

	private boolean overlayKeyWasDown;

	@Override
	public void onInitializeClient() {
		ModuleManager.init();
		ProfileManager.load(ProfileManager.current());

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			ModuleManager.tick(client);
			boolean down = InputUtil.isKeyPressed(client.getWindow(), OVERLAY_KEY);
			if (down && !overlayKeyWasDown && client.currentScreen == null && client.player != null) {
				client.setScreen(new OverlayScreen());
			}
			overlayKeyWasDown = down;
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ProfileManager.save(ProfileManager.current()));
	}
}
