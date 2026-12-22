package dev.unique.module.impl.misc;

import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleInfo;
import dev.unique.module.ModuleManager;
import dev.unique.setting.BoolSetting;
import dev.unique.setting.ModeSetting;
import dev.unique.gui.Theme;

@ModuleInfo(name = "Interface", category = Category.MISC, enabledByDefault = true, hiddenInList = true)
public final class InterfaceOptions extends Module {
	public final BoolSetting reduceMotion = new BoolSetting("Reduced motion", false);
	public final ModeSetting theme = new ModeSetting("Theme", "Original", "Original", "Mint", "Lilac", "Ocean", "Rose", "Amber");

	public static void syncTheme() {
		InterfaceOptions options=ModuleManager.get(InterfaceOptions.class);
		Theme.named(options==null?"Original":options.theme.get()).apply();
	}

	public static boolean reducedMotion() {
		InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
		return options != null && options.isEnabled() && options.reduceMotion.on();
	}
}
