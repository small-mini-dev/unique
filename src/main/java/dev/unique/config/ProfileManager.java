package dev.unique.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.unique.module.Module;
import dev.unique.module.ModuleManager;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Profiles live in config/unique/profiles/<name>.json, one object per module. */
public final class ProfileManager {
	private static final Logger LOG = LoggerFactory.getLogger("unique");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("unique/profiles");
	private static final Path ACTIVE = DIR.resolve(".active");
	private static String current = "default";

	private ProfileManager() {}

	public static String current() {
		return current;
	}

	public static void init() {
		try {
			if (Files.isRegularFile(ACTIVE) && load(Files.readString(ACTIVE).strip())) return;
		} catch (IOException e) {
			LOG.warn("Could not read the active profile", e);
		}
		load("default");
	}

	public static List<String> profiles() {
		if (!Files.isDirectory(DIR)) return List.of("default");
		try (var files = Files.list(DIR)) {
			var names = new ArrayList<>(files.filter(Files::isRegularFile).map(path -> path.getFileName().toString())
				.filter(file -> file.endsWith(".json")).map(file -> file.substring(0, file.length() - 5))
				.filter(ProfileManager::validName).sorted(String.CASE_INSENSITIVE_ORDER).toList());
			if (!names.contains(current)) names.addFirst(current);
			return List.copyOf(names);
		} catch (IOException e) {
			LOG.warn("Could not list profiles", e);
			return List.of(current);
		}
	}

	public static boolean validName(String name) {
		return name.matches("[A-Za-z0-9][A-Za-z0-9 _-]{0,31}") && !name.endsWith(" ");
	}

	public static boolean save(String name) {
		if (!validName(name)) return false;
		JsonObject root = new JsonObject();
		for (Module m : ModuleManager.all()) root.add(m.name(), m.save());
		try {
			write(DIR.resolve(name + ".json"), GSON.toJson(root));
			select(name);
			return true;
		} catch (IOException e) {
			LOG.error("Could not save profile {}", name, e);
			return false;
		}
	}

	public static boolean load(String name) {
		if (!validName(name)) return false;
		Path file = DIR.resolve(name + ".json");
		if (!Files.isRegularFile(file)) return false;
		JsonObject previous = new JsonObject();
		for (Module m : ModuleManager.all()) previous.add(m.name(), m.save());
		try {
			JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
			apply(root);
			select(name);
			return true;
		} catch (IOException | RuntimeException e) {
			apply(previous);
			LOG.error("Could not load profile {}", name, e);
			return false;
		}
	}

	public static JsonObject preview(String name) {
		if (!validName(name)) return new JsonObject();
		if (name.equals(current)) {
			var state = new JsonObject();
			for (Module module : ModuleManager.all()) state.add(module.name(), module.save());
			return state;
		}
		try {
			return JsonParser.parseString(Files.readString(DIR.resolve(name + ".json"))).getAsJsonObject();
		} catch (IOException | RuntimeException e) {
			return new JsonObject();
		}
	}

	private static void apply(JsonObject root) {
		for (Module m : ModuleManager.all()) {
			if (root.has(m.name()) && root.get(m.name()).isJsonObject()) m.load(root.getAsJsonObject(m.name()));
		}
	}

	private static void select(String name) {
		current = name;
		try {
			write(ACTIVE, name);
		} catch (IOException e) {
			LOG.warn("Could not remember the active profile", e);
		}
	}

	static void write(Path file, String text) throws IOException {
		Files.createDirectories(file.getParent());
		Path temp = Files.createTempFile(file.getParent(), ".unique-", ".tmp");
		try {
			Files.writeString(temp, text, StandardCharsets.UTF_8);
			try {
				Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
			}
		} finally {
			Files.deleteIfExists(temp);
		}
	}
}
