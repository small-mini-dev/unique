package dev.unique.module.impl.hud;

import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleInfo;
import dev.unique.setting.NumberSetting;

@ModuleInfo(name = "Inventory", category = Category.HUD, hiddenInList = true)
public final class InventoryHud extends HudModule {
	public final NumberSetting scale = new NumberSetting("Scale", 1.0, 0.5, 2.0, 0.05);
}
