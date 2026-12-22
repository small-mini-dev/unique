package dev.unique.mixin;

import dev.unique.gui.component.CleanVanillaWidgets;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.PressableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PressableWidget.class)
public abstract class PressableWidgetMixin {
	@Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
	private void unique$renderClean(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (!CleanVanillaWidgets.isEnabled()) return;
		CleanVanillaWidgets.renderButton((PressableWidget) (Object) this, ctx);
		ci.cancel();
	}
}
