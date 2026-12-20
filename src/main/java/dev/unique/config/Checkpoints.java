package dev.unique.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.WorldSavePath;
import org.slf4j.LoggerFactory;

public final class Checkpoints {
	public record Point(String name, int x, int y, int z) {
		public int distance(MinecraftClient client) {
			if (client.player == null) return 0;
			return (int) Math.round(Math.hypot(x + .5 - client.player.getX(), z + .5 - client.player.getZ()));
		}
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("unique/checkpoints.json");
	private static final Map<String, Point> TRACKED = new HashMap<>();
	private static final Map<String, List<Point>> POINTS = load();

	private Checkpoints() {}

	public static List<Point> list(MinecraftClient client) {
		return List.copyOf(POINTS.getOrDefault(key(client), List.of()));
	}

	public static Point tracked(MinecraftClient client) {
		return TRACKED.get(key(client));
	}

	public static void toggle(MinecraftClient client, Point point) {
		String key = key(client);
		if (!POINTS.getOrDefault(key, List.of()).contains(point)) return;
		if (point.equals(TRACKED.get(key))) TRACKED.remove(key);
		else TRACKED.put(key, point);
	}

	public static boolean add(MinecraftClient client, String name) {
		String key = key(client);
		if (key.isEmpty() || client.player == null) return false;
		List<Point> points = POINTS.computeIfAbsent(key, k -> new ArrayList<>());
		if (points.size() >= 128) return false;
		var pos = client.player.getBlockPos();
		String label = name.isBlank() ? "Point " + (points.size() + 1) : name.strip();
		Point point = new Point(label.substring(0, Math.min(32, label.length())), pos.getX(), pos.getY(), pos.getZ());
		points.add(point);
		try {
			ProfileManager.write(FILE, GSON.toJson(POINTS));
			TRACKED.put(key, point);
			return true;
		} catch (IOException e) {
			points.removeLast();
			LoggerFactory.getLogger("unique").warn("Could not save checkpoint", e);
			return false;
		}
	}

	private static String key(MinecraftClient client) {
		if (client.world == null) return "";
		String world;
		if (client.getServer() != null) {
			world = "local:" + client.getServer().getSavePath(WorldSavePath.ROOT).toAbsolutePath().normalize();
		} else if (client.getCurrentServerEntry() != null) {
			world = "remote:" + client.getCurrentServerEntry().address;
		} else return "";
		return world + "|" + client.world.getRegistryKey().getValue();
	}

	private static Map<String, List<Point>> load() {
		if (!Files.isRegularFile(FILE)) return new HashMap<>();
		try {
			var type = new TypeToken<Map<String, List<Point>>>() {}.getType();
			Map<String, List<Point>> read = GSON.fromJson(Files.readString(FILE), type);
			if (read != null) {
				read.replaceAll((key, points) -> points == null ? new ArrayList<>() : new ArrayList<>(points.stream()
					.filter(point -> point != null && point.name() != null && !point.name().isBlank() && point.name().length() <= 32)
					.limit(128).toList()));
				return read;
			}
		} catch (IOException | RuntimeException e) {
			LoggerFactory.getLogger("unique").warn("Could not load checkpoints", e);
		}
		return new HashMap<>();
	}
}
