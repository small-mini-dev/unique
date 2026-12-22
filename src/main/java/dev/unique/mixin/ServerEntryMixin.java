package dev.unique.mixin;

import dev.unique.gui.component.CleanVanillaWidgets;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerServerListWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiplayerServerListWidget.ServerEntry.class)
public abstract class ServerEntryMixin {
	@Shadow public abstract int getContentX();
	@Shadow public abstract int getContentY();
	@Shadow public abstract int getContentWidth();
	@Shadow public abstract int getContentHeight();

	@Inject(method = "render", at = @At("HEAD"))
	private void unique$beforeRender(DrawContext ctx, int mouseX, int mouseY, boolean hovered, float delta, CallbackInfo ci) {
		if (hovered) CleanVanillaWidgets.renderEntryHover(ctx, getContentX(), getContentY(), getContentWidth(), getContentHeight());
	}

	@Inject(method = "render", at = @At("RETURN"))
	private void unique$afterRender(DrawContext ctx, int mouseX, int mouseY, boolean hovered, float delta, CallbackInfo ci) {
		CleanVanillaWidgets.roundEntryIcon(ctx, getContentX(), getContentY(), 32);
	}
}
