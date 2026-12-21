package dev.unique.gui.hud;

/** Dependency-free verification: javac the two geometry files, then run this main class. */
public final class HudGeometryCheck {
	private static int checks;

	private static void near(double actual, double expected) {
		check(Math.abs(actual - expected) < .00002, actual + " != " + expected);
	}

	private static void check(boolean ok, String message) {
		if (!ok) throw new AssertionError(message);
		checks++;
	}

	public static void main(String[] args) {
		near(HudGeometry.bearing(0, 1), 0);
		near(HudGeometry.bearing(-1, 0), 90);
		near(HudGeometry.bearing(1, 0), -90);
		near(Math.abs(HudGeometry.bearing(0, -1)), 180);
		near(HudGeometry.bearing(-1, -1), 135);
		near(HudGeometry.bearing(1, -1), -135);
		near(HudGeometry.relative(-179, 179), 2);
		near(HudGeometry.relative(179, -179), -2);
		near(HudGeometry.relative(45, 405), 0);
		near(HudGeometry.relative(HudGeometry.bearing(12, 0), -90), 0);
		near(HudGeometry.relative(HudGeometry.bearing(0, -12), -90), -90);
		var inside = HudGeometry.limit(3, -4, 22);
		near(inside.x(), 3); near(inside.z(), -4);
		check(!inside.clamped(), "in-range waypoint clamped");
		var outside = HudGeometry.limit(300, -400, 22);
		near(Math.hypot(outside.x(), outside.z()), 22);
		near(outside.x() / outside.z(), -.75);
		check(outside.clamped(), "off-map waypoint not indicated");
		var zero = HudGeometry.limit(0, 0, 22);
		near(zero.x(), 0); near(zero.z(), 0);
		check(HudGeometry.insideCircle(0, 0, 1.5, 24.5), "center should fit");
		check(!HudGeometry.insideCircle(23.5, 0, 1.5, 24.5), "cell leaks from face");
		check(!HudGeometry.insideCircle(18, 18, 1.5, 24.5), "diagonal cell leaks from face");
		near(HudGeometry.COLUMNS * HudGeometry.ROWS, 27);
		near(HudGeometry.INVENTORY_WIDTH * HudGeometry.INVENTORY_SCALE * 2, 134.4);
		near(HudGeometry.INVENTORY_HEIGHT * HudGeometry.INVENTORY_SCALE * 2, 48);
		near(HudGeometry.viewportScale(640, 360), 1);
		near(HudGeometry.viewportScale(320, 180), .5);
		near(HudGeometry.viewportScale(960, 360), 1);
		near(HudGeometry.viewportScale(640, 180), .5);
		near(HudGeometry.durability(0, 10), 1);
		near(HudGeometry.durability(7, 10), .3);
		near(HudGeometry.durability(10, 10), 0);
		near(HudGeometry.durability(13, 10), 0);
		near(HudGeometry.durability(0, 0), 0);
		System.out.println("HudGeometry: " + checks + " checks passed");
	}
}
