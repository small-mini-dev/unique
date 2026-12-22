package dev.unique.mixin;

import dev.unique.gui.OverlayScreen;
import dev.unique.gui.UniqueTitleScreen;
import dev.unique.gui.title.TitleScene;
import dev.unique.gui.title.VideoBackground;
import dev.unique.module.impl.misc.InterfaceOptions;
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
		if (!InterfaceOptions.customVanillaGui()) return;
		Screen self = (Screen) (Object) this;
		if (self instanceof UniqueTitleScreen || self instanceof OverlayScreen) return;
		var client = MinecraftClient.getInstance();
		if (client.world != null) return;
		String bg = InterfaceOptions.titleBackground();
		boolean video = VideoBackground.isVideo(bg);
		if (video) VideoBackground.prepareBlur(client);
		boolean ownFrame = !NvgCanvas.isActive();
		if (ownFrame) NvgCanvas.begin(ctx);
		try {
			int glId = video ? VideoBackground.blurGlId() : 0;
			if (video && glId > 0) {
				NvgCanvas.blurredBackdrop(ctx, 0, 0, width, height, 0, glId, VideoBackground.BLUR_W, VideoBackground.BLUR_H, 0x54080912, .75f);
			} else {
				TitleScene.render(ctx, width, height);
				NvgCanvas.panel(ctx, 0, 0, width, height, 0, 0x72080912);
			}
		} finally {
			if (ownFrame) NvgCanvas.end();
		}
		ci.cancel();
	}
}
