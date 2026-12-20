package dev.unique.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.unique.module.Module;
import dev.unique.module.ModuleManager;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Profiles live in config/unique/profiles/&lt;name&gt;.json, one object per module. */
public final class ProfileManager {
	private static final Logger LOG = LoggerFactory.getLogger("unique");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("unique/profiles");

	private static String current = "default";

	private ProfileManager() {}

	public static String current() {
		return current;
	}

	public static void save(String name) {
		JsonObject root = new JsonObject();
		for (Module m : ModuleManager.all()) root.add(m.name(), m.save());
		try {
			Files.createDirectories(DIR);
			Files.writeString(DIR.resolve(name + ".json"), GSON.toJson(root), StandardCharsets.UTF_8);
			current = name;
		} catch (IOException e) {
			LOG.error("Unique: could not save profile {}", name, e);
		}
	}

	public static void load(String name) {
		Path file = DIR.resolve(name + ".json");
		if (!Files.exists(file)) return;
		try {
			JsonObject root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
			for (Module m : ModuleManager.all()) {
				if (root.has(m.name()) && root.get(m.name()).isJsonObject()) m.load(root.getAsJsonObject(m.name()));
			}
			current = name;
		} catch (IOException | RuntimeException e) {
			LOG.error("Unique: could not load profile {}", name, e);
		}
	}
}
