package dev.unique.module;

import com.google.gson.JsonObject;
import dev.unique.setting.BindSetting;
import dev.unique.setting.Setting;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.MinecraftClient;

/**
 * Base for every module. A module is a class with {@link ModuleInfo} and setting fields:
 *
 * <pre>{@code
 * @ModuleInfo(name = "Zoom", category = Category.WORLD, key = GLFW.GLFW_KEY_C)
 * public class Zoom extends Module {
 *     final NumberSetting factor = new NumberSetting("Factor", 4, 2, 10, 0.5);
 * }
 * }</pre>
 *
 * The bind, the overlay entry, the module-list line and profile saving come from here.
 */
public abstract class Module {
	protected static final MinecraftClient mc = MinecraftClient.getInstance();

	private final ModuleInfo info;
	private final BindSetting bind;
	private final List<Setting<?>> settings = new ArrayList<>();
	private boolean enabled;

	protected Module() {
		info = getClass().getAnnotation(ModuleInfo.class);
		if (info == null) {
			throw new IllegalStateException(getClass().getName() + " extends Module but has no @ModuleInfo");
		}
		bind = new BindSetting("Bind", info.key());
	}

	/**
	 * Called by ModuleManager once the subclass fields exist. Collects every Setting field,
	 * superclass fields first, in the order they are written in the source.
	 */
	final void collectSettings() {
		settings.clear();
		List<Class<?>> chain = new ArrayList<>();
		for (Class<?> c = getClass(); c != Module.class; c = c.getSuperclass()) chain.add(c);
		Collections.reverse(chain);
		for (Class<?> c : chain) {
			for (Field f : c.getDeclaredFields()) {
				if (Modifier.isStatic(f.getModifiers()) || !Setting.class.isAssignableFrom(f.getType())) continue;
				try {
					f.setAccessible(true);
					Setting<?> s = (Setting<?>) f.get(this);
					if (s != null) settings.add(s);
				} catch (IllegalAccessException e) {
					throw new IllegalStateException("Cannot read setting " + c.getSimpleName() + "." + f.getName(), e);
				}
			}
		}
		if (info.enabledByDefault()) setEnabled(true);
	}

	public String name() {
		return info.name();
	}

	public Category category() {
		return info.category();
	}

	public String description() {
		return info.description();
	}

	public boolean hiddenInList() {
		return info.hiddenInList();
	}

	public BindSetting bind() {
		return bind;
	}

	/** Settings drawn in the overlay. The bind is listed separately, above them. */
	public List<Setting<?>> settings() {
		return Collections.unmodifiableList(settings);
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void toggle() {
		setEnabled(!enabled);
	}

	public void setEnabled(boolean on) {
		if (on == enabled) return;
		enabled = on;
		if (on) onEnable();
		else onDisable();
	}

	protected void onEnable() {}

	protected void onDisable() {}

	/** Called every client tick while enabled. */
	public void onTick() {}

	public JsonObject save() {
		JsonObject o = new JsonObject();
		o.addProperty("enabled", enabled);
		o.add("bind", bind.toJson());
		JsonObject values = new JsonObject();
		for (Setting<?> s : settings) values.add(s.name(), s.toJson());
		o.add("settings", values);
		return o;
	}

	public void load(JsonObject o) {
		if (o == null) return;
		if (o.has("bind")) bind.fromJson(o.get("bind"));
		if (o.has("settings") && o.get("settings").isJsonObject()) {
			JsonObject values = o.getAsJsonObject("settings");
			for (Setting<?> s : settings) s.fromJson(values.get(s.name()));
		}
		if (o.has("enabled")) setEnabled(o.get("enabled").getAsBoolean());
	}
}
