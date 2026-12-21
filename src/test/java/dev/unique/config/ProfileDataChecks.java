package dev.unique.config;

import com.google.gson.JsonParseException;

/** Executes the config parser without instantiating the game. */
public final class ProfileDataChecks {
	public static void main(String[] args) {
		var defaults = ProfileData.parse("""
			{"HUD":{"enabled":true,"bind":{"key":-1,"mode":"TOGGLE"},"settings":{"Scale":1,"Opacity":1}}}
			""");
		var legacy = ProfileData.parse("""
			{"HUD":{"settings":{"Scale":1.25}},"Removed":{"enabled":true}}
			""");
		var normalized = ProfileData.complete(defaults, legacy);
		var hud = normalized.getAsJsonObject("HUD");
		var settings = hud.getAsJsonObject("settings");
		require(hud.get("enabled").getAsBoolean(), "default enabled state not retained");
		require(settings.get("Scale").getAsDouble() == 1.25, "stored scale not retained");
		require(settings.get("Opacity").getAsDouble() == 1, "missing opacity not completed");
		require(!legacy.getAsJsonObject("HUD").has("enabled"), "legacy data mutated");
		require(defaults.getAsJsonObject("HUD").getAsJsonObject("settings").get("Scale").getAsInt() == 1, "defaults mutated");
		var hold = ProfileData.parse("""
			{"HUD":{"enabled":true,"bind":{"key":82,"mode":"HOLD"}}}
			""");
		require(!ProfileData.complete(defaults, hold).getAsJsonObject("HUD").get("enabled").getAsBoolean(), "transient Hold was saved");
		for (String bad : new String[]{"", "{", "[]", "{} {}", "{/*comment*/}", "{\"HUD\":{\"enabled\":\"maybe\"}}",
			"{\"HUD\":{\"bind\":{\"key\":999}}}", "{\"HUD\":{\"settings\":{\"Scale\":1e999}}}"}) {
			try {
				ProfileData.complete(defaults, ProfileData.parse(bad));
				throw new AssertionError("accepted " + bad);
			} catch (JsonParseException expected) { }
		}
		System.out.println("Profile-data checks passed");
	}

	private static void require(boolean condition, String detail) {
		if (!condition) throw new AssertionError(detail);
	}
}
