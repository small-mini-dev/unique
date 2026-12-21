package dev.unique.gui.component;

/** Reversible fill and hover lift for module tiles; both snap with reduced motion. */
public final class TileMotion {
	public record Frame(float charge, float lift) {}
	private final Transition fill;
	private final Transition lift = new Transition(180_000_000L, 0);

	public TileMotion(boolean initiallyEnabled) {
		fill = new Transition(280_000_000L, initiallyEnabled ? 1 : 0);
	}

	public Frame update(boolean enabled, UiState state, boolean reducedMotion, long nowNanos) {
		return new Frame(
			fill.update(enabled ? 1 : 0, reducedMotion, nowNanos),
			lift.update(state.hot() && !state.down() && !reducedMotion ? 2 : 0, reducedMotion, nowNanos)
		);
	}
}
