package spdcoop.client;

import com.watabou.utils.GameSettings;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/** What was written in this game, the lobby included. Kept only while the game lasts. */
public final class ChatLog {
	/** The setting goes in steps of this many lines. */
	public static final int STEP = 50, MOST_STEPS = 10;
	private static final String HISTORY = "spdcoop_chat_history";
	private static final Deque<String> lines = new ArrayDeque<>();
	private static int added;

	private ChatLog() {}

	/** How many lines are kept. */
	public static int most() { return GameSettings.getInt(HISTORY, 100, STEP, STEP * MOST_STEPS); }

	public static void most(int count) {
		GameSettings.put(HISTORY, count);
		trim();
	}

	/** {@code who} is empty for something the host says. */
	static void add(String who, String text) {
		lines.add(who.isEmpty() ? text : com.shatteredpixel.shatteredpixeldungeon.messages.Messages.capitalize(who) + ": " + text);
		added++;
		trim();
	}

	private static void trim() {
		int most = most();
		while (lines.size() > most) lines.remove();
	}

	static List<String> lines() { return List.copyOf(lines); }

	/** Goes up with every line, for whoever shows them. */
	static int added() { return added; }

	static void clear() {
		lines.clear();
		added++;
	}
}
