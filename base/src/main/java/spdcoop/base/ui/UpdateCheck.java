package spdcoop.base.ui;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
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
	private static volatile boolean done;

	private UpdateCheck() {}

	/** The check the game makes by itself, once while it runs: GitHub answers only so many questions an hour. */
	public static void startOnce() { if (!done) start(); }

	/** Starts a check if one is not already going. */
	public static void start() {
		if (running.compareAndSet(false, true)) {
			Thread t = new Thread(UpdateCheck::check, "spdcoop-update-check");
			t.setDaemon(true);
			t.start();
		}
	}

	private static void check() {
		try {
			Map<String, String> found = new HashMap<>();
			for (Mods.Entry e : Mods.installed()) {
				if (e.repo == null || found.containsKey(e.repo)) continue; // several mods share a page
				String tag = fetch(e.repo);
				if (tag != null) found.put(e.repo, tag);
			}
			synchronized (latest) {
				latest.clear();
				latest.putAll(found);
			}
		} finally {
			done = true;
			changed++;
			running.set(false);
		}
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

	/** Whether a check has finished at least once. */
	public static boolean checked() { return done; }

	/** Whether the entry's page could be asked. */
	public static boolean known(Mods.Entry e) { return latest(e) != null; }

	/** Counts up each time a check finishes, so a screen can tell when to look again. */
	public static int changed() { return changed; }

	/** The newest version found for an entry, "" if none is out, or null if it is not known. */
	public static String latest(Mods.Entry e) {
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