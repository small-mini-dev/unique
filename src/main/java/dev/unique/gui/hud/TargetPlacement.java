package dev.unique.gui.hud;

/** Projects the world-facing card into the same logical canvas as the other HUD widgets. */
final class TargetPlacement {
    static final int WIDTH = 150, HEIGHT = 42;
    record Position(float x, float y, float scale) {}

    static Position screen(int width, int height) {
        return new Position(Math.max(4, Math.min(width - WIDTH - 12, width / 2f + 60)),
            Math.max(4, Math.min(height - HEIGHT - 70, height / 2f + 12)), 1);
    }

    static Position entity(double ndcX, double ndcY, double ndcZ, double rightX, int width, int height) {
        if (!Double.isFinite(ndcX) || !Double.isFinite(ndcY) || !Double.isFinite(ndcZ)
            || !Double.isFinite(rightX) || ndcZ < -1 || ndcZ > 1 || width <= 0 || height <= 0) return null;
        float projectedWidth = (float)(Math.abs(rightX - ndcX) * width);
        float scale = projectedWidth / WIDTH;
        if (scale < .05f || !Float.isFinite(scale)) return null;
        float x = (float)((ndcX + 1) * width / 2) - projectedWidth / 2;
        float y = (float)((1 - ndcY) * height / 2) - HEIGHT * scale / 2;
        // A world object leaves the viewport instead of sticking to its edges.
        if (x + projectedWidth < 0 || x > width || y + HEIGHT * scale < 0 || y > height) return null;
        return new Position(x, y, scale);
    }
}
