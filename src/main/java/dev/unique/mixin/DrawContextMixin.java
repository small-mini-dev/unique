package dev.unique.mixin;

import dev.unique.gui.component.CleanVanillaWidgets;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DrawContext.class)
public abstract class DrawContextMixin {
	@Inject(method = "drawText(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;IIIZ)V", at = @At("HEAD"), cancellable = true)
	private void unique$drawString(TextRenderer font, String text, int x, int y, int color, boolean shadow, CallbackInfo ci) {
		if (CleanVanillaWidgets.renderRubikText((DrawContext) (Object) this, font, text, x, y, color, shadow)) ci.cancel();
	}

	@Inject(method = "drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIIZ)V", at = @At("HEAD"), cancellable = true)
	private void unique$drawText(TextRenderer font, Text text, int x, int y, int color, boolean shadow, CallbackInfo ci) {
		if (text != null && CleanVanillaWidgets.renderRubikText((DrawContext) (Object) this, font, text.getString(), x, y, color, shadow)) ci.cancel();
	}

	@Inject(method = "drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/OrderedText;IIIZ)V", at = @At("HEAD"), cancellable = true)
	private void unique$drawOrdered(TextRenderer font, OrderedText text, int x, int y, int color, boolean shadow, CallbackInfo ci) {
		if (text != null && CleanVanillaWidgets.renderRubikText((DrawContext) (Object) this, font, unique$plain(text), x, y, color, shadow)) ci.cancel();
	}

	@Unique
	private static String unique$plain(OrderedText text) {
		StringBuilder sb = new StringBuilder();
		text.accept((index, style, codePoint) -> {
			sb.appendCodePoint(codePoint);
			return true;
		});
		return sb.toString();
	}
}
