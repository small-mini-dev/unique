package dev.unique.mixin;

import dev.unique.gui.OverlayScreen;
import dev.unique.gui.UniqueTitleScreen;
import dev.unique.gui.title.TitleScene;
import dev.unique.render.NvgCanvas;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin {
	@Shadow public int width;
	@Shadow public int height;

	@Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
	private void unique$renderMenuBackground(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		Screen self = (Screen) (Object) this;
		if (self instanceof UniqueTitleScreen || self instanceof OverlayScreen) return;
		var client = MinecraftClient.getInstance();
		if (client.world != null) return;
		boolean ownFrame = !NvgCanvas.isActive();
		if (ownFrame) NvgCanvas.begin(ctx);
		try {
			TitleScene.render(ctx, width, height);
			NvgCanvas.panel(ctx, 0, 0, width, height, 0, 0x62080912);
		} finally {
			if (ownFrame) NvgCanvas.end();
		}
		ci.cancel();
	}
}
