package dev.unique.mixin;

import dev.unique.gui.component.AnimatedFieldText;
import dev.unique.gui.component.CleanVanillaWidgets;
import dev.unique.gui.component.RubikTextField;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextFieldWidget.class)
public abstract class TextFieldWidgetMixin {
	@Shadow private boolean editable;
	@Shadow private int selectionEnd;
	@Shadow private Text placeholder;

	@Unique
	private final AnimatedFieldText unique$animatedText = new AnimatedFieldText();

	@Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
	private void unique$renderCleanField(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		TextFieldWidget self = (TextFieldWidget) (Object) this;
		if (self instanceof RubikTextField || !CleanVanillaWidgets.isEnabled()) return;
		CleanVanillaWidgets.renderTextField(self, ctx, unique$animatedText,
			placeholder == null ? "" : placeholder.getString(), selectionEnd, editable);
		ci.cancel();
	}
}
