package dev.unique.module.impl.hud;

import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleInfo;
import dev.unique.setting.BoolSetting;
import dev.unique.setting.NumberSetting;

@ModuleInfo(name = "Coordinates", category = Category.HUD, hiddenInList = true)
public final class Coordinates extends HudModule {
	public final BoolSetting showBiome = new BoolSetting("Show biome", true);
	public final BoolSetting showDay = new BoolSetting("Show day", true);
	public final NumberSetting scale = new NumberSetting("Scale", 1.0, 0.5, 2.0, 0.05);
}
