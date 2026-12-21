package dev.unique.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import dev.unique.module.Module;
import dev.unique.module.ModuleManager;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Profiles live in config/unique/profiles/<name>.json, one object per module. */
public final class ProfileManager {
	public enum Result {
		OK(""), INVALID_NAME("Invalid config name"), NOT_FOUND("Config not found"),
		CORRUPT("Invalid config data"), IO_ERROR("Could not read or write config"),
		APPLY_FAILED("Could not apply config"), SELECTION_FAILED("Could not remember the active config"),
		SAVED_NOT_SELECTED("Config saved, but not selected");

		private final String message;

		Result(String message) { this.message = message; }
		public String message() { return message; }
		public boolean ok() { return this == OK; }
	}

	private static final Logger LOG = LoggerFactory.getLogger("unique");
	private static final Path ROOT = FabricLoader.getInstance().getConfigDir();
	private static final Path DIR = ROOT.resolve("unique/profiles");
	private static final Path ACTIVE = DIR.resolve(".active");
	private static String current = "default";
	private static JsonObject defaults;
	private static boolean autoSave;

	private ProfileManager() {}

	public static String current() { return current; }

	public static void init() {
		if (defaults != null) return;
		defaults = snapshot();
		try {
			checkDirectory();
			if (loadResult(ConfigFiles.read(ACTIVE).strip()) == Result.OK) return;
		} catch (NoSuchFileException ignored) {
			// No previously selected profile; try the default.
		} catch (IOException e) {
			LOG.warn("Could not read the active profile", e);
		}
		Result result = loadResult("default");
		// Do not replace a corrupt or unreadable default with an empty state at shutdown.
		autoSave = result == Result.OK || result == Result.NOT_FOUND;
	}

	public static void saveOnExit() {
		if (autoSave) saveResult(current);
	}

	public static List<String> profiles() {
		try {
			checkDirectory();
			if (!Files.isDirectory(DIR, LinkOption.NOFOLLOW_LINKS)) return List.of(current);
			try (var files = Files.list(DIR)) {
				var names = new ArrayList<>(files.filter(path -> Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
					.map(path -> path.getFileName().toString()).filter(file -> file.endsWith(".json"))
					.map(file -> file.substring(0, file.length() - 5)).filter(ProfileManager::validName)
					.sorted(String.CASE_INSENSITIVE_ORDER).toList());
				if (!names.contains(current)) names.addFirst(current);
				return List.copyOf(names);
			}
		} catch (IOException e) {
			LOG.warn("Could not list profiles", e);
			return List.of(current);
		}
	}

	public static boolean validName(String name) { return ConfigFiles.validName(name); }
	public static boolean save(String name) { return saveResult(name).ok(); }
	public static boolean load(String name) { return loadResult(name).ok(); }

	public static Result saveResult(String name) {
		if (!validName(name)) return Result.INVALID_NAME;
		try {
			checkDirectory();
			JsonObject state = ProfileData.complete(defaults(), snapshot());
			ConfigFiles.write(ConfigFiles.profile(DIR, name), ProfileData.GSON.toJson(state));
		} catch (IOException | RuntimeException e) {
			LOG.error("Could not save profile {}", name, e);
			return Result.IO_ERROR;
		}
		return select(name) ? Result.OK : Result.SAVED_NOT_SELECTED;
	}

	public static Result loadResult(String name) {
		if (!validName(name)) return Result.INVALID_NAME;
		JsonObject next;
		try {
			checkDirectory();
			next = ProfileData.complete(defaults(), ProfileData.parse(ConfigFiles.read(ConfigFiles.profile(DIR, name))));
		} catch (NoSuchFileException e) {
			return Result.NOT_FOUND;
		} catch (JsonParseException e) {
			LOG.warn("Invalid data in profile {}", name, e);
			return Result.CORRUPT;
		} catch (IOException e) {
			LOG.warn("Could not read profile {}", name, e);
			return Result.IO_ERROR;
		}
		JsonObject previous = snapshot();
		try {
			apply(next);
		} catch (RuntimeException e) {
			rollback(previous);
			LOG.error("Could not apply profile {}", name, e);
			return Result.APPLY_FAILED;
		}
		if (select(name)) return Result.OK;
		rollback(previous);
		return Result.SELECTION_FAILED;
	}

	public static JsonObject preview(String name) {
		if (!validName(name)) return new JsonObject();
		try {
			if (name.equals(current)) return ProfileData.complete(defaults(), snapshot());
			checkDirectory();
			return ProfileData.complete(defaults(), ProfileData.parse(ConfigFiles.read(ConfigFiles.profile(DIR, name))));
		} catch (IOException | RuntimeException e) {
			return new JsonObject();
		}
	}

	private static JsonObject defaults() { return defaults == null ? snapshot() : defaults; }

	private static JsonObject snapshot() {
		JsonObject state = new JsonObject();
		for (Module module : ModuleManager.all()) state.add(module.name(), module.save());
		return state;
	}

	private static void apply(JsonObject root) {
		for (Module module : ModuleManager.all()) module.load(root.getAsJsonObject(module.name()));
	}

	private static void rollback(JsonObject previous) {
		for (Module module : ModuleManager.all()) {
			try {
				module.load(previous.getAsJsonObject(module.name()));
			} catch (RuntimeException e) {
				LOG.error("Could not restore module {} after profile error", module.name(), e);
			}
		}
	}

	private static boolean select(String name) {
		try {
			checkDirectory();
			if (!(Files.isRegularFile(ACTIVE, LinkOption.NOFOLLOW_LINKS) && ConfigFiles.read(ACTIVE).strip().equals(name))) {
				ConfigFiles.write(ACTIVE, name);
			}
			current = name;
			autoSave = true;
			return true;
		} catch (IOException e) {
			LOG.warn("Could not remember the active profile", e);
			return false;
		}
	}

	private static void checkDirectory() throws IOException {
		ConfigFiles.checkDirectory(ROOT, DIR);
	}
}
