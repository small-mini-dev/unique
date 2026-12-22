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
	private static final Map<Module, BindInput> BINDS = new LinkedHashMap<>();
	private static final Map<Module, HoldState> HOLDS = new LinkedHashMap<>();
	private static boolean initialized;

	private ModuleManager() {}

	public static void init() {
		if (initialized) return;
		initialized = true;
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
			try {
				names.addAll(ModuleClasses.fromRoot(root, folder));
			} catch (IOException | java.io.UncheckedIOException e) {
				LOG.error("Unique: could not scan {}", root.resolve(folder), e);
			}
		}
		return List.copyOf(names);
	}

	private static void register(String className) {
		try {
			Class<?> raw = Class.forName(className, false, ModuleManager.class.getClassLoader());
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
			BINDS.put(m, new BindInput());
			HOLDS.put(m,new HoldState());
		} catch (ReflectiveOperationException | LinkageError e) {
			LOG.error("Unique: could not create module {}", className, e);
		}
	}

	public static List<Module> all() {
		return List.copyOf(BY_CLASS.values());
	}

	public static List<Module> in(Category category) {
		return List.copyOf(BY_CATEGORY.getOrDefault(category, List.of()));
	}

	public static <T extends Module> T get(Class<T> type) {
		return type.cast(BY_CLASS.get(type));
	}

	public static Module byName(String name) {
		return BY_NAME.get(name.toLowerCase(Locale.ROOT));
	}

	/** Runs at the end of every client tick: binds first, then enabled modules. */
	public static void tick(MinecraftClient client) {
		boolean inGame = client.player != null;
		boolean allowed = inGame && client.currentScreen == null && client.isWindowFocused();
		for (Module module : BY_CLASS.values()) {
			BindSetting bind = module.bind();
			boolean down = allowed && bind.isBound() && InputUtil.isKeyPressed(client.getWindow(), bind.key());
			switch (BINDS.get(module).update(bind.key(), bind.mode() == BindSetting.Mode.HOLD, allowed, down)) {
				case TOGGLE -> module.toggle();
				case HOLD -> module.setEnabled(HOLDS.get(module).hold(module.isEnabled()));
				case RELEASE -> module.setEnabled(HOLDS.get(module).release(module.isEnabled()));
				case NONE -> { }
			}
			if (inGame && module.isEnabled()) module.onTick();
		}
	}
}
