package dev.unique.module.impl.hud;

import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleInfo;
import dev.unique.setting.BoolSetting;

@ModuleInfo(name = "Compass", category = Category.HUD, hiddenInList = true)
public final class Compass extends HudModule {
	public final BoolSetting waypoints = new BoolSetting("Waypoints", true);
}
