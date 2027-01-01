package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.InventoryScroll;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.noosa.Group;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import spdcoop.api.Range;
import spdcoop.api.Friends;
import spdcoop.api.Players;
import spdcoop.api.StepAim;
import spdcoop.net.Message;
import spdcoop.net.Messages;
import spdcoop.server.headless.Stage;

/**
 * The choices the rules want a player to make. In a window the rules open a screen and carry on
 * when it is answered; here the question goes to the player whose hero the rules are about, and
 * the rules carry on when their answer arrives. A player has at most one open question, just as
 * a window waits for one choice at a time: a new one cancels the old.
 */
final class Questions implements Stage.Asker {
	/** How long a player has. The floor keeps running, so a slow answer hurts nobody else. */
	static final long TIMEOUT_MS = 120_000;
	/** The same while time stands still for others too. */
	private static final long STILL_MS = 5_000;
	/** Their window says where they stand then. This is how long that may take to arrive before it is called off. */
	private static final long ARRIVES_MS = 1_500;

	/** Which item the rules are using, and who uses it: one of each for the whole game. */
	private static final Field[] CONTEXT = {field(Item.class, "curUser"), field(Item.class, "curItem"),
			field(InventoryScroll.class, "identifiedByUse"), field(Chasm.class, "heroPos"), field(Combo.class, "moveBeingUsed")};

	/** @param still time stands still until it is answered */
	private record Open(int id, int kind, Object listener, Object[] context, long deadline, boolean still) {}

	private final Map<Hero, Open> open = new HashMap<>();
	/** Every window still open for a hero, the one in front last. */
	private final Map<Hero, List<Window>> windows = new HashMap<>();
	/** What open windows are on, since a window knows it is closed by being on nothing. */
	private final Group screen = new Group();
	private final BiConsumer<Hero, Message> send;
	private int nextId = 1;
	private long now;

	Questions(BiConsumer<Hero, Message> send) { this.send = send; }

	// ---- asked by the rules, about Dungeon.hero ----

	@Override public void cell(CellSelector.Listener l) {
		ask(Messages.Question.KIND_CELL, l, l.prompt(), List.of(), StepAim.wants(l) ? List.of(StepAim.code()) : Range.wants(l) ? List.of(Range.code()) : !Friends.wants(l) ? List.of() : List.of(Friends.aim().code()));
	}

	@Override public void item(WndBag.ItemSelector s) {
		List<Integer> usable = new ArrayList<>();
		for (Item i : Dungeon.hero.belongings) if (i != null && s.itemSelectable(i)) usable.add(Carried.id(i));
		ask(Messages.Question.KIND_ITEM, s, s.textPrompt(), List.of(), usable);
	}

	@Override public void window(Window w) {
		waited(w);
		screen.add(w);
		windows.computeIfAbsent(Dungeon.hero, h -> new ArrayList<>()).add(w);
		show(w);
	}

