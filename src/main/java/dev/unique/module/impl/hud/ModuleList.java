package dev.unique.module.impl.hud;

import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleInfo;
import dev.unique.setting.BoolSetting;
import dev.unique.setting.ModeSetting;

@ModuleInfo(name = "List modules", category = Category.HUD, enabledByDefault = true, hiddenInList = true)
public class ModuleList extends Module {
	final ModeSetting sort = new ModeSetting("Sort", "By width", "By width", "A to Z");
	final BoolSetting hideWhileStreaming = new BoolSetting("Hide while streaming", false);
	public boolean sortAlphabetically() { return "A to Z".equals(sort.get()); }
}
