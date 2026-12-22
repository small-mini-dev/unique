package dev.unique.gui.component;

/** A finite reversible transition, with the timing curve shared by the HTML. */
public final class Transition {
	private final long duration;
	private float from, to;
	private long started;

	public Transition(long duration, float initial) {
		this.duration = duration;
		from = to = initial;
	}

	public float update(float target, boolean immediate, long now) {
		if (immediate) return from = to = target;
		float current = sample(now);
		if (target != to) {
			from = current;
			to = target;
			started = now;
		}
		return current;
	}

	private float sample(long now) {
		if (from == to) return to;
		long elapsed = now - started;
		if (elapsed >= duration) return from = to;
		if (elapsed <= 0) return from;
		float progress = (float) elapsed / duration;
		// Invert cubic-bezier(.2,.8,.2,1) by bisection. The endpoints stay exact.
		float lo = 0, hi = 1;
		for (int i = 0; i < 12; i++) {
			float midpoint = (lo + hi) / 2;
			if (bezier(midpoint, .2f, .2f) < progress) lo = midpoint;
			else hi = midpoint;
		}
		return from + (to - from) * bezier((lo + hi) / 2, .8f, 1f);
	}

	private static float bezier(float t, float a, float b) {
		float oneMinus = 1 - t;
		return 3 * oneMinus * oneMinus * t * a + 3 * oneMinus * t * t * b + t * t * t;
	}
}