	/** The window over a chasm takes no answer until it has been drawn for a moment, and here nothing draws it. */
	private static void waited(Window w) {
		try {
			Field f = w.getClass().getDeclaredField("elapsed");
			f.setAccessible(true);
			f.setFloat(w, 1);
		} catch (NoSuchFieldException e) {
			// most windows do not wait
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	private void show(Window w) {
		WindowText t = new WindowText(w);
		ask(Messages.Question.KIND_BUTTON, t, t.text() + Spellbook.names(w), t.labels(), t.usable());
	}

	private void ask(int kind, Object listener, String prompt, List<String> choices, List<Integer> usable) {
		Hero h = Dungeon.hero;
		Open before = open.remove(h);
		// A window stays open under what comes up over it. Picking something does not.
		if (before != null && before.kind != Messages.Question.KIND_BUTTON) give(h, before, -1);
		int id = nextId++;
		// Friends on the floor wait as long as time stands still.
		boolean still = listener instanceof CellSelector.Listener l && StepAim.stops(l);
		long time = still && Players.here.get().size() > 1 ? STILL_MS : TIMEOUT_MS;
		open.put(h, new Open(id, kind, listener, context(null), now + time + (still ? ARRIVES_MS : 0), still));
		send.accept(h, new Messages.Question(id, kind, prompt == null ? "" : prompt, choices, usable, time));
	}

	// ---- answered by the player; call these with the hero current ----

	/** An answer to a question that is no longer open is ignored: it was sent before it closed. */
	void answer(Hero h, int id, int choice) {
		Open q = open.get(h);
		if (q == null || q.id != id) return;
		open.remove(h);
		give(h, q, choice);
		uncover(h);
	}

	/** Shows the window that is in front now, if nothing newer was asked. */
	private void uncover(Hero h) {
		List<Window> all = windows.get(h);
		if (all == null) return;
		all.removeIf(w -> w.parent == null);
		if (!all.isEmpty() && !open.containsKey(h)) show(all.get(all.size() - 1));
	}

	/** Closes whatever the hero has open, as if they had backed out of it. A few windows insist. */
	void cancel(Hero h) {
		for (Open q; (q = open.remove(h)) != null; ) {
			send.accept(h, new Messages.Result(q.id, -1));
			int was = windows.getOrDefault(h, List.of()).size();
			give(h, q, -1);
			uncover(h);
			if (q.kind == Messages.Question.KIND_BUTTON && windows.getOrDefault(h, List.of()).size() >= was) return;
		}
	}

	/** Whether this hero has had long enough. */
	boolean late(Hero h) { return open.containsKey(h) && open.get(h).deadline < now; }

	/** Whether something waits for this hero's answer. */
	boolean asks(Hero h) { return open.containsKey(h); }

	/** Whether time stands still because this hero is picking a place. */
	boolean still(Hero h) { return open.containsKey(h) && open.get(h).still; }

	void forget(Hero h) {
		open.remove(h);
		List<Window> all = windows.remove(h);
		if (all != null) for (Window w : all) w.destroy();
	}

	/** Takes whatever the hero has open off their screen, unanswered. */
	void close(Hero h) {
		Open q = open.get(h);
		forget(h);
		if (q != null) send.accept(h, new Messages.Result(q.id, -1));
	}

	void time(long now) { this.now = now; }

	private void give(Hero h, Open q, int choice) {
		if (Stage.rewards == null) hand(h, q, choice);
		else Stage.rewards.smith(h, () -> hand(h, q, choice)); // it may be the blacksmith's
	}

	private void hand(Hero h, Open q, int choice) {
		Object[] before = context(q.context);
		try {
			if (q.listener instanceof CellSelector.Listener l) {
				l.onSelect(h.isAlive() && choice >= 0 && choice < Dungeon.level.length() ? choice : null);
			} else if (q.listener instanceof WndBag.ItemSelector s) {
				Item item = choice <= 0 ? null : Carried.find(h, choice);
				s.onSelect(item != null && s.itemSelectable(item) ? item : null);
			} else if (q.listener instanceof WindowText t) {
				List<Window> all = windows.getOrDefault(h, List.of());
				if (choice >= Spellbook.QUICK) t.hold(choice - Spellbook.QUICK);
				else if (choice >= 0) t.press(choice);
				else if (!all.isEmpty()) all.get(all.size() - 1).onBackPressed();
			}
		} finally {
			// An answer that led to a new question has its own context, already remembered with it.
			context(before);
		}
	}

	/** Swaps in {@code next}, unless it is null, and returns what was there. */
	private static Object[] context(Object[] next) {
		try {
			Object[] was = new Object[CONTEXT.length];
			for (int i = 0; i < was.length; i++) {
				was[i] = CONTEXT[i].get(null);
				if (next != null) CONTEXT[i].set(null, next[i]);
			}
			return was;
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	private static Field field(Class<?> owner, String name) {
		try {
			Field f = owner.getDeclaredField(name);
			f.setAccessible(true);
			return f;
		} catch (NoSuchFieldException e) {
			throw new ExceptionInInitializerError(e);
		}
	}
}
