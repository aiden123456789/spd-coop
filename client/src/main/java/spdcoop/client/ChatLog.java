package spdcoop.client;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/** What was written in this game, the lobby included. Kept only while the game lasts. */
public final class ChatLog {
	/** How many lines are kept. */
	private static final int MOST = 100;
	private static final Deque<String> lines = new ArrayDeque<>();
	private static int added;

	private ChatLog() {}

	/** {@code who} is empty for something the host says. */
	static void add(String who, String text) {
		lines.add(who.isEmpty() ? text : com.shatteredpixel.shatteredpixeldungeon.messages.Messages.capitalize(who) + ": " + text);
		added++;
		while (lines.size() > MOST) lines.remove();
	}

	static List<String> lines() { return List.copyOf(lines); }

	/** Goes up with every line, for whoever shows them. */
	static int added() { return added; }

	static void clear() {
		lines.clear();
		added++;
	}
}
