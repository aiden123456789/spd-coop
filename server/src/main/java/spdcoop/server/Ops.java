package spdcoop.server;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The operators of a server, who may use its commands from inside the game, one to a line: name and the
 * fingerprint of their secret. Only the secret counts, as anybody can call themselves anything. The games of
 * one server share the file, so it is read again whenever it has changed.
 */
final class Ops {
	private final Path file;
	/** Fingerprint to name. */
	private Map<String, String> all = Map.of();
	private FileTime read;

	Ops(Path file) { this.file = file; }

	private Map<String, String> all() {
		try {
			FileTime now = Files.isRegularFile(file) ? Files.getLastModifiedTime(file) : null;
			if (now != null && now.equals(read)) return all;
			Map<String, String> found = new LinkedHashMap<>();
			if (now != null) for (String line : Files.readAllLines(file)) {
				String[] p = line.split("\t", -1);
				if (p.length == 2 && !p[1].isBlank()) found.put(p[1].strip(), p[0]);
			}
			all = found;
			read = now;
		} catch (IOException e) {
			System.err.println("Could not read " + file + ": " + e);
		}
		return all;
	}

	private void write(Map<String, String> next) throws IOException {
		Path folder = file.toAbsolutePath().getParent();
		Files.createDirectories(folder);
		Path part = Files.createTempFile(folder, "ops", ".tmp");
		Files.write(part, next.entrySet().stream().map(e -> e.getValue() + "\t" + e.getKey()).toList());
		Files.move(part, file, StandardCopyOption.REPLACE_EXISTING);
		read = null;
	}

	boolean has(String owner) { return !owner.isEmpty() && all().containsKey(owner); }

	List<String> names() { return List.copyOf(all().values()); }

	void add(String name, String owner) throws IOException {
		Map<String, String> next = new LinkedHashMap<>(all());
		next.put(owner, name);
		write(next);
	}

	boolean remove(String name) throws IOException {
		Map<String, String> next = new LinkedHashMap<>(all());
		if (!next.values().removeIf(n -> Seat.key(n).equals(Seat.key(name)))) return false;
		write(next);
		return true;
	}
}
