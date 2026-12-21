package dev.unique.module;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Exercises key edges and scanning of both exploded and ZIP-backed class roots. */
public final class LifecycleChecks {
	public static void main(String[] args) throws IOException {
		BindInput bind = new BindInput();
		expect(bind, true, true, false, BindInput.Action.RELEASE);
		expect(bind, true, true, true, BindInput.Action.HOLD);
		expect(bind, true, false, false, BindInput.Action.RELEASE);
		expect(bind, true, true, true, BindInput.Action.RELEASE);
		expect(bind, true, true, false, BindInput.Action.RELEASE);
		expect(bind, true, true, true, BindInput.Action.HOLD);
		expect(bind, true, true, false, BindInput.Action.RELEASE);
		expect(bind, false, true, false, BindInput.Action.NONE);
		expect(bind, false, true, true, BindInput.Action.TOGGLE);
		expect(bind, false, false, false, BindInput.Action.NONE);
		expect(bind, false, true, true, BindInput.Action.NONE);
		expect(bind, false, true, false, BindInput.Action.NONE);
		expect(bind, false, true, true, BindInput.Action.TOGGLE);
		require(bind.update(67, false, true, true) == BindInput.Action.NONE, "rebound key fired without fresh press");
		require(bind.update(67, false, true, false) == BindInput.Action.NONE, "up edge toggled");
		require(bind.update(67, false, true, true) == BindInput.Action.TOGGLE, "new bind did not fire");
		Path root = Files.createTempDirectory("unique-discovery-checks");
		try {
			checkRoot(root);
			try (var zip = FileSystems.newFileSystem(root.resolve("modules.jar"), Map.of("create", "true"))) {
				checkRoot(zip.getPath("/"));
			}
		} finally {
			try (var files = Files.walk(root)) {
				for (Path file : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(file);
			}
		}
		System.out.println("Lifecycle checks passed");
	}

	private static void checkRoot(Path root) throws IOException {
		String folder = "dev/unique/module/impl";
		Path classes = Files.createDirectories(root.resolve(folder).resolve("misc"));
		Files.createFile(classes.resolve("Example.class"));
		Files.createFile(classes.resolve("Example$Nested.class"));
		Files.createFile(classes.resolve("Example.java"));
		require(ModuleClasses.fromRoot(root, folder).equals(List.of("dev.unique.module.impl.misc.Example")), "wrong scan results");
	}

	private static void expect(BindInput bind, boolean hold, boolean allowed, boolean down, BindInput.Action expected) {
		var actual = bind.update(82, hold, allowed, down);
		require(actual == expected, "expected " + expected + ", got " + actual);
	}

	private static void require(boolean condition, String detail) {
		if (!condition) throw new AssertionError(detail);
	}
}
