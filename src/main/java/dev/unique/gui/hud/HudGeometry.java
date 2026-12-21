package dev.unique.gui.hud;

/** Math shared by the north-up map and the player-facing compass. */
public final class HudGeometry {
	public static final int COLUMNS = 9, ROWS = 3, SLOT = 16, GAP = 2, INSET = 4;
	public static final int INVENTORY_WIDTH = 2 * INSET + COLUMNS * SLOT + (COLUMNS - 1) * GAP;
	public static final int INVENTORY_HEIGHT = 2 * INSET + ROWS * SLOT + (ROWS - 1) * GAP;
	public static final float INVENTORY_SCALE = .65f;

	private HudGeometry() {}

	public record Offset(double x, double z, boolean clamped) {}

	/** Minecraft yaw points south at zero, increasing towards west. */
	public static double bearing(double east, double south) {
		return Math.toDegrees(Math.atan2(-east, south));
	}

	public static double relative(double bearing, double yaw) {
		double angle = (bearing - yaw) % 360;
		return angle >= 180 ? angle - 360 : angle < -180 ? angle + 360 : angle;
	}

	public static Offset limit(double x, double z, double radius) {
		double distance = Math.hypot(x, z);
		return distance > radius ? new Offset(x * radius / distance, z * radius / distance, true)
			: new Offset(x, z, false);
	}

	public static boolean insideCircle(double x, double z, double halfCell, double radius) {
		double farX = Math.abs(x) + halfCell, farZ = Math.abs(z) + halfCell;
		return farX * farX + farZ * farZ <= radius * radius;
	}

	public static float viewportScale(int width, int height) {
		return Math.min(width / 640f, height / 360f);
	}

	public static float durability(int damage, int maximum) {
		return maximum <= 0 ? 0 : Math.max(0, Math.min(1, (maximum - damage) / (float) maximum));
	}
}
