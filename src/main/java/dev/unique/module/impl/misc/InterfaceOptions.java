package dev.unique.module.impl.misc;

import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleInfo;
import dev.unique.module.ModuleManager;
import dev.unique.setting.BoolSetting;

@ModuleInfo(name = "Interface", category = Category.MISC, enabledByDefault = true, hiddenInList = true)
public final class InterfaceOptions extends Module {
	public final BoolSetting reduceMotion = new BoolSetting("Reduced motion", false);

	public static boolean reducedMotion() {
		InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
		return options != null && options.isEnabled() && options.reduceMotion.on();
	}
}
