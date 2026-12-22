package dev.unique.module.impl.misc;

import dev.unique.gui.Palette;
import dev.unique.gui.Theme;
import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleInfo;
import dev.unique.module.ModuleManager;
import dev.unique.module.impl.hud.HudSettings;
import dev.unique.setting.BoolSetting;
import dev.unique.setting.ColorSetting;
import dev.unique.setting.ModeSetting;

@ModuleInfo(name = "Interface", category = Category.MISC, enabledByDefault = true, hiddenInList = true)
public final class InterfaceOptions extends Module {
	public final BoolSetting reduceMotion = new BoolSetting("Reduced motion", false);
	public final ModeSetting theme = new ModeSetting("Theme", "Original", "Original", "Mint", "Lilac", "Ocean", "Rose", "Amber", "Custom");
	public final ColorSetting customAccent = new ColorSetting("Custom accent", 0xFFFF8F4A);

	public static float hudScale() {
		HudSettings hud = ModuleManager.get(HudSettings.class);
		return hud == null ? 1f : hud.scale();
	}

	public static float hudBlurRadius() {
		HudSettings hud = ModuleManager.get(HudSettings.class);
		return hud == null ? 10f : hud.blurRadius();
	}

	public static int hudGlassTint() {
		HudSettings hud = ModuleManager.get(HudSettings.class);
		return hud == null ? 0x1FFFFFFF : hud.glassTint();
	}

	public static void syncTheme() {
		InterfaceOptions options=ModuleManager.get(InterfaceOptions.class);
		if (options != null && options.theme.is("Custom")) {
			Theme.applyAccent(options.customAccent.argb());
			return;
		}
		Theme.named(options==null?"Original":options.theme.get()).apply();
	}

	public static boolean reducedMotion() {
		InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
		return options != null && options.isEnabled() && options.reduceMotion.on();
	}
}
