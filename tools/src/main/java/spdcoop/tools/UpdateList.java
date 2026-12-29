package spdcoop.tools;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Properties;
import java.util.TreeSet;
import java.util.jar.JarFile;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Writes what the launcher compares itself with: every jar inside the release jar, its hash, where in the file it lies so that it can be
 * fetched alone, and what needs what. Arguments: the release jar, the file to write.
 */
public final class UpdateList {
	private static final String INSIDE = "bundle/", LAUNCHER = "launcher";
	private static final int DIRECTORY = 0x02014b50, END = 0x06054b50, DIRECTORY_SIZE = 46, LOCAL_SIZE = 30, END_SIZE = 22;

	private UpdateList() {}

	public static void main(String[] args) throws Exception {
		Path jar = Path.of(args[0]);
		StringBuilder out = new StringBuilder("# For the launcher, see docs/08-updates.md\n");
		StringBuilder parts = new StringBuilder(), files = new StringBuilder();
		Properties game = null;
		try (JarFile in = new JarFile(jar.toFile())) {
			var says = in.getManifest().getMainAttributes();
			line(out, "build", says.getValue("Build"));
			line(out, "shell", says.getValue("Shell"));
			line(out, "version", says.getValue("Implementation-Version"));
			line(out, "jar", jar.getFileName().toString());
			int n = 0;
			for (Entry e : entries(Files.readAllBytes(jar))) {
				if (!e.name.startsWith(INSIDE) || !e.name.endsWith(".jar")) continue;
				byte[] all = in.getInputStream(in.getEntry(e.name)).readAllBytes();
				String name = e.name.substring(INSIDE.length()), part = LAUNCHER;
				if (name.startsWith("lib/")) {
					byte[] g = file(all, "game.properties");
					if (g != null) (game = new Properties()).load(new ByteArrayInputStream(g));
				} else {
					String mod = new String(file(all, "fabric.mod.json"), StandardCharsets.UTF_8);
					part = value(mod, "id");
					line(parts, "part." + part + ".name", value(mod, "name"));
					line(parts, "part." + part + ".version", value(mod, "version"));
					line(parts, "part." + part + ".needs", String.join(",", needs(mod, all)));
				}
				line(files, "file." + n++, String.join("|", part, name, sha256(all), "" + e.at, "" + e.packed, "" + e.size, "" + e.method));
			}
		}
		if (game == null) throw new IOException("No loader in " + jar);
		for (String key : new TreeSet<>(game.stringPropertyNames())) line(out, "game." + key, game.getProperty(key));
		Files.writeString(Path.of(args[1]), out.append(parts).append(files));
	}

	private static void line(StringBuilder to, String key, String value) {
		if (value == null || value.contains("\n") || value.contains("\\")) throw new IllegalArgumentException(key + " is " + value);
		to.append(key).append('=').append(value).append('\n');
	}

	private static String value(String json, String key) {
		Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*\"([^\"\\\\]*)\"").matcher(json);
		if (!m.find()) throw new IllegalArgumentException("No " + key + " in " + json);
		return m.group(1);
	}

	/** What it says it needs, and the launcher if its classes use that. */
	private static TreeSet<String> needs(String json, byte[] jar) throws IOException {
		TreeSet<String> out = new TreeSet<>();
		Matcher all = Pattern.compile("\"depends\"\\s*:\\s*\\{([^}]*)}").matcher(json);
		if (all.find()) for (Matcher m = Pattern.compile("\"([^\"]+)\"\\s*:").matcher(all.group(1)); m.find(); ) out.add(m.group(1));
		ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(jar));
		for (ZipEntry e; (e = in.getNextEntry()) != null; )
			if (e.getName().endsWith(".class") && new String(in.readAllBytes(), StandardCharsets.ISO_8859_1).contains("spdcoop/loader/")) out.add(LAUNCHER);
		return out;
	}

	private static byte[] file(byte[] jar, String name) throws IOException {
		ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(jar));
		for (ZipEntry e; (e = in.getNextEntry()) != null; ) if (e.getName().equals(name)) return in.readAllBytes();
		return null;
	}

	private static String sha256(byte[] b) throws Exception { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b)); }

	private record Entry(String name, long at, long packed, long size, int method) {}

	/** Java's own classes do not say where in the file something lies. */
	private static List<Entry> entries(byte[] zip) throws IOException {
		ByteBuffer b = ByteBuffer.wrap(zip).order(ByteOrder.LITTLE_ENDIAN);
		int end = zip.length - END_SIZE;
		while (end >= 0 && b.getInt(end) != END) end--;
		if (end < 0) throw new IOException("Not a jar");
		List<Entry> out = new ArrayList<>();
		int at = b.getInt(end + 16);
		for (int i = b.getShort(end + 10) & 0xffff; i > 0; i--) {
			if (b.getInt(at) != DIRECTORY) throw new IOException("Not a jar this can read");
			int name = b.getShort(at + 28) & 0xffff, local = b.getInt(at + 42);
			int data = local + LOCAL_SIZE + (b.getShort(local + 26) & 0xffff) + (b.getShort(local + 28) & 0xffff);
			out.add(new Entry(new String(zip, at + DIRECTORY_SIZE, name, StandardCharsets.UTF_8), data, b.getInt(at + 20), b.getInt(at + 24), b.getShort(at + 10)));
			at += DIRECTORY_SIZE + name + (b.getShort(at + 30) & 0xffff) + (b.getShort(at + 32) & 0xffff);
		}
		return out;
	}
}
