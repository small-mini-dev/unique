package dev.unique.module.impl.misc;

import dev.unique.gui.Palette;
import dev.unique.gui.Theme;
import dev.unique.module.Category;
import dev.unique.module.Module;
import dev.unique.module.ModuleInfo;
import dev.unique.module.ModuleManager;
import dev.unique.setting.BoolSetting;
import dev.unique.setting.ColorSetting;
import dev.unique.setting.ModeSetting;
import dev.unique.setting.NumberSetting;

@ModuleInfo(name = "Interface", category = Category.MISC, enabledByDefault = true, hiddenInList = true)
public final class InterfaceOptions extends Module {
	public final BoolSetting reduceMotion = new BoolSetting("Reduced motion", false);
	public final NumberSetting hudScale = new NumberSetting("HUD scale", 0.9, 0.5, 1.8, 0.05);
	public final NumberSetting hudBlur = new NumberSetting("HUD blur", 10, 0, 24, 1);
	public final NumberSetting hudOpacity = new NumberSetting("HUD opacity", 12, 0, 80, 1);
	public final ModeSetting hudBlurColor = new ModeSetting("Blur color", "White", "White", "Theme", "Custom");
	public final ColorSetting hudCustomColor = new ColorSetting("Custom color", 0xFFFFFFFF).visibleWhen(() -> hudBlurColor.is("Custom"));
	public final ModeSetting theme = new ModeSetting("Theme", "Original", "Original", "Mint", "Lilac", "Ocean", "Rose", "Amber", "Custom");
	public final ColorSetting customAccent = new ColorSetting("Custom accent", 0xFFFF8F4A);
	public final NumberSetting titleOpacity = new NumberSetting("Title opacity", 12, 0, 80, 1);
	public final NumberSetting titleBlur = new NumberSetting("Title blur", 16, 0, 24, 1);
	public final NumberSetting titleButtonScale = new NumberSetting("Title button size", 1.0, 0.70, 1.25, 0.05);
	public final ModeSetting titleBackground = new ModeSetting("Title background", "Northern Lights", "Northern Lights", "Forest");
	public final BoolSetting customTitleScreen = new BoolSetting("Custom main menu", true);
	public final BoolSetting customVanillaGui = new BoolSetting("Custom buttons", true);

	public static boolean customTitleScreen() {
		InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
		return options == null || options.customTitleScreen.on();
	}

	public static boolean customVanillaGui() {
		InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
		return options == null || options.customVanillaGui.on();
	}

	public static String titleBackground() {
		InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
		return options == null ? "Northern Lights" : options.titleBackground.get();
	}

	public static float titleBlurRadius() {
		InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
		return options == null ? 16f : options.titleBlur.asFloat();
	}

	public static int titleGlassTint(boolean primary) {
		InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
		int baseAlpha = options == null ? 0x38 : (int) Math.round(options.titleOpacity.get() / 100.0 * 255);
		int alpha = primary ? Math.min(220, baseAlpha + 28) : Math.min(200, baseAlpha + 16);
		return (Math.clamp(alpha, 16, 220) << 24) | 0x16131E;
	}

	public static float titleButtonScale() {
		InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
		return options == null ? 1f : options.titleButtonScale.asFloat();
	}

	public static float hudScale() {
		InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
		return options == null ? 1f : options.hudScale.asFloat();
	}

	public static float hudBlurRadius() {
		InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
		return options == null ? 10f : options.hudBlur.asFloat();
	}

	public static int hudGlassTint() {
		InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
		int alpha = options == null ? 0x1F : (int) Math.round(options.hudOpacity.get() / 100.0 * 255);
		int rgb = options == null || options.hudBlurColor.is("White") ? 0xFFFFFF
			: (options.hudBlurColor.is("Theme") ? Palette.LAVA : options.hudCustomColor.argb()) & 0xFFFFFF;
		return (Math.clamp(alpha, 0, 255) << 24) | rgb;
	}

	public static void syncTheme() {
		InterfaceOptions options=ModuleManager.get(InterfaceOptions.class);
		if (options != null && options.theme.is("Custom")) {
			Theme.applyAccent(options.customAccent.argb());
			return;
		}
		Theme.named(options==null?"Original":options.theme.get()).apply();
	}

	public static boolean reducedMotion() {
		InterfaceOptions options = ModuleManager.get(InterfaceOptions.class);
		return options != null && options.isEnabled() && options.reduceMotion.on();
	}
}
