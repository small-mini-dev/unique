package dev.unique.module;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Enumerates top-level class files in a Fabric mod root (directory or mounted JAR). */
final class ModuleClasses {
	private ModuleClasses() {}

	static List<String> fromRoot(Path root, String folder) throws IOException {
		Path dir = root.resolve(folder);
		if (!Files.isDirectory(dir)) return List.of();
		try (var files = Files.walk(dir)) {
			return files.filter(Files::isRegularFile)
				.map(path -> root.relativize(path).toString().replace('\\', '/'))
				.filter(path -> path.endsWith(".class") && !path.contains("$"))
				.map(path -> path.substring(0, path.length() - ".class".length()).replace('/', '.'))
				.sorted().toList();
		}
	}
}
