package spdcoop.realtime;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.Set;

/** What the game says about abilities that work differently here: {@code words.properties} has all of it, and says how it is written. */
public final class Words {
	private static final String TOGETHER = "@together";
	private static final Properties ALL = read();

	private Words() {}

	private static Properties read() {
		Properties p = new Properties();
		try (InputStream in = Words.class.getResourceAsStream("/spdcoop/words.properties")) {
			if (in == null) throw new IOException("no words.properties");
			p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return p;
	}

	/** The names of all texts that are changed, some with {@code @together}. */
	public static Set<String> names() { return ALL.stringPropertyNames(); }

	/** What to say in place of the game's own {@code text} of this name. */
	public static String of(String name, String text) { return of(name, text, RealTime.replica != null || RealTime.inRoom()); }

	public static String of(String name, String text, boolean together) {
		String ours = find(name, together);
		if (ours == null) return text;
		if (ours.startsWith("+")) ours = text + ours.substring(1);
		for (String word : new String[] {"{time}", "{ready}", "{gap}", "{allies}"}) if (ours.contains(word)) ours = ours.replace(word, find(word, together));
		return ours;
	}

	private static String find(String name, boolean together) {
		String with = together ? ALL.getProperty(name + TOGETHER) : null;
		return with != null ? with : ALL.getProperty(name);
	}
}
