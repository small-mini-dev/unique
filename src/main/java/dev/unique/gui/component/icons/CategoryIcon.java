package dev.unique.gui.component.icons;

import dev.unique.render.NvgCanvas;
import net.minecraft.client.gui.DrawContext;

/** Optically centered category and module glyphs on the same 20-unit viewport. */
public enum CategoryIcon {
	HOME(
		path(2.6f,9, 10,3, 17.4f,9, 17.4f,16.3f, 16.7f,17, 3.3f,17, 2.6f,16.3f, 2.6f,9),
		path(7.7f,17, 7.7f,12.1f, 12.3f,12.1f, 12.3f,17)),
	COMBAT(
		path(6.6f,11.1f, 13.9f,3.8f, 17.2f,2.8f, 16.3f,6.1f, 8.9f,13.4f),
		path(4.9f,9.5f, 10.5f,15.1f),
		path(7.1f,13, 3.5f,16.6f, 2.6f,15.6f, 6.2f,12)),
	WORLD(
		ring(10,10,7.2f,7.2f,24),
		ring(10,10,3.1f,7.2f,24),
		path(3,10, 17,10)),
	MOVEMENT(
		ring(12.4f,4.4f,1.45f,1.45f,12),
		path(5.1f,8.7f, 7.5f,7, 10.8f,7.4f, 13.3f,10, 16.5f,10),
		path(10.8f,7.4f, 8.8f,11.5f, 11.6f,13.9f, 14.3f,16.6f),
		path(8.8f,11.5f, 6.8f,14.2f, 3.6f,16.6f)),
	MISC(
		path(3,6, 6,6), path(10,6, 17,6), ring(8,6,2,2,12),
		path(3,14, 10,14), path(14,14, 17,14), ring(12,14,2,2,12)),
	HUD(
		path(3.2f,4.3f, 16.8f,4.3f, 17.4f,4.9f, 17.4f,12.9f, 16.8f,13.5f,
			3.2f,13.5f, 2.6f,12.9f, 2.6f,4.9f, 3.2f,4.3f),
		path(10,13.5f, 10,16.6f), path(6.6f,16.6f, 13.4f,16.6f)),
	STREAMER(
		path(2.5f,10, 4.4f,7.9f, 5.2f,7.3f),
		path(8.2f,5.9f, 10,5.6f, 12.4f,6.1f, 15,7.5f, 17.5f,10, 15.9f,11.7f, 14.4f,12.7f),
		path(12,13.9f, 10,14.4f, 7.6f,13.9f, 5,12.5f, 2.5f,10),
		path(3.6f,3.6f, 16.4f,16.4f)),
	PRESETS(
		path(10,3, 17.3f,7.2f, 10,11.4f, 2.7f,7.2f, 10,3),
		path(2.7f,10.4f, 10,14.6f, 17.3f,10.4f),
		path(2.7f,13.7f, 10,17.9f, 17.3f,13.7f)),
	CHECKPOINTS(path(10,18,4,10,3.8f,7,5,4,7,2.5f,10,2,13,2.5f,15,4,16.2f,7,16,10,10,18),ring(10,7.5f,2.5f,2.5f,20)),
	LOCK(
		path(4,8,4,4,8,4),path(12,4,16,4,16,8),path(16,12,16,16,12,16),path(8,16,4,16,4,12),ring(10,10,2,2,16)),
	ZOOM(path(2,10,5,6,10,4,15,6,18,10,15,14,10,16,5,14,2,10),ring(10,10,3,3,20)),
	LIST(path(7,5,17,5),path(7,10,17,10),path(7,15,17,15),path(3,5,3.5f,5),path(3,10,3.5f,10),path(3,15,3.5f,15)),
	MARK(path(4,3,4,12,5,15,8,17,12,17,15,15,16,12,16,3),ring(10,9,1,1,12)),
	COORDINATES(ring(10,10,4.2f,4.2f,16),path(10,2.5f,10,5.5f),path(10,14.5f,10,17.5f),path(2.5f,10,5.5f,10),path(14.5f,10,17.5f,10)),
	COMPASS(ring(10,10,7,7,20),path(10,5.5f,12.2f,10,10,14.5f,7.8f,10,10,5.5f)),
	MINIMAP(path(3,5.2f,7.7f,3.4f,12.3f,5.2f,17,3.4f,17,14.8f,12.3f,16.6f,7.7f,14.8f,3,16.6f,3,5.2f),path(7.7f,3.4f,7.7f,14.8f),path(12.3f,5.2f,12.3f,16.6f)),
	INVENTORY(path(4,3.5f,16,3.5f,16.5f,4,16.5f,16,16,16.5f,4,16.5f,3.5f,16,3.5f,4,4,3.5f),path(3.5f,8,16.5f,8),path(3.5f,12,16.5f,12),path(8,3.5f,8,16.5f),path(12,3.5f,12,16.5f)),
	EQUIPMENT(path(10,3,16,5.4f,16,10.4f,13.6f,14.4f,10,17,6.4f,14.4f,4,10.4f,4,5.4f,10,3)),
	EFFECTS(path(8,3,12,3),path(9,3,9,7,5.2f,13.6f,5.8f,16.5f,14.2f,16.5f,14.8f,13.6f,11,7,11,3)),
	SETTINGS(
		path(8.1f,2.7f, 11.9f,2.7f, 12.5f,4.7f, 13.6f,5.4f, 15.7f,4.9f, 17.6f,8.1f, 16.2f,9.6f,
			16.2f,10.6f, 17.6f,12.1f, 15.7f,15.3f, 13.6f,14.8f, 12.5f,15.5f, 11.9f,17.5f, 8.1f,17.5f,
			7.5f,15.5f, 6.4f,14.8f, 4.3f,15.3f, 2.4f,12.1f, 3.8f,10.6f, 3.8f,9.6f, 2.4f,8.1f,
			4.3f,4.9f, 6.4f,5.4f, 7.5f,4.7f, 8.1f,2.7f),
		ring(10,10.1f,2.45f,2.45f,16));

	public static final float STROKE = 1.8f;
	private final float[][] paths;

	CategoryIcon(float[]... paths) { this.paths = paths; }

	public void draw(DrawContext context, int x, int y, int size, int color) {
		if (size > 0) NvgCanvas.stroke(context, x, y, size, STROKE, color, paths);
	}

	/** Deep copy for validation and exporting the same paths to the HTML reference. */
	public float[][] paths() {
		return java.util.Arrays.stream(paths).map(float[]::clone).toArray(float[][]::new);
	}

	private static float[] path(float... points) { return points; }

	private static float[] ring(float x, float y, float rx, float ry, int segments) {
		float[] points = new float[(segments + 1) * 2];
		for (int i = 0; i < segments; i++) {
			double angle = i * 2 * Math.PI / segments;
			points[2 * i] = x + rx * (float) Math.cos(angle);
			points[2 * i + 1] = y + ry * (float) Math.sin(angle);
		}
		points[segments * 2] = points[0];
		points[segments * 2 + 1] = points[1];
		return points;
	}
}
