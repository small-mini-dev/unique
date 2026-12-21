package dev.unique.config;

final class WaypointData {
	private static final int HORIZONTAL_LIMIT = 30_000_000;
	// Signed Y range representable by Minecraft's packed block position.
	private static final int VERTICAL_LIMIT = 2_048;
	static final int MAX_POINTS = 128;
	private static final int LABEL_LENGTH = 32;

	private WaypointData() {}

	static boolean validScope(String scope) {
		if (scope == null || scope.codePoints().anyMatch(Character::isISOControl)) return false;
		int separator = scope.lastIndexOf('|');
		int start = scope.startsWith("local:") ? 6 : scope.startsWith("remote:") ? 7 : -1;
		return start >= 0 && separator > start && scope.substring(separator + 1).matches("[a-z0-9_.-]+:[a-z0-9/_.-]+");
	}

	static boolean validPosition(int x, int y, int z) {
		return x >= -HORIZONTAL_LIMIT && x < HORIZONTAL_LIMIT && z >= -HORIZONTAL_LIMIT && z < HORIZONTAL_LIMIT
			&& y >= -VERTICAL_LIMIT && y < VERTICAL_LIMIT;
	}

	static boolean validLabel(String name) {
		return name != null && !name.isBlank() && name.codePointCount(0, name.length()) <= LABEL_LENGTH
			&& name.codePoints().noneMatch(c -> Character.isISOControl(c) || c >= 0xd800 && c <= 0xdfff);
	}

	static String label(String name, int number) {
		if (name == null || name.isBlank()) return "Point " + number;
		String trimmed = name.strip();
		return trimmed.substring(0, trimmed.offsetByCodePoints(0,
			Math.min(LABEL_LENGTH, trimmed.codePointCount(0, trimmed.length()))));
	}
}
