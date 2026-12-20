package dev.unique.module.impl.world;

import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleInfo;
import dev.unique.setting.BoolSetting;
import dev.unique.setting.NumberSetting;
import org.lwjgl.glfw.GLFW;

@ModuleInfo(name = "Zoom", category = Category.WORLD, key = GLFW.GLFW_KEY_C, hiddenInList = true)
public class Zoom extends Module {
	final NumberSetting factor = new NumberSetting("Factor", 4, 2, 10, 0.5);
	final BoolSetting smooth = new BoolSetting("Smooth", true);
	final BoolSetting scrollToAdjust = new BoolSetting("Scroll to adjust", true);

	public Zoom() {
		bind().setMode(dev.unique.setting.BindSetting.Mode.HOLD);
	}
}
