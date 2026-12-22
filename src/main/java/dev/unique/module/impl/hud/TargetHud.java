package dev.unique.module.impl.hud;

import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleInfo;
import dev.unique.setting.ModeSetting;

@ModuleInfo(name = "Target HUD", category = Category.HUD, enabledByDefault = true, hiddenInList = true)
public final class TargetHud extends Module {
    public final ModeSetting placement = new ModeSetting("Placement", "Screen", "Screen", "Entity");

    public boolean followsEntity() { return placement.is("Entity"); }
}
