package dev.unique.module.impl.hud;

import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleInfo;
import dev.unique.setting.BoolSetting;
import dev.unique.setting.ModeSetting;
import dev.unique.setting.NumberSetting;

@ModuleInfo(name = "Show watermark", category = Category.HUD, enabledByDefault = true, hiddenInList = true)
public class Watermark extends Module {
	final BoolSetting fpsAndPing = new BoolSetting("FPS and ping", true);
	final BoolSetting server = new BoolSetting("Server", true);
	final BoolSetting sessionTime = new BoolSetting("Session time", true);
	final ModeSetting seam = new ModeSetting("Seam shows", "Nothing", "Attack cooldown", "Session hour", "Nothing");
	final NumberSetting background = new NumberSetting("Background", 78, 0, 100, 1);

	public boolean showPerformance() { return fpsAndPing.on(); }

	public boolean showServer() { return server.on(); }

	public boolean showSessionTime() { return sessionTime.on(); }

	public double backgroundOpacity() { return background.get() / 100; }

	public String seamMode() { return seam.get(); }
}
