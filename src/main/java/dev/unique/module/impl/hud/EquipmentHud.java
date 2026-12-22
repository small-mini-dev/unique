package dev.unique.module.impl.hud;

import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleInfo;
import dev.unique.setting.BoolSetting;
import dev.unique.setting.NumberSetting;

@ModuleInfo(name = "Equipment", category = Category.HUD, hiddenInList = true)
public final class EquipmentHud extends HudModule {
	public final BoolSetting heldItem = new BoolSetting("Held item", true);
	public final BoolSetting armor = new BoolSetting("Armor", true);
	public final NumberSetting scale = new NumberSetting("Scale", 1.0, 0.5, 2.0, 0.05);
}
