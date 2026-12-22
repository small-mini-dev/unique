package dev.unique.gui.component;

/** Headless checks; runnable with plain javac/java as well as a Gradle test classpath. */
public final class MotionCheck {
	private static final long MS = 1_000_000;
	private static final UiState HOVER = new UiState(true, false, false, false);
	private static final UiState HELD = new UiState(true, true, false, false);
	private static final UiState FOCUS = new UiState(false, false, true, false);
	private static final UiState DISABLED = new UiState(true, true, true, true);

	private MotionCheck() {}

	public static void main(String[] args) {
		ButtonMotion button = new ButtonMotion();
		value(1, button.update(UiState.NORMAL, false, 0), "idle");
		value(1, button.update(HOVER, false, MS), "hover begins without a jump");
		inRange(1, 1.035f, button.update(HOVER, false, 40 * MS), "hover interpolation");
		value(1.035f, button.update(HOVER, false, 151 * MS), "hover endpoint");
		value(1.035f, button.update(HELD, false, 160 * MS), "press begins from hover");
		value(.97f, button.update(HELD, false, 310 * MS), "press endpoint");
		value(.97f, button.update(HOVER, false, 320 * MS), "release over hit region");
		float inFlight = button.update(HOVER, false, 350 * MS);
		value(inFlight, button.update(UiState.NORMAL, false, 350 * MS), "leave reverses smoothly");
		value(1, button.update(UiState.NORMAL, false, 500 * MS), "leave endpoint");
		value(1.035f, ButtonMotion.target(FOCUS, false), "keyboard focus");
		value(1, button.update(HELD, true, 600 * MS), "reduced motion is static");
		value(1, button.update(DISABLED, false, 610 * MS), "disabled is static");

		TileMotion tile = new TileMotion(false);
		value(0, tile.update(true, HOVER, false, 0).charge(), "fill begins empty");
		TileMotion.Frame charging = tile.update(true, HOVER, false, 90 * MS);
		inRange(0, 1, charging.charge(), "fill interpolates");
		inRange(1, 1.035f, charging.scale(), "hover scale interpolates");
		value(1f, tile.update(true, HOVER, false, 280 * MS).charge(), "fill endpoint");
		value(0f, tile.update(false, HOVER, true, 285 * MS).charge(), "reduced motion snaps fill");
		value(1f, tile.update(true, HOVER, true, 290 * MS).scale(), "reduced motion disables scale");
		tile.update(true,HELD,false,300*MS);
		value(.97f,tile.update(true,HELD,false,450*MS).scale(),"module press endpoint");
		System.out.println("19 motion checks passed");
	}

	private static void value(float expected, float actual, String label) {
		if (Float.compare(expected, actual) != 0) throw new AssertionError(label + ": " + actual);
	}

	private static void inRange(float min, float max, float actual, String label) {
		if (!(min < actual && actual < max)) throw new AssertionError(label + ": " + actual);
	}
}
