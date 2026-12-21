package dev.unique.config;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.regex.Pattern;

/** File operations shared by profiles and checkpoints under the Unique config directory. */
final class ConfigFiles {
	private static final Pattern NAME = Pattern.compile("[A-Za-z0-9][A-Za-z0-9 _-]{0,31}");
	private static final Pattern WINDOWS_DEVICE = Pattern.compile("CON|PRN|AUX|NUL|COM[0-9]|LPT[0-9]");

	private ConfigFiles() {}

	static boolean validName(String name) {
		return name != null && NAME.matcher(name).matches() && !name.endsWith(" ")
			&& !WINDOWS_DEVICE.matcher(name.toUpperCase(Locale.ROOT)).matches();
	}

	static Path profile(Path dir, String name) {
		if (!validName(name)) throw new IllegalArgumentException("Invalid profile name");
		return dir.resolve(name + ".json");
	}

	static void checkDirectory(Path trustedRoot, Path dir) throws IOException {
		if (!dir.normalize().startsWith(trustedRoot.normalize())) throw new IOException("Config directory is outside its root");
		for (Path part : trustedRoot.normalize().relativize(dir.normalize())) {
			trustedRoot = trustedRoot.resolve(part);
			if (Files.isSymbolicLink(trustedRoot)) throw new IOException("Config directory is a symbolic link");
		}
	}

	static String read(Path file) throws IOException {
		try (var input = Files.newInputStream(file, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS)) {
			int limit = 8 * 1024 * 1024;
			byte[] bytes = input.readNBytes(limit + 1);
			if (bytes.length > limit) throw new IOException("Config file is too large");
			return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
		}
	}

	static void write(Path file, String text) throws IOException {
		Files.createDirectories(file.getParent());
		if (Files.isSymbolicLink(file)) throw new IOException("Config file is a symbolic link");
		Path temp = Files.createTempFile(file.getParent(), ".unique-", ".tmp");
		try {
			Files.writeString(temp, text, StandardCharsets.UTF_8);
			// If this filesystem cannot replace atomically, keep the old file instead.
			Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
		} finally {
			Files.deleteIfExists(temp);
		}
	}
}
