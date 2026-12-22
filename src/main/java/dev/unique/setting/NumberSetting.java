package dev.unique.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** Drawn as a tuning row in the overlay: the whole row is the slider. */
public class NumberSetting extends Setting<Double> {
	private final double min;
	private final double max;
	private final double step;

	public NumberSetting(String name, double defaultValue, double min, double max, double step) {
		super(name, defaultValue);
		this.min = min;
		this.max = max;
		this.step = step;
	}

	@Override
	public void set(Double v) {
		double snapped = Math.round(v / step) * step;
		value = Math.max(min, Math.min(max, snapped));
	}

	public double step() {
		return step;
	}

	/** 0..1 position for drawing. */
	public double fraction() {
		return (value - min) / (max - min);
	}

	public void setFraction(double f) {
		set(min + Math.max(0, Math.min(1, f)) * (max - min));
	}

	public int asInt() {
		return (int) Math.round(value);
	}

	public float asFloat() {
		return value.floatValue();
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(value);
	}

	@Override
	public void fromJson(JsonElement json) {
		if (json != null && json.isJsonPrimitive()) set(json.getAsDouble());
	}
}
