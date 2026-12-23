package spdcoop.base.ui;

import com.watabou.noosa.Game;
import com.watabou.utils.GameSettings;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Looks for new versions on GitHub, in the background and once at a time. The results are kept here for
 * the Mods window and the title screen to read; nothing here touches the game's own threads.
 */
public final class UpdateCheck {
	private static final Pattern TAG = Pattern.compile("\"tag_name\"\\s*:\\s*\"([^\"]+)\"");
	private static final AtomicBoolean running = new AtomicBoolean();
	/** By repo: its newest version, or "" if it has none yet. A repo that could not be asked is not in here. */
	private static final Map<String, String> latest = new HashMap<>();
	private static volatile int changed;
	private static final String DAY = "spdcoop_mod_updates_day", FOUND = "spdcoop_mod_updates_found";
	private static boolean loaded;

	private UpdateCheck() {}

	/** The check the game makes by itself: once a day, whether it worked or not. The rest is up to Check Now. */
	public static void daily() {
		load();
		if (due(GameSettings.getLong(DAY, 0), today())) start();
	}

	/** Whether the last check was on another day. */
	static boolean due(long last, long today) { return last != today; }

	private static long today() { return LocalDate.now().toEpochDay(); }

	/** Whether the last check was today, by itself or not. */
	public static boolean checkedToday() { return !due(GameSettings.getLong(DAY, 0), today()); }

	/** Starts a check if one is not already going. */
	public static void start() {
		load();
		if (running.compareAndSet(false, true)) {
			GameSettings.put(DAY, today());
			Thread t = new Thread(UpdateCheck::check, "spdcoop-update-check");
			t.setDaemon(true);
			t.start();
		}
	}

	/** What the last check found, which is all there is to show for the rest of the day. */
	private static void load() {
		if (loaded) return;
		loaded = true;
		synchronized (latest) { latest.putAll(unpack(GameSettings.getString(FOUND, ""))); }
	}

	private static void check() {
		try {
			Map<String, String> found = new HashMap<>();
			for (Mods.Entry e : Mods.installed()) {
				if (e.repo == null || found.containsKey(e.repo)) continue; // several mods share a page
				String tag = fetch(e.repo);
				if (tag != null) found.put(e.repo, tag);
			}
			String all;
			synchronized (latest) {
				latest.putAll(found); // a page that did not answer keeps what it said before
				all = pack(latest);
			}
			Game.runOnRenderThread(() -> GameSettings.put(FOUND, all));
		} finally {
			changed++;
			running.set(false);
		}
	}

	/** One "repo version" to a line. Neither can have a space in it. */
	static String pack(Map<String, String> found) {
		StringBuilder s = new StringBuilder();
		for (Map.Entry<String, String> e : found.entrySet()) s.append(e.getKey()).append(' ').append(e.getValue()).append('\n');
		return s.toString();
	}

	static Map<String, String> unpack(String s) {
		Map<String, String> found = new HashMap<>();
		for (String line : s.split("\n")) {
			int at = line.indexOf(' ');
			if (at > 0) found.put(line.substring(0, at), line.substring(at + 1));
		}
		return found;
	}

	/** The newest release tag of a repo without its "v", "" if there is none, or null if it failed. */
	private static String fetch(String repo) {
		try {
			HttpURLConnection c = (HttpURLConnection) URI.create("https://api.github.com/repos/" + repo + "/releases/latest").toURL().openConnection();
			c.setRequestProperty("User-Agent", "spd-coop");
			c.setConnectTimeout(8000);
			c.setReadTimeout(8000);
			int code = c.getResponseCode();
			if (code == 404) return "";
			if (code != 200) return null;
			try (InputStream in = c.getInputStream()) {
				Matcher m = TAG.matcher(new String(in.readAllBytes(), StandardCharsets.UTF_8));
				return m.find() ? strip(m.group(1)) : null;
			}
		} catch (Exception e) {
			return null; // no news is not bad news
		}
	}

	private static String strip(String tag) {
		tag = tag.strip();
		return !tag.isEmpty() && (tag.charAt(0) == 'v' || tag.charAt(0) == 'V') ? tag.substring(1) : tag;
	}

	/** Whether the entry's page could be asked. */
	public static boolean known(Mods.Entry e) { return latest(e) != null; }

	/** Counts up each time a check finishes, so a screen can tell when to look again. */
	public static int changed() { return changed; }

	/** The newest version found for an entry, "" if none is out, or null if it is not known. */
	public static String latest(Mods.Entry e) {
		load();
		synchronized (latest) { return latest.get(e.repo); }
	}

	/** Whether an entry has a newer version out there. */
	public static boolean out(Mods.Entry e) {
		String v = latest(e);
		return v != null && !v.isEmpty() && newer(v, e.version);
	}

	/** Whether version a is newer than version b, number by number. */
	static boolean newer(String a, String b) {
		String[] x = a.split("\\."), y = b.split("\\.");
		for (int i = 0; i < Math.min(x.length, y.length); i++) {
			int p = num(x[i]), q = num(y[i]);
			if (p != q) return p > q;
		}
		return x.length > y.length;
	}

	private static int num(String s) {
		int end = 0;
		while (end < s.length() && Character.isDigit(s.charAt(end))) end++;
		try {
			return end == 0 ? 0 : Integer.parseInt(s.substring(0, end));
		} catch (NumberFormatException e) {
			return 0;
		}
	}
}