package dev.unique.setting;

import com.google.gson.JsonElement;
import java.util.function.BooleanSupplier;

/**
 * A value the overlay can draw and a profile can save.
 * Declare settings as fields of a module; Module picks them up in declaration order.
 */
public abstract class Setting<T> {
	private final String name;
	private final T defaultValue;
	protected T value;
	private BooleanSupplier visible = () -> true;

	protected Setting(String name, T defaultValue) {
		this.name = name;
		this.defaultValue = defaultValue;
		this.value = defaultValue;
	}

	public String name() {
		return name;
	}

	public T get() {
		return value;
	}

	public void set(T value) {
		this.value = value;
	}

	public void reset() {
		this.value = defaultValue;
	}

	/** Show this setting only while the condition holds, e.g. {@code .visibleWhen(() -> style.is("Corners"))}. */
	@SuppressWarnings("unchecked")
	public <S extends Setting<T>> S visibleWhen(BooleanSupplier condition) {
		this.visible = condition;
		return (S) this;
	}

	public boolean isVisible() {
		return visible.getAsBoolean();
	}

	public abstract JsonElement toJson();

	public abstract void fromJson(JsonElement json);
}
