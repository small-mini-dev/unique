package dev.unique.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;

/** Strict JSON reads, and non-mutating completion of legacy snapshots from current defaults. */
final class ProfileData {
	static final Gson GSON = new GsonBuilder().setPrettyPrinting().setStrictness(Strictness.STRICT).create();

	private ProfileData() {}

	static JsonObject parse(String text) {
		JsonElement root = GSON.fromJson(text, JsonElement.class);
		if (root == null || !root.isJsonObject()) throw new JsonParseException("Expected a JSON object");
		return root.getAsJsonObject();
	}

	static JsonObject complete(JsonObject defaults, JsonObject loaded) {
		JsonObject result = merge(defaults, loaded, "");
		for (var module : result.entrySet()) {
			JsonObject values = module.getValue().getAsJsonObject();
			JsonObject bind = values.getAsJsonObject("bind");
			int key;
			try {
				key = bind.get("key").getAsBigDecimal().intValueExact();
			} catch (ArithmeticException | NumberFormatException e) {
				throw invalid(module.getKey() + ".bind.key");
			}
			if (key != -1 && (key < 32 || key > 348)) throw invalid(module.getKey() + ".bind.key");
			switch (bind.get("mode").getAsString()) {
				case "TOGGLE" -> { }
				case "HOLD" -> values.addProperty("enabled", false); // A held key is not persisted state.
				default -> throw invalid(module.getKey() + ".bind.mode");
			}
		}
		return result;
	}

	private static JsonObject merge(JsonObject defaults, JsonObject loaded, String prefix) {
		JsonObject out = defaults.deepCopy();
		for (var entry : defaults.entrySet()) {
			String key = entry.getKey();
			if (!loaded.has(key)) continue;
			String path = prefix + key;
			JsonElement initial = entry.getValue(), saved = loaded.get(key);
			if (initial.isJsonObject() && saved.isJsonObject()) {
				out.add(key, merge(initial.getAsJsonObject(), saved.getAsJsonObject(), path + "."));
			} else if (initial.isJsonPrimitive() && saved.isJsonPrimitive()) {
				var expect = initial.getAsJsonPrimitive();
				var found = saved.getAsJsonPrimitive();
				if ((expect.isBoolean() && !found.isBoolean()) || (expect.isString() && !found.isString())
					|| (expect.isNumber() && (!found.isNumber() || !Double.isFinite(found.getAsDouble())))) {
					throw invalid(path);
				}
				out.add(key, saved);
			} else throw invalid(path);
		}
		return out;
	}

	private static JsonParseException invalid(String field) {
		return new JsonParseException("Invalid field: " + field);
	}
}
