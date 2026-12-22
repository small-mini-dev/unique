package dev.unique.mixin;

import dev.unique.gui.component.CleanVanillaWidgets;
import dev.unique.gui.component.RubikTextField;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextFieldWidget.class)
public abstract class TextFieldWidgetMixin {
	@Unique
	private boolean unique$suppressedBg;

	@Inject(method = "renderWidget", at = @At("HEAD"))
	private void unique$beforeRender(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		TextFieldWidget self = (TextFieldWidget) (Object) this;
		if (self instanceof RubikTextField || !self.drawsBackground()) return;
		CleanVanillaWidgets.renderFieldBg(self, ctx);
		unique$suppressedBg = true;
		self.setDrawsBackground(false);
	}

	@Inject(method = "renderWidget", at = @At("RETURN"))
	private void unique$afterRender(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (!unique$suppressedBg) return;
		unique$suppressedBg = false;
		((TextFieldWidget) (Object) this).setDrawsBackground(true);
	}
}
