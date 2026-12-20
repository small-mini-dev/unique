package dev.unique.module;

import dev.unique.setting.BindSetting;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Finds every {@link ModuleInfo} class in {@code dev.unique.module.impl} (and its sub-packages)
 * inside the mod's own files, creates one instance of each and dispatches binds.
 * Works the same in the dev environment and in the built jar.
 */
public final class ModuleManager {
	private static final Logger LOG = LoggerFactory.getLogger("unique");
	private static final String IMPL_PACKAGE = "dev.unique.module.impl";

	private static final Map<Class<? extends Module>, Module> BY_CLASS = new LinkedHashMap<>();
	private static final Map<String, Module> BY_NAME = new LinkedHashMap<>();
	private static final Map<Category, List<Module>> BY_CATEGORY = new EnumMap<>(Category.class);
	private static final Map<Module, Boolean> WAS_DOWN = new LinkedHashMap<>();

	private ModuleManager() {}

	public static void init() {
		for (Category c : Category.values()) BY_CATEGORY.put(c, new ArrayList<>());
		List<String> classNames = scan();
		for (String className : classNames) register(className);
		BY_CATEGORY.values().forEach(list -> list.sort(Comparator.comparing(Module::name)));
		LOG.info("Unique: {} modules in {} categories", BY_CLASS.size(), Category.values().length);
	}

	private static List<String> scan() {
		String folder = IMPL_PACKAGE.replace('.', '/');
		var names = new TreeSet<String>();
		var container = FabricLoader.getInstance().getModContainer("unique").orElseThrow();
		var roots = new LinkedHashSet<>(container.getRootPaths());
		// Loom can expose resources as the mod root and classes as a separate directory.
		var codeSource = ModuleManager.class.getProtectionDomain().getCodeSource();
		if (codeSource != null && codeSource.getLocation().getProtocol().equals("file")) {
			try {
				Path compiled = Path.of(codeSource.getLocation().toURI());
				if (Files.isDirectory(compiled)) roots.add(compiled);
			} catch (URISyntaxException e) {
				LOG.warn("Unique: could not locate the compiled module directory", e);
			}
		}
		for (Path root : roots) {
			Path dir = root.resolve(folder);
			if (!Files.isDirectory(dir)) continue;
			try (Stream<Path> files = Files.walk(dir)) {
				files.map(p -> root.relativize(p).toString().replace('\\', '/'))
					.filter(p -> p.endsWith(".class") && !p.contains("$"))
					.map(p -> p.substring(0, p.length() - ".class".length()).replace('/', '.'))
					.forEach(names::add);
			} catch (IOException e) {
				LOG.error("Unique: could not scan {}", dir, e);
			}
		}
		return List.copyOf(names);
	}

	private static void register(String className) {
		try {
			Class<?> raw = Class.forName(className);
			if (!Module.class.isAssignableFrom(raw) || !raw.isAnnotationPresent(ModuleInfo.class)) return;
			@SuppressWarnings("unchecked")
			Class<? extends Module> type = (Class<? extends Module>) raw;
			Module m = type.getDeclaredConstructor().newInstance();
			m.collectSettings();
			String key = m.name().toLowerCase(Locale.ROOT);
			if (BY_NAME.containsKey(key)) {
				LOG.error("Unique: two modules are named '{}', skipping {}", m.name(), className);
				return;
			}
			BY_CLASS.put(type, m);
			BY_NAME.put(key, m);
			BY_CATEGORY.get(m.category()).add(m);
		} catch (ReflectiveOperationException e) {
			LOG.error("Unique: could not create module {}", className, e);
		}
	}

	public static List<Module> all() {
		return List.copyOf(BY_CLASS.values());
	}

	public static List<Module> in(Category category) {
		return List.copyOf(BY_CATEGORY.get(category));
	}

	public static <T extends Module> T get(Class<T> type) {
		return type.cast(BY_CLASS.get(type));
	}

	public static Module byName(String name) {
		return BY_NAME.get(name.toLowerCase(Locale.ROOT));
	}

	/** Runs at the end of every client tick: binds first, then enabled modules. */
	public static void tick(MinecraftClient client) {
		if (client.player == null) return;
		boolean typing = client.currentScreen != null;
		for (Module m : BY_CLASS.values()) {
			BindSetting bind = m.bind();
			if (bind.isBound() && !typing) {
				boolean down = InputUtil.isKeyPressed(client.getWindow(), bind.key());
				boolean was = WAS_DOWN.getOrDefault(m, false);
				if (bind.mode() == BindSetting.Mode.TOGGLE) {
					if (down && !was) m.toggle();
				} else if (down != was) {
					m.setEnabled(down);
				}
				WAS_DOWN.put(m, down);
			}
			if (m.isEnabled()) m.onTick();
		}
	}
}
