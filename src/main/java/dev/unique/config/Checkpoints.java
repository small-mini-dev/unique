package dev.unique.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.WorldSavePath;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Checkpoints {
	public static final int DEFAULT_COLOR = 0xFF5FE0D8;

	public record Point(String name, int x, int y, int z, int color) {
		public Point(String name, int x, int y, int z) {
			this(name, x, y, z, DEFAULT_COLOR);
		}

		public Point withColor(int newColor) {
			return new Point(name, x, y, z, 0xFF000000 | newColor);
		}

		public int distance(MinecraftClient client) {
			if (client.player == null) return 0;
			return (int) Math.round(Math.hypot(x + .5 - client.player.getX(), z + .5 - client.player.getZ()));
		}
	}

	private static final Logger LOG = LoggerFactory.getLogger("unique");
	private static final Path ROOT = FabricLoader.getInstance().getConfigDir();
	private static final Path FILE = ROOT.resolve("unique/checkpoints.json");
	private static final Map<String, Point> TRACKED = new HashMap<>();
	private static final Map<String, List<Point>> POINTS = new TreeMap<>();
	private static final boolean WRITEABLE = load();

	private Checkpoints() {}

	public static List<Point> list(MinecraftClient client) {
		return POINTS.getOrDefault(key(client), List.of());
	}

	public static Point tracked(MinecraftClient client) {
		return TRACKED.get(key(client));
	}

	public static void toggle(MinecraftClient client, Point point) {
		String key = key(client);
		if (point == null || !POINTS.getOrDefault(key, List.of()).contains(point)) return;
		if (point.equals(TRACKED.get(key))) TRACKED.remove(key);
		else TRACKED.put(key, point);
	}

	public static boolean add(MinecraftClient client, String name) {
		String key = key(client);
		if (!WRITEABLE || !WaypointData.validScope(key) || client.player == null) return false;
		List<Point> points = POINTS.getOrDefault(key, List.of());
		if (points.size() >= WaypointData.MAX_POINTS) return false;
		var pos = client.player.getBlockPos();
		String label = WaypointData.label(name, points.size() + 1);
		if (!WaypointData.validLabel(label) || !WaypointData.validPosition(pos.getX(), pos.getY(), pos.getZ())) return false;
		Point point = new Point(label, pos.getX(), pos.getY(), pos.getZ(), DEFAULT_COLOR);
		List<Point> updated = new ArrayList<>(points);
		updated.add(point);
		if (!writeAll(key, updated)) return false;
		TRACKED.put(key, point);
		return true;
	}

	public static Point setColor(MinecraftClient client, Point point, int color) {
		String key = key(client);
		if (!WRITEABLE || !WaypointData.validScope(key) || point == null) return point;
		List<Point> points = POINTS.getOrDefault(key, List.of());
		int index = points.indexOf(point);
		if (index < 0) return point;
		Point updatedPoint = point.withColor(color);
		if (updatedPoint.equals(point)) return point;
		List<Point> updated = new ArrayList<>(points);
		updated.set(index, updatedPoint);
		if (!writeAll(key, updated)) return point;
		if (point.equals(TRACKED.get(key))) TRACKED.put(key, updatedPoint);
		return updatedPoint;
	}

	private static boolean writeAll(String key, List<Point> updated) {
		var snapshot = new TreeMap<>(POINTS);
		snapshot.put(key, updated);
		try {
			ConfigFiles.checkDirectory(ROOT, FILE.getParent());
			ConfigFiles.write(FILE, ProfileData.GSON.toJson(snapshot));
			POINTS.put(key, List.copyOf(updated));
			return true;
		} catch (IOException e) {
			LOG.warn("Could not save checkpoint", e);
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

	private static boolean load() {
		try {
			ConfigFiles.checkDirectory(ROOT, FILE.getParent());
			var root = ProfileData.parse(ConfigFiles.read(FILE));
			int rejected = 0;
			for (var scope : root.entrySet()) {
				if (!WaypointData.validScope(scope.getKey()) || !scope.getValue().isJsonArray()) {
					rejected++;
					continue;
				}
				var points = new ArrayList<Point>();
				for (var entry : scope.getValue().getAsJsonArray()) {
					if (points.size() == WaypointData.MAX_POINTS) break;
					Point point = readPoint(entry);
					if (point != null) points.add(point);
					else rejected++;
				}
				POINTS.put(scope.getKey(), List.copyOf(points));
			}
			if (rejected > 0) LOG.warn("Skipped {} invalid checkpoint scopes or points", rejected);
			return true;
		} catch (NoSuchFileException e) {
			return true;
		} catch (IOException | RuntimeException e) {
			LOG.warn("Could not load checkpoints; the original file will not be overwritten", e);
			return false;
		}
	}

	private static Point readPoint(JsonElement entry) {
		if (!entry.isJsonObject()) return null;
		var object = entry.getAsJsonObject();
		var name = object.get("name");
		if (name == null || !name.isJsonPrimitive() || !name.getAsJsonPrimitive().isString()
			|| !WaypointData.validLabel(name.getAsString())) return null;
		try {
			int x = integer(object, "x"), y = integer(object, "y"), z = integer(object, "z");
			int color = DEFAULT_COLOR;
			var rawColor = object.get("color");
			if (rawColor != null && rawColor.isJsonPrimitive() && rawColor.getAsJsonPrimitive().isNumber()) {
				color = 0xFF000000 | rawColor.getAsInt();
			}
			return WaypointData.validPosition(x, y, z) ? new Point(name.getAsString(), x, y, z, color) : null;
		} catch (IllegalArgumentException | ArithmeticException e) {
			return null;
		}
	}

	private static int integer(JsonObject object, String field) {
		var value = object.get(field);
		if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
			throw new IllegalArgumentException("Expected checkpoint coordinate: " + field);
		}
		return value.getAsBigDecimal().intValueExact();
	}
}
