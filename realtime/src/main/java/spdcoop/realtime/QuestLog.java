package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Wandmaker;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CeremonialCandle;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CorpseDust;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Embers;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.ImpStatue;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.plants.Rotberry;
import com.watabou.utils.Bundle;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The quests of the run as steps to tick off, for the line on the screen and the adventuring notes.
 *
 * <p>Nearly all of it is read from what the game keeps about its quests. Only what the game forgets is remembered here:
 * in which order they were begun, and what somebody once held in their hands. A host works it out for each hero and
 * sends it along with them ({@code server/Carried}), so a window of a network game only shows what it was {@link #tell told}.
 */
public final class QuestLog {
	private QuestLog() {}

	/** Still to do, done, or no longer to be done. */
	public static final int OPEN = 0, DONE = 1, OVER = 2;

	public record Step(String text, int state) {}

	/**
	 * {@code floor} is where whoever gave it is, or 0 if that is not known. {@code last} is the last floor on which it can
	 * still matter: beyond it, it does not belong on the screen any more.
	 */
	public record Quest(Kind kind, String title, int floor, int last, List<Step> steps) {
		/** The first step still to do, or -1. */
		public int current() {
			for (int i = 0; i < steps.size(); i++) if (steps.get(i).state == OPEN) return i;
			return -1;
		}
	}

	public enum Kind {
		GHOST, WANDMAKER, SMITH, IMP;

		private Notes.Landmark landmark() {
			return switch (this) {
				case GHOST -> Notes.Landmark.GHOST;
				case WANDMAKER -> Notes.Landmark.WANDMAKER;
				case SMITH -> Notes.Landmark.TROLL;
				case IMP -> Notes.Landmark.IMP;
			};
		}

		private boolean gives(Mob m) {
			return switch (this) {
				case GHOST -> m instanceof Ghost;
				case WANDMAKER -> m instanceof Wandmaker;
				case SMITH -> m instanceof Blacksmith;
				case IMP -> m instanceof Imp;
			};
		}
	}

	/** What a run with several heroes knows about them. Without one there is only the hero who plays. */
	public interface Party {
		List<Hero> heroes();
		/** Whether this hero has had the reward. */
		boolean had(Kind quest, Hero h);
		/** Whether one offering has paid the Wandmaker for all. */
		boolean paid();
		/** Whether this hero may choose a wand without bringing anything. */
		boolean excused(Hero h);
		/** Whether anybody has found the Imp's statue. */
		boolean statue();
	}

	private static final Party ALONE = new Party() {
		@Override public List<Hero> heroes() { return Dungeon.hero == null ? List.of() : List.of(Dungeon.hero); }
		@Override public boolean had(Kind quest, Hero h) {
			return switch (quest) {
				case GHOST -> Ghost.Quest.completed();
				case WANDMAKER -> Wandmaker.Quest.wand1 == null;
				case SMITH -> Blacksmith.Quest.completed() && (served() || !Blacksmith.Quest.rewardsAvailable());
				case IMP -> Imp.Quest.isCompleted();
			};
		}
		@Override public boolean paid() { return Wandmaker.Quest.wand1 == null; }
		@Override public boolean excused(Hero h) { return false; }
		@Override public boolean statue() { return Dungeon.hero.belongings.getItem(ImpStatue.class) != null; }
	};

	/** A host puts its own here. */
	public static Party party;

	/** Whether the blacksmith, as he stands now, has done anything for his favour. */
	public static boolean served() { return Blacksmith.Quest.reforges + Blacksmith.Quest.hardens + Blacksmith.Quest.upgrades + Blacksmith.Quest.smiths > 0; }

	// ---- what the game does not say

	private static final Field GHOST_TYPE = handle(Ghost.Quest.class, "type"), GHOST_FLOOR = handle(Ghost.Quest.class, "depth"),
			GHOST_SPAWNED = handle(Ghost.Quest.class, "spawned"), GHOST_GIVEN = handle(Ghost.Quest.class, "given"),
			WAND_TYPE = handle(Wandmaker.Quest.class, "type"), WAND_SPAWNED = handle(Wandmaker.Quest.class, "spawned"), WAND_GIVEN = handle(Wandmaker.Quest.class, "given");

	private static Field handle(Class<?> owner, String name) {
		try {
			Field f = owner.getDeclaredField(name);
			f.setAccessible(true);
			return f;
		} catch (NoSuchFieldException e) {
			throw new ExceptionInInitializerError(e);
		}
	}

	private static int number(Field f) {
		try {
			return f.getInt(null);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	private static boolean is(Field f) {
		try {
			return f.getBoolean(null);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	// ---- what is remembered

	private static final String NODE = "spdcoop_quests", ORDER = "order", FLOORS_OF = "floors_of", SEEN = "seen";
	private static final String CANDLES = "candles", RITUAL = "ritual", DUST = "dust", GIFT = "gift", VAULT = "vault", STATUE = "statue", SLAIN = "slain", PAY = "pay";

	/** The quests that were begun, the first one first, and on which floor whoever gave it is. */
	private static final Map<Kind, Integer> order = new LinkedHashMap<>();
	/** What has happened once, some of it to one hero. */
	private static final Set<String> seen = new LinkedHashSet<>();

	public static void forget() {
		order.clear();
		seen.clear();
	}

	public static void store(Bundle quests) {
		Bundle b = new Bundle();
		b.put(ORDER, order.keySet().stream().map(Kind::name).toArray(String[]::new));
		b.put(FLOORS_OF, order.values().stream().mapToInt(Integer::intValue).toArray());
		b.put(SEEN, seen.toArray(new String[0]));
		quests.put(NODE, b);
	}

	public static void restore(Bundle quests) {
		forget();
		if (!quests.contains(NODE)) return; // from before this was kept
		Bundle b = quests.getBundle(NODE);
		String[] kinds = b.getStringArray(ORDER);
		int[] floors = b.contains(FLOORS_OF) ? b.getIntArray(FLOORS_OF) : new int[kinds.length]; // the first saves had none
		for (int i = 0; i < kinds.length; i++) order.put(Kind.valueOf(kinds[i]), floors[i]);
		seen.addAll(List.of(b.getStringArray(SEEN)));
	}

	private static boolean begun(Kind quest) {
		return switch (quest) {
			case GHOST -> is(GHOST_SPAWNED) && is(GHOST_GIVEN);
			case WANDMAKER -> is(WAND_SPAWNED) && is(WAND_GIVEN);
			case SMITH -> Blacksmith.Quest.given();
			case IMP -> Imp.Quest.given() && !Imp.Quest.isOld();
		};
	}

	// ---- the log

	/** The quests this hero has begun, the latest first. Call it with this hero current, and often: some things are only there for a while. */
	public static List<Quest> of(Hero h) {
		Party p = party != null ? party : ALONE;
		look(h, p);
		List<Quest> all = new ArrayList<>();
		for (Kind quest : order.keySet()) all.add(0, switch (quest) {
			case GHOST -> ghost(h, p);
			case WANDMAKER -> wandmaker(h, p);
			case SMITH -> smith(h, p);
			case IMP -> imp(h, p);
		});
		return all;
	}

	private static void look(Hero h, Party p) {
		for (Kind quest : Kind.values()) if (begun(quest)) order.putIfAbsent(quest, 0);
		if (Dungeon.level != null && Dungeon.branch == 0) for (Mob m : Dungeon.level.mobs) for (Kind quest : order.keySet()) if (quest.gives(m)) order.put(quest, Dungeon.depth);
		if (count(p, CeremonialCandle.class) >= 4) seen.add(CANDLES);
		if (count(p, CorpseDust.class) > 0) seen.add(DUST);
		if (gift(h) != null) seen.add(GIFT + h.id());
		if (Dungeon.level instanceof VaultLevel) seen.add(VAULT + h.id());
		if (p.statue()) seen.add(STATUE);
		// The game gives its points for the Wandmaker's quest when the enemy that guards the thing is dead, and the blacksmith's
		// are what he paid. A saved network game does not have them.
		if (Statistics.questScores[1] > 0) seen.add(SLAIN);
		if (count(p, DarkGold.class) >= GOLD || Statistics.questScores[2] - (Blacksmith.Quest.bossBeaten() ? 1000 : 0) >= GOLD * 50) seen.add(PAY);
		if (Dungeon.level != null) for (Mob m : Dungeon.level.mobs) if (m instanceof Elemental.NewbornFireElemental) seen.add(RITUAL);
	}

	private static int count(Party p, Class<? extends Item> what) {
		int n = 0;
		for (Hero h : p.heroes()) {
			Item i = h.belongings.getItem(what);
			if (i != null) n += i.quantity();
		}
		return n;
	}

	/** What the Wandmaker wants, if it is one of the two things that are good for something else as well. */
	private static Item gift(Hero h) {
		Item embers = h.belongings.getItem(Embers.class);
		return embers != null ? embers : h.belongings.getItem(Rotberry.Seed.class);
	}

	private static Step step(String text, boolean done) { return new Step(text, done ? DONE : OPEN); }

	private static Quest ghost(Hero h, Party p) {
		String foe = switch (number(GHOST_TYPE)) {
			case 1 -> "fetid rat";
			case 2 -> "gnoll trickster";
			default -> "great crab";
		};
		return new Quest(Kind.GHOST, "The Sad Ghost", number(GHOST_FLOOR), 5, List.of(
				step("Defeat the " + foe + " on floor " + number(GHOST_FLOOR), Ghost.Quest.processed()),
				step("Get your reward from the sad ghost", p.had(Kind.GHOST, h))));
	}

	private static Quest wandmaker(Hero h, Party p) {
		int type = number(WAND_TYPE);
		boolean had = p.had(Kind.WANDMAKER, h);
		List<Step> steps = new ArrayList<>();
		if (type != 2 && type != 3) {
			boolean paid = had || p.paid();
			steps.add(step("Find the corpse dust in the barricaded room", paid || seen.contains(DUST)));
			steps.add(step("Bring the corpse dust to the Wandmaker", paid));
			steps.add(step("Get your reward from the Wandmaker", had));
			return new Quest(Kind.WANDMAKER, "The Old Wandmaker", order.get(Kind.WANDMAKER), 10, steps);
		}
		boolean dead = had || seen.contains(SLAIN), raised = dead || seen.contains(RITUAL);
		String gift = type == 2 ? "embers" : "seed";
		if (type == 2) {
			steps.add(step("Find the four ceremonial candles", raised || seen.contains(CANDLES)));
			steps.add(step("Put the candles around the ritual site", raised));
			steps.add(step("Defeat the newborn fire elemental", dead));
		} else {
			steps.add(step("Defeat the rot heart in the overgrown garden", dead));
		}
		boolean found = had || seen.contains(GIFT + h.id()), excused = p.paid() || p.excused(h);
		steps.add(new Step("Pick up your " + (type == 2 ? "elemental embers" : "Rotberry seed"), found ? DONE : dead && excused ? OVER : OPEN));
		// Who has used theirs for something else has chosen, unless they come by another.
		boolean kept = !had && found && gift(h) == null && !excused;
		steps.add(new Step("Get your reward from the Wandmaker (or keep the " + gift + ")", had ? DONE : kept ? OVER : OPEN));
		return new Quest(Kind.WANDMAKER, "The Old Wandmaker", order.get(Kind.WANDMAKER), 10, steps);
	}

	/** So much gold is all he pays for. */
	private static final int GOLD = 40;

	private static Quest smith(Hero h, Party p) {
		boolean done = Blacksmith.Quest.completed(), boss = Blacksmith.Quest.bossBeaten();
		int gold = Math.min(GOLD, count(p, DarkGold.class));
		return new Quest(Kind.SMITH, "The Troll Blacksmith", order.get(Kind.SMITH), 15, List.of(
				step("Go down into the old mine", done || Blacksmith.Quest.started()),
				new Step("Mine dark gold" + (done ? "" : " (" + gold + "/" + GOLD + ")"), (done ? seen.contains(PAY) : gold >= GOLD) ? DONE : done ? OVER : OPEN),
				new Step(Blacksmith.Quest.Type() == Blacksmith.Quest.GNOLL ? "Defeat the gnoll geomancer for extra pay" : "Break the giant crystal for extra pay", boss ? DONE : done ? OVER : OPEN),
				step("Leave the mine with the gold", done),
				step("Get your reward from the blacksmith", done && p.had(Kind.SMITH, h))));
	}

	private static Quest imp(Hero h, Party p) {
		boolean had = p.had(Kind.IMP, h);
		return new Quest(Kind.IMP, "The Ambitious Imp", order.get(Kind.IMP), 20, List.of(
				step("Step into the dwarven vault", had || seen.contains(VAULT + h.id())),
				new Step("Find the Imp's statuette", seen.contains(STATUE) ? DONE : had ? OVER : OPEN),
				step("Use the escape crystal to get your reward from the Imp", had)));
	}

	// ---- in the windows

	/** The deepest floor that anybody has been on, as a host has said. */
	private static int deepest;

	public static void deepestOfAll(int floor) { deepest = floor; }

	/** How far down the notes go, for a player who has been as deep as this. */
	public static int deepest(int own) { return RealTime.replica != null ? Math.max(own, deepest) : own; }

	/** The quest that this note is about, or null. */
	public static Quest about(Notes.Record note) {
		for (Quest q : shown()) if (new Notes.LandmarkRecord(q.kind.landmark(), note.depth()).equals(note)) return q;
		return null;
	}

	/** The notes of a floor, and whoever gave a quest there that is done: the game takes them out. */
	public static ArrayList<Notes.Record> withDone(ArrayList<Notes.Record> notes, int floor) {
		for (Quest q : shown()) {
			Notes.Record giver = new Notes.LandmarkRecord(q.kind.landmark(), floor);
			if (q.floor == floor && !notes.contains(giver)) notes.add(giver);
		}
		return notes;
	}

	private static final String KINDS = "kinds", GIVERS = "givers", TITLES = "titles", FLOORS = "floors", COUNTS = "counts", TEXTS = "texts", STATES = "states";

	private static List<Quest> told = List.of();

	/** What this window has to show. */
	public static List<Quest> shown() { return RealTime.replica != null ? told : Dungeon.hero == null ? List.of() : of(Dungeon.hero); }

	public static Bundle write(List<Quest> log) {
		List<Step> steps = new ArrayList<>();
		for (Quest q : log) steps.addAll(q.steps);
		Bundle b = new Bundle();
		b.put(KINDS, log.stream().map(q -> q.kind.name()).toArray(String[]::new));
		b.put(GIVERS, log.stream().mapToInt(Quest::floor).toArray());
		b.put(TITLES, log.stream().map(Quest::title).toArray(String[]::new));
		b.put(FLOORS, log.stream().mapToInt(Quest::last).toArray());
		b.put(COUNTS, log.stream().mapToInt(q -> q.steps.size()).toArray());
		b.put(TEXTS, steps.stream().map(Step::text).toArray(String[]::new));
		b.put(STATES, steps.stream().mapToInt(Step::state).toArray());
		return b;
	}

	public static List<Quest> read(Bundle b) {
		String[] titles = b.getStringArray(TITLES), texts = b.getStringArray(TEXTS);
		int[] floors = b.getIntArray(FLOORS), counts = b.getIntArray(COUNTS), states = b.getIntArray(STATES);
		if (!b.contains(KINDS)) return List.of(); // an older host
		String[] kinds = b.getStringArray(KINDS);
		int[] givers = b.getIntArray(GIVERS);
		List<Quest> log = new ArrayList<>();
		for (int i = 0, at = 0; i < titles.length; i++) {
			List<Step> steps = new ArrayList<>();
			for (int n = 0; n < counts[i]; n++, at++) steps.add(new Step(texts[at], states[at]));
			log.add(new Quest(Kind.valueOf(kinds[i]), titles[i], givers[i], floors[i], steps));
		}
		return log;
	}

	/** What the host has sent this window last. */
	public static List<Quest> told() { return told; }

	/** The host has sent this window its log. An older host does not. */
	public static void tell(Bundle b) { told = b == null ? List.of() : read(b); }
}
