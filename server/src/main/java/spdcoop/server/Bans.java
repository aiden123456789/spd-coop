package spdcoop.server;

import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Who may not join, one to a line: name, address and the fingerprint of their secret. Either of the last two
 * is enough to know them again. The games of one server share the file, so it is read anew every time.
 */
final class Bans {
	private record Ban(String name, String address, String owner) {}

	private final Path file;

	Bans(Path file) { this.file = file; }

	private List<Ban> read() {
		List<Ban> all = new ArrayList<>();
		if (!Files.isRegularFile(file)) return all;
		try {
			for (String line : Files.readAllLines(file)) {
				String[] p = line.split("\t", -1);
				if (p.length == 3) all.add(new Ban(p[0], p[1], p[2]));
			}
		} catch (IOException e) {
			System.err.println("Could not read " + file + ": " + e);
		}
		return all;
	}

	private void write(List<Ban> all) throws IOException {
		Path folder = file.toAbsolutePath().getParent();
		Files.createDirectories(folder);
		Path part = Files.createTempFile(folder, "bans", ".tmp");
		Files.write(part, all.stream().map(b -> b.name + "\t" + b.address + "\t" + b.owner).toList());
		Files.move(part, file, StandardCopyOption.REPLACE_EXISTING);
	}

	boolean has(String address, String owner) {
		for (Ban b : read()) if (!b.address.isEmpty() && b.address.equals(address) || !b.owner.isEmpty() && b.owner.equals(owner)) return true;
		return false;
	}

	void add(String name, String address, String owner) throws IOException {
		List<Ban> all = read();
		all.add(new Ban(name, local(address) ? "" : address, owner));
		write(all);
	}

	/** Everyone who plays on the server's own computer comes from the same address. */
	private static boolean local(String address) {
		try {
			return InetAddress.getByName(address).isLoopbackAddress();
		} catch (UnknownHostException e) {
			return false;
		}
	}

	boolean remove(String name) throws IOException {
		List<Ban> all = read();
		if (!all.removeIf(b -> Seat.key(b.name).equals(Seat.key(name)))) return false;
		write(all);
		return true;
	}
}
