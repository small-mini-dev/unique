package dev.unique.module.impl.hud;

import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleInfo;
import dev.unique.setting.ModeSetting;
import dev.unique.setting.NumberSetting;

@ModuleInfo(name = "Target HUD", category = Category.HUD, hiddenInList = true)
public final class TargetHud extends HudModule {
    public final ModeSetting placement = new ModeSetting("Placement", "Screen", "Screen", "Entity");
    public final NumberSetting duration = new NumberSetting("Duration", 30, 1, 120, 1);

    public boolean followsEntity() { return placement.is("Entity"); }
}
