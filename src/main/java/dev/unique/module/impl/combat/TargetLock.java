package dev.unique.module.impl.combat;

import dev.unique.gui.Palette;
import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleInfo;
import dev.unique.setting.BoolSetting;
import dev.unique.setting.ColorSetting;
import dev.unique.setting.ModeSetting;
import dev.unique.setting.NumberSetting;
import org.lwjgl.glfw.GLFW;

/**
 * Brackets and a card on the player you last hit. Shows only what the vanilla client already
 * knows about that player; it never aims, never sees through walls.
 */
@ModuleInfo(name = "Lock", category = Category.COMBAT, key = GLFW.GLFW_KEY_R)
public class TargetLock extends Module {
	final ModeSetting style = new ModeSetting("Style", "Corners", "Corners", "Box");
	final ColorSetting color = new ColorSetting("Color", Palette.BLOOD);
	final NumberSetting snapSpeed = new NumberSetting("Snap speed", 60, 0, 100, 1);
	final BoolSetting showDistance = new BoolSetting("Show distance", true);
	final BoolSetting showArmor = new BoolSetting("Show armor", false);
	final BoolSetting showHp = new BoolSetting("Show HP", true);
	final BoolSetting hitFlash = new BoolSetting("Flash on hit", true);
	final NumberSetting flashStrength = new NumberSetting("Flash strength", 25, 0, 100, 1).visibleWhen(hitFlash::on);
}
