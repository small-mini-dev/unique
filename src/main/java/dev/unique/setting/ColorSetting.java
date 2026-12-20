package dev.unique.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** ARGB color. Defaults should come from the palette in docs/visual-base.md. */
public class ColorSetting extends Setting<Integer> {
	public ColorSetting(String name, int argb) {
		super(name, argb);
	}

	public int argb() {
		return value;
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(String.format("#%08X", value));
	}

	@Override
	public void fromJson(JsonElement json) {
		if (json == null || !json.isJsonPrimitive()) return;
		String s = json.getAsString().replace("#", "");
		try {
			value = (int) Long.parseLong(s, 16);
		} catch (NumberFormatException ignored) {
			// keep the current color when a profile has a broken value
		}
	}
}
