package dev.unique.module.impl.hud;

import dev.unique.gui.Palette;
import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleInfo;
import dev.unique.module.ModuleManager;
import dev.unique.setting.BoolSetting;
import dev.unique.setting.ColorSetting;
import dev.unique.setting.ModeSetting;
import dev.unique.setting.NumberSetting;

@ModuleInfo(name = "HUD widgets", category = Category.HUD, enabledByDefault = true, hiddenInList = true)
public final class HudWidgets extends Module {
	public final BoolSetting coordinates = new BoolSetting("Coordinates", true);
	public final BoolSetting compass = new BoolSetting("Compass", true);
	public final BoolSetting minimap = new BoolSetting("Minimap", true);
	public final BoolSetting inventory = new BoolSetting("Inventory", true);
	public final BoolSetting equipment = new BoolSetting("Equipment", true);
	public final BoolSetting heldItem = new BoolSetting("Held item", true);
	public final BoolSetting armor = new BoolSetting("Armor", true);
	public final BoolSetting effects = new BoolSetting("Effects", true);
	public final NumberSetting blur = new NumberSetting("Blur", 10, 0, 24, 1);
	public final NumberSetting opacity = new NumberSetting("Opacity", 12, 0, 80, 1);
	public final ModeSetting blurColor = new ModeSetting("Blur color", "White", "White", "Theme", "Custom");
	public final ColorSetting customColor = new ColorSetting("Custom color", 0xFFFFFFFF).visibleWhen(() -> blurColor.is("Custom"));

	public static float blurRadius() {
		HudWidgets w = ModuleManager.get(HudWidgets.class);
		return w == null ? 10f : w.blur.asFloat();
	}

	public static int glassTint() {
		HudWidgets w = ModuleManager.get(HudWidgets.class);
		int alpha = w == null ? 0x1F : (int) Math.round(w.opacity.get() / 100.0 * 255);
		int rgb = w == null || w.blurColor.is("White") ? 0xFFFFFF
			: (w.blurColor.is("Theme") ? Palette.LAVA : w.customColor.argb()) & 0xFFFFFF;
		return (Math.clamp(alpha, 0, 255) << 24) | rgb;
	}
}
