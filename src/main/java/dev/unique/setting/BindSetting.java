package dev.unique.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Every module gets one of these automatically (see Module). Toggle flips the module on press;
 * Hold keeps it on only while the key is down.
 */
public class BindSetting extends Setting<Integer> {
	public enum Mode { TOGGLE, HOLD }

	public static final int NONE = -1;

	private Mode mode = Mode.TOGGLE;

	public BindSetting(String name, int defaultKey) {
		super(name, defaultKey);
	}

	public int key() {
		return value;
	}

	public boolean isBound() {
		return value != NONE;
	}

	public Mode mode() {
		return mode;
	}

	public void setMode(Mode mode) {
		this.mode = mode;
	}

	@Override
	public JsonElement toJson() {
		JsonObject o = new JsonObject();
		o.addProperty("key", value);
		o.addProperty("mode", mode.name());
		return o;
	}

	@Override
	public void fromJson(JsonElement json) {
		if (json == null || !json.isJsonObject()) return;
		JsonObject o = json.getAsJsonObject();
		if (o.has("key")) value = o.get("key").getAsInt();
		if (o.has("mode")) {
			try {
				mode = Mode.valueOf(o.get("mode").getAsString());
			} catch (IllegalArgumentException ignored) {
				mode = Mode.TOGGLE;
			}
		}
	}
}
