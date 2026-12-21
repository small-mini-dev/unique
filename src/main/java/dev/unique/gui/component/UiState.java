package dev.unique.gui.component;

/** Pointer/keyboard state is separate from semantic state such as selected or on. */
public record UiState(boolean hovered, boolean pressed, boolean focused, boolean disabled) {
	public static final UiState NORMAL = new UiState(false, false, false, false);

	public boolean hot() { return !disabled && hovered; }
	public boolean down() { return !disabled && pressed; }
}
