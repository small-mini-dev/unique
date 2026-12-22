package dev.unique.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.unique.gui.component.CleanVanillaWidgets;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerServerListWidget;
import net.minecraft.client.gui.widget.Widget;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiplayerServerListWidget.ServerEntry.class)
public abstract class ServerEntryMixin {
	@Inject(method = "render", at = @At("HEAD"))
	private void unique$beforeRender(DrawContext ctx, int mouseX, int mouseY, boolean hovered, float delta, CallbackInfo ci) {
		Widget self = (Widget) (Object) this;
		float cx = self.getX() + self.getWidth() / 2f, cy = self.getY() + self.getHeight() / 2f;
		float scale = CleanVanillaWidgets.renderEntryCard(this, ctx, self.getX(), self.getY(), self.getWidth(), self.getHeight(), hovered);
		ctx.createNewRootLayer();
		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(cx, cy).scale(scale).translate(-cx, -cy);
	}

	@Redirect(
		method = "draw",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/DrawContext;drawTexture(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/util/Identifier;IIFFIIII)V"
		)
	)
	private void unique$drawRoundedIcon(DrawContext ctx, RenderPipeline pipeline, Identifier texture, int x, int y,
			float u, float v, int width, int height, int textureWidth, int textureHeight) {
		if (width == 32 && height == 32) CleanVanillaWidgets.renderRoundedIcon(ctx, texture, x, y, width, height);
		else ctx.drawTexture(pipeline, texture, x, y, u, v, width, height, textureWidth, textureHeight);
	}

	@Inject(method = "render", at = @At("RETURN"))
	private void unique$afterRender(DrawContext ctx, int mouseX, int mouseY, boolean hovered, float delta, CallbackInfo ci) {
		ctx.getMatrices().popMatrix();
	}
}
