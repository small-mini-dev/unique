package dev.unique.module.impl.hud;

import dev.unique.gui.Palette;
import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleInfo;
import dev.unique.setting.ColorSetting;
import dev.unique.setting.ModeSetting;
import dev.unique.setting.NumberSetting;

@ModuleInfo(name = "HUD settings", category = Category.HUD, enabledByDefault = true, hiddenInList = true)
public final class HudSettings extends Module {
	public final NumberSetting hudScale = new NumberSetting("HUD scale", 1.0, 0.5, 1.8, 0.05);
	public final NumberSetting hudBlur = new NumberSetting("HUD blur", 10, 0, 24, 1);
	public final NumberSetting hudOpacity = new NumberSetting("HUD opacity", 12, 0, 80, 1);
	public final ModeSetting hudBlurColor = new ModeSetting("Blur color", "White", "White", "Theme", "Custom");
	public final ColorSetting hudCustomColor = new ColorSetting("Custom color", 0xFFFFFFFF).visibleWhen(() -> hudBlurColor.is("Custom"));

	public float scale() {
		return hudScale.asFloat();
	}

	public float blurRadius() {
		return hudBlur.asFloat();
	}

	public int glassTint() {
		int alpha = (int) Math.round(hudOpacity.get() / 100.0 * 255);
		int rgb = hudBlurColor.is("White") ? 0xFFFFFF
			: (hudBlurColor.is("Theme") ? Palette.LAVA : hudCustomColor.argb()) & 0xFFFFFF;
		return (Math.clamp(alpha, 0, 255) << 24) | rgb;
	}
}
