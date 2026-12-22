package dev.unique.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.unique.gui.component.CleanVanillaWidgets;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerServerListWidget;
import net.minecraft.client.gui.widget.Widget;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiplayerServerListWidget.ServerEntry.class)
public abstract class ServerEntryMixin {
	@Unique
	private boolean unique$styled;

	@Inject(method = "render", at = @At("HEAD"))
	private void unique$beforeRender(DrawContext ctx, int mouseX, int mouseY, boolean hovered, float delta, CallbackInfo ci) {
		unique$styled = CleanVanillaWidgets.isEnabled();
		if (!unique$styled) return;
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
		if (CleanVanillaWidgets.isEnabled() && width == 32 && height == 32) {
			CleanVanillaWidgets.renderRoundedIcon(ctx, texture, x, y, width, height);
		} else {
			ctx.drawTexture(pipeline, texture, x, y, u, v, width, height, textureWidth, textureHeight);
		}
	}

	@Redirect(
		method = "render",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/DrawContext;fill(IIIII)V"
		)
	)
	private void unique$roundedHoverFill(DrawContext ctx, int x1, int y1, int x2, int y2, int color) {
		if (unique$styled && x2 - x1 == 32 && y2 - y1 == 32) {
			CleanVanillaWidgets.renderIconHoverOverlay(ctx, x1, y1, 32, 32, color);
		} else {
			ctx.fill(x1, y1, x2, y2, color);
		}
	}

	@Redirect(
		method = "render",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/util/Identifier;IIII)V"
		)
	)
	private void unique$cleanPlayOverlay(DrawContext ctx, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
		if (unique$styled && width == 32 && height == 32 && sprite.getPath().contains("join")) {
			CleanVanillaWidgets.renderIconPlayButton(ctx, x, y, width, height, sprite.getPath().contains("highlighted"));
		} else {
			ctx.drawGuiTexture(pipeline, sprite, x, y, width, height);
		}
	}

	@Inject(method = "render", at = @At("RETURN"))
	private void unique$afterRender(DrawContext ctx, int mouseX, int mouseY, boolean hovered, float delta, CallbackInfo ci) {
		if (unique$styled) ctx.getMatrices().popMatrix();
	}
}
