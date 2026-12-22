package dev.unique.gui.component;

/** Module fill and pointer press feedback share the existing button motion. */
public final class TileMotion {
	public record Frame(float charge, float scale) {}
	private final Transition fill;
	private final ButtonMotion pointer = new ButtonMotion();

	public TileMotion(boolean initiallyEnabled) {
		fill = new Transition(280_000_000L, initiallyEnabled ? 1 : 0);
	}

	public Frame update(boolean enabled, UiState state, boolean reducedMotion, long nowNanos) {
		return new Frame(
			fill.update(enabled ? 1 : 0, reducedMotion, nowNanos),
			pointer.update(state,reducedMotion,nowNanos)
		);
	}
}
