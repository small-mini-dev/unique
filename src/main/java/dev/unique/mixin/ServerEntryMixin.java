package dev.unique.mixin;

import dev.unique.gui.component.CleanVanillaWidgets;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerServerListWidget;
import net.minecraft.client.gui.widget.Widget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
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

	@Inject(method = "render", at = @At("RETURN"))
	private void unique$afterRender(DrawContext ctx, int mouseX, int mouseY, boolean hovered, float delta, CallbackInfo ci) {
		Widget self = (Widget) (Object) this;
		CleanVanillaWidgets.roundEntryIcon(ctx, self.getX() + 2, self.getY() + 2, 32);
		ctx.getMatrices().popMatrix();
	}
}
