package dev.unique.mixin;

import dev.unique.gui.component.CleanVanillaWidgets;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.AbstractTextWidget;
import net.minecraft.client.gui.widget.TextWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractTextWidget.class)
public abstract class TextWidgetMixin {
	@Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
	private void unique$renderRubikTextWidget(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		AbstractTextWidget self = (AbstractTextWidget) (Object) this;
		if (self instanceof TextWidget && CleanVanillaWidgets.renderTextWidget(self, ctx)) {
			ci.cancel();
		}
	}
}
