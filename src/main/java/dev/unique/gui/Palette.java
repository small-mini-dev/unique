package dev.unique.gui;

/**
 * ARGB copies of the tokens in DESIGN.md. Colors come from the world:
 * obsidian panels, lava for what the player controls, soul fire for numbers.
 */
public final class Palette {
	public static final int OBSIDIAN = 0xFF110D17;
	public static final int PANEL = 0xD616111E;
	/** Radii from DESIGN.md: windows 24, cards 16, chips 8, rows are pills. */
	public static final int R_WIN = 24, R_CARD = 16, R_CHIP = 8;
	public static final int RAISED = 0xFF241C30;
	public static final int LINE = 0xFF2F2640;
	public static final int QUARTZ = 0xFFEDE7EF;
	public static final int ASH = 0xFF9A90A6;
	public static final int LAVA = 0xFFFF8F4A;
	public static final int LAVA_SOFT = 0x29FF8F4A;
	public static final int SOUL = 0xFF5FE0D8;
	public static final int BLOOD = 0xFFFF4D6A;

	// Neutral glass tokens from the current HTML. Keep the legacy tokens above
	// for callers that intentionally use the older opaque appearance.
	public static final int GLASS = 0x14FFFFFF;
	public static final int GLASS_HI = 0x24FFFFFF;
	public static final int GLASS_PRESS = 0x38FFFFFF;
	public static final int TEXT = 0xFFF4F1F6;
	public static final int DIM = 0x9EF4F1F6;
	public static final int DISABLED = 0x70F4F1F6;
	public static final int FOCUS = LAVA;
	public static final int ON_GLYPH = 0xFF1A1020;
	public static final int SELECTION = 0x60FF8F4A;
	public static final int TILE_SELECTED = 0x59FFFFFF;
	public static final int R_GLASS = 20, R_ROW = 12, R_FIELD = 8;

	private Palette() {}
}
