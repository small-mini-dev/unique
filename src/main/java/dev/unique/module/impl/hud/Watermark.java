package dev.unique.module.impl.hud;

import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleInfo;
import dev.unique.setting.BoolSetting;

import dev.unique.setting.NumberSetting;

@ModuleInfo(name = "Show watermark", category = Category.HUD, hiddenInList = true)
public class Watermark extends HudModule {
	final BoolSetting fpsAndPing = new BoolSetting("FPS and ping", true);
	final BoolSetting server = new BoolSetting("Server", true);
	final BoolSetting sessionTime = new BoolSetting("Session time", true);
	final NumberSetting background = new NumberSetting("Background", 78, 0, 100, 1);

	public boolean showPerformance() { return fpsAndPing.on(); }

	public boolean showServer() { return server.on(); }

	public boolean showSessionTime() { return sessionTime.on(); }

	public double backgroundOpacity() { return background.get() / 100; }
}
