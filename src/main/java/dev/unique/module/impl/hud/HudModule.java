package dev.unique.module.impl.hud;

import dev.unique.gui.Palette;
import dev.unique.module.Module;
import dev.unique.setting.ColorSetting;
import dev.unique.setting.ModeSetting;
import dev.unique.setting.NumberSetting;

public abstract class HudModule extends Module {
	public final NumberSetting scale = new NumberSetting("Scale", 1.0, 0.5, 2.0, 0.05);
	public final NumberSetting blur = new NumberSetting("Blur", 10, 0, 24, 1);
	public final NumberSetting opacity = new NumberSetting("Opacity", 12, 0, 80, 1);
	public final ModeSetting blurColor = new ModeSetting("Blur color", "White", "White", "Theme", "Custom");
	public final ColorSetting customColor = new ColorSetting("Custom color", 0xFFFFFFFF).visibleWhen(() -> blurColor.is("Custom"));

	public float blurRadius() {
		return blur.asFloat();
	}

	public int glassTint() {
		int alpha = (int) Math.round(opacity.get() / 100.0 * 255);
		int rgb = blurColor.is("White") ? 0xFFFFFF
			: (blurColor.is("Theme") ? Palette.LAVA : customColor.argb()) & 0xFFFFFF;
		return (Math.clamp(alpha, 0, 255) << 24) | rgb;
	}
}
