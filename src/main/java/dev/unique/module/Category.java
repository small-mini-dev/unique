package dev.unique.module;

/**
 * Overlay categories, in rail order. A new category is one line here:
 * the overlay builds its tab from this enum and fills it with every module that names it.
 */
public enum Category {
	HUD("HUD", "hud"),
	WORLD("World", "world"),
	COMBAT("Combat", "combat"),
	STREAM("Streamer mode", "stream"),
	MOVEMENT("Movement", "movement"),
	MISC("Misc", "misc");

	private final String displayName;
	private final String icon;

	Category(String displayName, String icon) {
		this.displayName = displayName;
		this.icon = icon;
	}

	public String displayName() {
		return displayName;
	}

	/** Icon id: textures/gui/category/&lt;icon&gt;.png in assets/unique. */
	public String icon() {
		return icon;
	}
}
