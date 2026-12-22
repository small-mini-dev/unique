package dev.unique.module.impl.hud;

import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleInfo;
import dev.unique.setting.BoolSetting;
import dev.unique.setting.NumberSetting;

@ModuleInfo(name = "Compass", category = Category.HUD, hiddenInList = true)
public final class Compass extends HudModule {
	public final BoolSetting waypoints = new BoolSetting("Waypoints", true);
	public final NumberSetting scale = new NumberSetting("Scale", 1.0, 0.5, 2.0, 0.05);
}
