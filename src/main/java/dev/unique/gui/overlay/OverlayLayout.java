package dev.unique.gui.overlay;

/** Reference geometry at 5/8 of the HTML's 1280 × 720 coordinate system. */
public record OverlayLayout(int x, int y, int w, int h, int rail, boolean compact) {
	public record Box(int x, int y, int w, int h) {
		public int right() { return x + w; }
		public int bottom() { return y + h; }
		public boolean contains(double mx, double my) {
			return w > 0 && h > 0 && mx >= x && mx < right() && my >= y && my < bottom();
		}
	}

	public static OverlayLayout of(int width, int height) {
		int w = Math.max(0, Math.min(600, width * 3 / 4));
		int h = Math.max(0, Math.min(Math.round(w * .55f), height - 12));
		boolean compact = w < 360;
		int rail = Math.round(w * 200f / 960);
		return new OverlayLayout((width - w) / 2, (height - h) / 2, w, h, rail, compact);
	}

	public int inset() { return Math.clamp(Math.round(w / 40f), 5, 24); }
	public int corner() { return Math.clamp(Math.round(w / 48f), 7, 20); }
	public int contentX() { return x + rail + inset(); }
	public int contentW() { return Math.max(0, w - rail - 2 * inset()); }
	public int innerTop() { return y + inset(); }
	public int bottom() { return y + h - inset(); }
	public int tabHeight() { return Math.round(w * 36f / 960); }
	public int tabGap() { return Math.max(1, Math.round(w * 4f / 960)); }

	public Box tab(int index) {
		int tabH = tabHeight(), step = tabH + tabGap();
		int first = y + Math.round(w * 72f / 960);
		int last = y + h - inset() - tabH;
		int lower = last - 4 * step;
		int yy = index == 0 ? first : index < 5
			? lower - Math.round(w * 56f / 960) - (4 - index) * step
			: lower + (index - 5) * step;
		int dx = Math.max(3, inset() / 2);
		return new Box(x + dx, Math.max(y, yy), Math.max(0, rail - 2 * dx), tabH);
	}
}
