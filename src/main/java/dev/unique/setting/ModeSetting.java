package dev.unique.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.List;

public class ModeSetting extends Setting<String> {
	private final List<String> modes;

	public ModeSetting(String name, String defaultValue, String... modes) {
		super(name, defaultValue);
		this.modes = List.of(modes);
		if (!this.modes.contains(defaultValue)) {
			throw new IllegalArgumentException(name + ": default '" + defaultValue + "' is not one of " + this.modes);
		}
	}

	public boolean is(String mode) {
		return value.equals(mode);
	}

	public List<String> modes() {
		return modes;
	}

	public void cycle(int direction) {
		int i = Math.floorMod(modes.indexOf(value) + direction, modes.size());
		value = modes.get(i);
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(value);
	}

	@Override
	public void fromJson(JsonElement json) {
		if (json != null && json.isJsonPrimitive() && modes.contains(json.getAsString())) value = json.getAsString();
	}
}
