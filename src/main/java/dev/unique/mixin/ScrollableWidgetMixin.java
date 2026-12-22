package dev.unique.mixin;

import dev.unique.gui.component.CleanVanillaWidgets;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ScrollableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScrollableWidget.class)
public abstract class ScrollableWidgetMixin {
	@Shadow
	private boolean scrollbarDragged;

	@Shadow
	protected abstract boolean overflows();

	@Shadow
	protected abstract int getScrollbarX();

	@Shadow
	protected abstract int getScrollbarThumbY();

	@Shadow
	protected abstract int getScrollbarThumbHeight();

	@Shadow
	protected abstract boolean isInScrollbar(double mouseX, double mouseY);

	@Inject(method = "drawScrollbar", at = @At("HEAD"), cancellable = true)
	private void unique$drawCleanScrollbar(DrawContext ctx, int mouseX, int mouseY, CallbackInfo ci) {
		if (!CleanVanillaWidgets.isEnabled()) return;
		if (!overflows()) {
			ci.cancel();
			return;
		}
		ScrollableWidget self = (ScrollableWidget) (Object) this;
		boolean hot = scrollbarDragged || isInScrollbar(mouseX, mouseY);
		CleanVanillaWidgets.renderScrollbar(ctx, getScrollbarX(), self.getY() + 2, self.getHeight() - 4,
			getScrollbarThumbY(), getScrollbarThumbHeight(), hot);
		ci.cancel();
	}
}
