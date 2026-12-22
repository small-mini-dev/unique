package dev.unique.gui.title;

/** Logical GUI coordinates, with the approved 1280×720 stage as the sizing reference. */
public record TitleLayout(float scale, int left, int logoY, int menuY, int menuWidth,
		int playHeight, int rowHeight, int gap, int footerY, int newsX, int newsTop,
		int newsWidth, int newsBottom) {
	public int px(float referencePixels) {
		return Math.max(1, Math.round(referencePixels * scale));
	}

	public static TitleLayout fit(int width, int height, double guiScale) {
		return fit(width, height, guiScale, 1f);
	}

	public static TitleLayout fit(int width, int height, double guiScale, float buttonScale) {
		// Respect physical readability on small windows regardless of Minecraft's GUI scale.
		float fit = Math.min(width / 1280f, height / 720f) * 0.85f;
		float minimum = .62f / (float) Math.max(1, guiScale);
		float scale = Math.max(fit, Math.min(minimum, Math.min(width / 575f, height / 460f)));
		int margin = Math.max(1, Math.round(16 * scale));
		int left = Math.max(margin, Math.round(88 * scale));
		int right = Math.max(margin, Math.round(56 * scale));
		int columnGap = Math.max(3, Math.round(36 * scale));
		int newsMinimum = Math.max(1, Math.round(188 * scale));
		int menuWidth = Math.max(1, Math.min(Math.round(288 * scale * buttonScale), width - left - right - columnGap - newsMinimum));
		int newsWidth = Math.max(1, Math.min(Math.round(376 * scale), width - right - left - menuWidth - columnGap));
		int newsX = width - right - newsWidth;
		int rowGap = Math.max(1, Math.round(8 * scale * buttonScale));
		int playHeight = Math.max(1, Math.round(60 * scale * buttonScale));
		int rowHeight = Math.max(1, Math.round(48 * scale * buttonScale));
		int menuHeight = playHeight + 3 * (rowHeight + rowGap);
		int logoHeight = Math.max(1, Math.round(96 * scale));
		int titleGap = Math.max(1, Math.round(32 * scale));
		int footerY = height - Math.max(1, Math.round(68 * scale));
		int logoY = Math.max(margin,
			Math.min(Math.round(124 * scale), footerY - margin - menuHeight - titleGap - logoHeight));
		int menuY = logoY + logoHeight + titleGap;
		return new TitleLayout(scale, left, logoY, menuY, menuWidth, playHeight, rowHeight, rowGap, footerY,
			newsX, margin, newsWidth, height - Math.max(1, Math.round(52 * scale)));
	}
}
