package dev.unique.mixin;

import dev.unique.gui.component.CleanVanillaWidgets;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.EntryListWidget;
import net.minecraft.client.gui.widget.Widget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntryListWidget.class)
public abstract class EntryListWidgetMixin {
	@Inject(method = "drawMenuListBackground", at = @At("HEAD"), cancellable = true)
	private void unique$drawListBg(DrawContext ctx, CallbackInfo ci) {
		if (!CleanVanillaWidgets.isEnabled()) return;
		EntryListWidget<?> self = (EntryListWidget<?>) (Object) this;
		CleanVanillaWidgets.renderListBg(ctx, self.getX(), self.getY(), self.getWidth(), self.getHeight());
		ci.cancel();
	}

	@Inject(method = "drawHeaderAndFooterSeparators", at = @At("HEAD"), cancellable = true)
	private void unique$hideSeparators(DrawContext ctx, CallbackInfo ci) {
		if (!CleanVanillaWidgets.isEnabled()) return;
		ci.cancel();
	}

	@Inject(method = "drawSelectionHighlight", at = @At("HEAD"), cancellable = true)
	private void unique$drawSelection(DrawContext ctx, @Coerce Widget entry, int color, CallbackInfo ci) {
		if (!CleanVanillaWidgets.isEnabled()) return;
		EntryListWidget<?> self = (EntryListWidget<?>) (Object) this;
		CleanVanillaWidgets.renderSelection(ctx, entry.getX(), entry.getY(), entry.getWidth(), entry.getHeight(), self.isFocused());
		ci.cancel();
	}
}
