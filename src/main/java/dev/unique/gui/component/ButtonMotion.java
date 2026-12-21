package dev.unique.gui.component;

/** Per-widget visual transform. Bounds and pointer capture stay with the widget. */
public final class ButtonMotion {
	public static final float HOVER_SCALE = 1.035f;
	public static final float PRESSED_SCALE = .97f;
	private final Transition transition = new Transition(150_000_000L, 1);

	public static float target(UiState state, boolean reducedMotion) {
		if (reducedMotion || state.disabled()) return 1f;
		if (state.pressed()) return PRESSED_SCALE;
		return state.hovered() || state.focused() ? HOVER_SCALE : 1f;
	}

	public float update(UiState state, boolean reducedMotion, long nowNanos) {
		return transition.update(target(state, reducedMotion), reducedMotion || state.disabled(), nowNanos);
	}
}
