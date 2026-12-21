package dev.unique.module.impl.hud;

import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleInfo;
import dev.unique.setting.BoolSetting;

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
}
