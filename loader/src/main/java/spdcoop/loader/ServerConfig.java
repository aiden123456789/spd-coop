package spdcoop.loader;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What {@code server.txt} says: "key = value" on each line, and # before a remark. */
record ServerConfig(String game, boolean open, List<Room> rooms) {
	/** One game, a process of its own. An empty name keeps it out of the list of games. */
	record Room(String name, String password, int port, String difficulty, int players, String rules, boolean lives) {}

	/** The rules of playing together: what each is called, and what it can be. The first is the usual. */
	private static final String[][] RULES = {{"respawns", "fast", "normal"}, {"bosses", "normal", "party", "double"}, {"public", "no", "yes"}};

	private static final int MOST_ROOMS = 8, MOST_PLAYERS = 5;

	/** What a new server starts with. */
	static final String FIRST = """
			# The dedicated server reads this file when it starts.

			# Your copy of the game: its folder or its jar. Empty: the server asks once.
			game =

			# "yes" lets other computers join. Windows may then ask about its firewall.
			# Players from outside your home also need these ports forwarded by your router.
			open = no

			# How many games run side by side. Each is a dungeon of its own, takes about
			# half a gigabyte of memory, and has a port: the first this one, the next the one after.
			rooms = 1
			port = 25570

			# These hold for every game. Put a number in front for just one, as in "2.password = secret".
			# A game with a name can be seen with "List games"; without one it is private.
			name =
			password =
			# easy or normal
			difficulty = normal
			# "yes" gives every hero three extra lives. With "no", the run is over when everyone has fallen.
			lives = yes
			# 1 to 5
			players = 5

			# Rules of playing together. These too hold for every game, or for one with its number in front.
			# How soon enemies come back once two heroes play: fast (seconds) or normal (as alone).
			respawns = fast
			# How tough bosses are: normal (as alone), party (50% tougher for each hero past the first) or double (100% tougher for each).
			bosses = normal
			# "yes" makes it a public dungeon: items, chests and bosses come back, and who is lost for good starts anew.
			public = no
			""";

	/** Throws an IllegalArgumentException that says what is wrong, and in which line. */
	static ServerConfig parse(String text) {
		Map<String, String> all = new LinkedHashMap<>();
		int n = 0;
		for (String line : text.split("\\R")) {
			n++;
			line = line.strip().replace("\uFEFF", "");
			if (line.isEmpty() || line.startsWith("#")) continue;
			int is = line.indexOf('=');
			String key = is < 0 ? "" : line.substring(0, is).strip().toLowerCase(java.util.Locale.ROOT);
			// Rules that once were. Files that still have them are fine.
			if (key.matches("([1-9]\\.)?(masks|rewards)")) continue;
			if (!key.matches("game|open|rooms|port|([1-9]\\.)?(name|password|difficulty|lives|players|respawns|bosses|public)")) throw new IllegalArgumentException("Line " + n + " is not a setting: " + line);
			all.put(key, line.substring(is + 1).strip());
		}
		int rooms = number(all, "rooms", 1, 1, MOST_ROOMS), port = number(all, "port", 25570, 1024, 65535 - MOST_ROOMS);
		for (String key : all.keySet())
			if (Character.isDigit(key.charAt(0)) && key.charAt(0) - '0' > rooms) throw new IllegalArgumentException("\"" + key + "\" is for a game that does not run: rooms = " + rooms);
		List<Room> list = new ArrayList<>();
		for (int i = 1; i <= rooms; i++) {
			String name = own(all, i, "name", "");
			// One name for several games would be of no use in the list.
			if (!name.isEmpty() && rooms > 1 && !all.containsKey(i + ".name")) name += " " + i;
			list.add(new Room(name, own(all, i, "password", ""), port + i - 1, difficulty(i + ".difficulty", own(all, i, "difficulty", "normal")),
					number(Map.of("players", own(all, i, "players", "" + MOST_PLAYERS)), "players", MOST_PLAYERS, 1, MOST_PLAYERS), rules(all, i),
					!own(all, i, "difficulty", "normal").equalsIgnoreCase("hardcore") && pick(i + ".lives", own(all, i, "lives", "yes"), "no", "yes")));
		}
		return new ServerConfig(all.getOrDefault("game", "").replace("\"", ""), pick("open", all.getOrDefault("open", "no"), "no", "yes"), list);
	}

	private static String rules(Map<String, String> all, int room) {
		List<String> out = new ArrayList<>();
		for (String[] r : RULES) {
			List<String> can = List.of(r).subList(1, r.length);
			String is = own(all, room, r[0], r[1]).toLowerCase(java.util.Locale.ROOT);
			if (!can.contains(is)) throw new IllegalArgumentException("\"" + r[0] + "\" is " + String.join(" or ", can) + ", not " + is);
			out.add(r[0] + "=" + is);
		}
		return String.join(",", out);
	}

	private static String own(Map<String, String> all, int room, String key, String otherwise) {
		String v = all.getOrDefault(room + "." + key, all.getOrDefault(key, otherwise));
		return v.isEmpty() ? otherwise : v;
	}

	private static int number(Map<String, String> all, String key, int otherwise, int least, int most) {
		String v = all.getOrDefault(key, "");
		if (v.isEmpty()) return otherwise;
		try {
			int i = Integer.parseInt(v);
			if (i >= least && i <= most) return i;
		} catch (NumberFormatException e) {
			// said below
		}
		throw new IllegalArgumentException("\"" + key + "\" is a number from " + least + " to " + most + ", not " + v);
	}

	private static String difficulty(String key, String v) {
		String d = v.toUpperCase(java.util.Locale.ROOT);
		if (d.equals("HARDCORE")) return "NORMAL"; // what that once was: Normal without extra lives
		if (List.of("EASY", "NORMAL").contains(d)) return d;
		throw new IllegalArgumentException("\"" + key + "\" is easy or normal, not " + v);
	}

	/** Whether it is the second of the two. */
	private static boolean pick(String key, String v, String no, String yes) {
		if (v.equalsIgnoreCase(yes)) return true;
		if (v.isEmpty() || v.equalsIgnoreCase(no)) return false;
		throw new IllegalArgumentException("\"" + key + "\" is " + no + " or " + yes + ", not " + v);
	}
}
