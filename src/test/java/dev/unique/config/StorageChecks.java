package dev.unique.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

/** Runs on Java 21 without Minecraft or any third-party dependencies. */
public final class StorageChecks {
	public static void main(String[] args) throws IOException {
		for (String valid : new String[]{"default", "PVP 2", "LPT teams", "NUL-1", "1_2"}) {
			require(ConfigFiles.validName(valid), "rejected " + valid);
		}
		for (String invalid : new String[]{null, "", "..", "../test", "name/other", "name\\other", "NUL", "com7", "lpt1", "aux", "CON", "name.", "name ", "path:other", "x".repeat(33)}) {
			require(!ConfigFiles.validName(invalid), "accepted " + invalid);
		}
		Path root = Files.createTempDirectory("unique-storage-checks");
		try {
			Path dir = root.resolve("unique/profiles");
			Path profile = ConfigFiles.profile(dir, "Profile");
			ConfigFiles.checkDirectory(root, dir);
			ConfigFiles.write(profile, "old");
			ConfigFiles.write(profile, "new");
			require(ConfigFiles.read(profile).equals("new"), "replacement failed");
			Path obstructed = Files.createDirectory(dir.resolve("obstructed.json"));
			Files.writeString(obstructed.resolve("retained"), "original");
			try {
				ConfigFiles.write(obstructed, "lose me");
				throw new AssertionError("overwrote a directory");
			} catch (IOException expected) {
				require(Files.readString(obstructed.resolve("retained")).equals("original"), "failed write changed data");
			}
			try (var files = Files.list(dir)) {
				require(files.noneMatch(path -> path.getFileName().toString().endsWith(".tmp")), "temporary file leaked");
			}
			if (FileSeparator.posix()) {
				Path redirected = Files.createSymbolicLink(dir.resolve("redirect.json"), profile);
				try {
					ConfigFiles.read(redirected);
					throw new AssertionError("read through a symlink");
				} catch (IOException expected) { }
				try {
					ConfigFiles.write(redirected, "wrong");
					throw new AssertionError("wrote through a symlink");
				} catch (IOException expected) { }
				require(ConfigFiles.read(profile).equals("new"), "redirect targeted an existing profile");
			}
		} finally {
			try (var files = Files.walk(root)) {
				for (Path file : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(file);
			}
		}
		require(WaypointData.validScope("local:/test|minecraft:overworld"), "local scope rejected");
		require(WaypointData.validScope("remote:example.org:25565|minecraft:the_nether"), "server scope rejected");
		require(!WaypointData.validScope("remote:|minecraft:overworld"), "missing server accepted");
		require(!WaypointData.validScope(""), "accepted missing world/dimension");
		require(WaypointData.validPosition(0, -64, 0), "normal position rejected");
		require(!WaypointData.validPosition(Integer.MAX_VALUE, 0, 0), "overflowing position accepted");
		require(!WaypointData.validPosition(0, 2048, 0), "invalid Y accepted");
		require(WaypointData.label(null, 2).equals("Point 2"), "unnamed point did not get a label");
		require(WaypointData.label("x".repeat(31) + "🐈z", 1).endsWith("🐈"), "label split a code point");
		require(!WaypointData.validLabel("bad\nname"), "multiline name accepted");
		System.out.println("Storage checks passed");
	}

	private static void require(boolean condition, String detail) {
		if (!condition) throw new AssertionError(detail);
	}

	private static class FileSeparator {
		private static boolean posix() { return java.io.File.separatorChar == '/'; }
	}
}
