package spdcoop.server;

import spdcoop.realtime.QuestLog;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.RtHero;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Berserk;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Momentum;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.KindofMisc;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.watabou.noosa.Gizmo;
import com.watabou.utils.Bundle;
import com.watabou.utils.Reflection;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * A player's own hero on the wire: what they carry ({@code Messages.Bag}) and what they are
 * ({@code Messages.Self}). The host writes both; the player's window reads them into the hero it
 * already has.
 *
 * <p>Reading keeps the item and buff objects the window already holds and only changes what is in
 * them, so an open bag, a quickslot or a buff icon never points at something that is gone. Items
 * are told apart by a number the host gives each one, buffs by their class.
 */
public final class Carried {
	private static final String ID = "spdcoop_id", SLOTS = "spdcoop_slots", KNOWN = "spdcoop_known", NOTES = "spdcoop_notes", DEEPEST = "spdcoop_deepest";
	private static final String GOLD = "spdcoop_gold", ENERGY = "spdcoop_energy", NOW = "spdcoop_now", PACE = "spdcoop_pace", STATE = "spdcoop_state", QUESTS = "spdcoop_quests";
	/** The game's own keys. */
	private static final String ITEMS = "inventory", BUFFS = "buffs", CLASS = "__className";
	private static final String[] WORN = {"weapon", "armor", "artifact", "misc", "ring", "second_wep"};

	private static final Map<Item, Integer> IDS = new WeakHashMap<>();
	private static int nextId = 1;

	private Carried() {}

	// ---- the host's side ----

	/** The number this item goes by for as long as it exists. */
	public static int id(Item item) { return IDS.computeIfAbsent(item, i -> nextId++); }

	/** The item {@code hero} carries under that number, or null. */
	public static Item find(Hero hero, int id) {
		for (Item i : hero.belongings) if (i != null && id(i) == id) return i;
		return null;
	}

	/** Everything the current hero carries. Call it with that hero's quickslots and gold in place. */
	static Bundle bag(Hero h) {
		Bundle b = new Bundle();
		h.belongings.storeInBundle(b);
		Item[] worn = worn(h.belongings);
		for (int i = 0; i < WORN.length; i++) if (worn[i] != null) b.getBundle(WORN[i]).put(ID, id(worn[i]));
		number(b, h.belongings.backpack);
		int[] slots = new int[QuickSlot.SIZE];
		for (int i = 0; i < slots.length; i++) if (Dungeon.quickslot.isNonePlaceholder(i)) slots[i] = id(Dungeon.quickslot.getItem(i));
		b.put(SLOTS, slots);
		Dungeon.quickslot.storePlaceholders(b);
		b.put(GOLD, Dungeon.gold);
		b.put(ENERGY, Dungeon.energy);
		Bundle known = new Bundle();
		Scroll.save(known);
		Potion.save(known);
		Ring.save(known);
		b.put(KNOWN, known);
		Bundle notes = new Bundle();
		Notes.storeInBundle(notes);
		b.put(NOTES, notes);
		b.put(DEEPEST, Statistics.deepestFloor);
		return b;
	}

	private static void number(Bundle saved, Bag bag) {
		Bundle[] kids = saved.getBundleArray(ITEMS);
		for (int i = 0; i < kids.length; i++) {
			Item item = bag.items.get(i);
			kids[i].put(ID, id(item));
			if (item instanceof Bag inner) number(kids[i], inner);
		}
	}

	private static Item[] worn(Belongings b) { return new Item[] {b.weapon, b.armor, b.artifact, b.misc, b.ring, b.secondWep}; }

	/** The hero without their belongings, place and hit points, which all travel by themselves. */
	static Bundle self(Hero h) {
		Bundle b = new Bundle();
		Belongings own = h.belongings;
		h.belongings = new Belongings(h);
		try {
			h.storeInBundle(b);
		} finally {
			h.belongings = own;
		}
		for (String key : new String[] {"pos", "prev_pos", "HP", "time"}) b.remove(key);
		b.put(STATE, new int[] {h.paralysed, h.rooted ? 1 : 0, h.flying ? 1 : 0, hidden(h), h.viewDistance});
		b.put(PACE, RealTime.turnsPerSecond());
		b.put(QUESTS, QuestLog.write(QuestLog.of(h)));
		return b;
	}

	/** Buff timers count from the floor's clock. It is added last, as it alone is no news. */
	static byte[] stamped(Bundle self) {
		self.put(NOW, Actor.now());
		return Saves.bytes(self);
	}

	// ---- the player's side ----

	/** The items a window knows, by the host's numbers. */
	public static final class Known {
		private Map<Integer, Item> items = new HashMap<>();
		private String labels = "";

		public Item item(int id) { return items.get(id); }

		/** The host's number for an item, or 0 for one it never mentioned. */
		public int id(Item item) {
			for (Map.Entry<Integer, Item> e : items.entrySet()) if (e.getValue() == item) return e.getKey();
			return 0;
		}
	}

	/** Makes the current hero {@code h} carry what the host says. */
	public static void readBag(Hero h, byte[] data, Known known) throws IOException {
		Bundle b = Saves.read(data);
		Hero current = Dungeon.hero;
		QuickSlot slots = Dungeon.quickslot;
		Map<Integer, Item> now = new HashMap<>();
		Item[] worn = new Item[WORN.length];
		List<Item> loose;
		// An item that arrives in a bag looks for a hero to reward and a quickslot to go to.
		Dungeon.hero = null;
		Dungeon.quickslot = new QuickSlot();
		try {
			Bundle labels = b.getBundle(KNOWN);
			if (!labels.toString().equals(known.labels)) {
				Scroll.restore(labels);
				Potion.restore(labels);
				Ring.restore(labels);
				known.labels = labels.toString();
			}
			for (int i = 0; i < WORN.length; i++) {
				if (b.contains(WORN[i])) worn[i] = item(b.getBundle(WORN[i]), h, known, now);
			}
			loose = items(b, h, known, now);
		} finally {
			Dungeon.hero = current;
			Dungeon.quickslot = slots;
		}
		known.items = now;

		// The effects of worn items belong to the item objects, which put them back when worn again.
		for (Buff x : new ArrayList<>(h.buffs())) if (inner(x.getClass())) drop(h, x);
		Belongings own = h.belongings;
		own.backpack.items.clear();
		own.backpack.items.addAll(loose);
		own.weapon = (KindOfWeapon) worn[0];
		own.armor = (Armor) worn[1];
		own.artifact = (Artifact) worn[2];
		own.misc = (KindofMisc) worn[3];
		own.ring = (Ring) worn[4];
		own.secondWep = (KindOfWeapon) worn[5];
		Belongings.bundleRestoring = true;
		int hidden = h.invisible; // an active cloak counts itself in again, but Self has the count
		try {
			for (Item i : new Item[] {own.weapon(), own.armor(), own.artifact(), own.misc(), own.ring(), own.secondWep()}) {
				if (i instanceof KindOfWeapon w) w.activate(h);
				else if (i instanceof EquipableItem e) e.activate(h);
			}
		} finally {
			Belongings.bundleRestoring = false;
			h.invisible = hidden;
		}
		Dungeon.quickslot.reset();
		Dungeon.quickslot.restorePlaceholders(b);
		int[] at = b.getIntArray(SLOTS);
		for (int i = 0; i < at.length && i < QuickSlot.SIZE; i++) if (now.get(at[i]) != null) Dungeon.quickslot.setSlot(i, now.get(at[i]));
		Dungeon.gold = b.getInt(GOLD);
		Dungeon.energy = b.getInt(ENERGY);
		Notes.restoreFromBundle(b.getBundle(NOTES));
		QuestLog.deepestOfAll(b.getInt(DEEPEST));
		settleAction(h);
	}

	private static List<Item> items(Bundle in, Hero h, Known known, Map<Integer, Item> now) throws IOException {
		List<Item> out = new ArrayList<>();
		for (Bundle b : in.getBundleArray(ITEMS)) out.add(item(b, h, known, now));
		return out;
	}

	private static Item item(Bundle b, Hero h, Known known, Map<Integer, Item> now) throws IOException {
		int id = b.getInt(ID);
		List<Item> kids = null;
		if (b.contains(ITEMS)) {
			kids = items(b, h, known, now);
			b.put(ITEMS, new ArrayList<Item>());
		}
		if (!(object(b) instanceof Item fresh)) throw new IOException("the bag holds something unknown");
		Item item = known.items.get(id);
		if (item != null && item.getClass() == fresh.getClass()) copy(fresh, item);
		else item = fresh;
		if (item instanceof Bag bag && kids != null) {
			bag.owner = h;
			bag.items.clear();
			bag.items.addAll(kids);
		}
		now.put(id, item);
		return item;
	}

	/** Makes the current hero {@code h} what the host says: level, strength, talents, buffs. */
	public static void readSelf(Hero h, byte[] data) throws IOException {
		Bundle b = Saves.read(data);
		Bundle[] buffs = b.getBundleArray(BUFFS);
		b.put(BUFFS, new ArrayList<Buff>());
		Globals.now(b.getFloat(NOW));
		RealTime.replicaPace = b.contains(PACE) ? b.getFloat(PACE) : 1; // older hosts do not say
		QuestLog.tell(b.contains(QUESTS) ? b.getBundle(QUESTS) : null);
		int pos = h.pos, hp = h.HP;
		int[] s = b.getIntArray(STATE);
		boolean hidden = h.invisible > 0;
		// Reading an actor gives it a new id if its own is taken, and here the owner is itself.
		Globals.apart(() -> {
			Belongings own = h.belongings;
			h.belongings = new Belongings(h);
			try {
				h.restoreFromBundle(b);
			} finally {
				h.belongings = own;
			}
			h.pos = pos;
			h.HP = hp;
			// These put themselves on the ability button as they are read, if they can be used. The game takes them off by its rules, which a window does not run.
			if (ActionIndicator.action instanceof Momentum || ActionIndicator.action instanceof Berserk || ActionIndicator.action instanceof MonkEnergy || ActionIndicator.action instanceof Combo)
				ActionIndicator.clearAction();
			mergeBuffs(h, buffs, s[3]);
		});
		h.paralysed = s[0];
		h.rooted = s[1] != 0;
		h.flying = s[2] != 0;
		h.invisible = s[3];
		seen(h, hidden);
		h.viewDistance = s[4];
		h.belongings.lostInventory(h.buff(LostInventory.class) != null);
		settleAction(h);
	}

	/** What makes this creature invisible in the windows. Being AFK only hides a hero from the rules. */
	static int hidden(Char c) { return c instanceof RtHero h && h.spdcoop$afk() ? c.invisible - 1 : c.invisible; }

	/** The fields the actor bundle leaves out: paralysed, rooted, flying, invisible, alignment. */
	static int[] fields(Char c) {
		return new int[] { c.paralysed, c.rooted ? 1 : 0, c.flying ? 1 : 0, hidden(c),
				c.alignment == null ? -1 : c.alignment.ordinal() };
	}

	/**
	 * Brings one creature that is already on the client's floor up to what the host says it is:
	 * stats, buffs and the fields the actor bundle leaves out. Its position and health keep what
	 * the host's move and damage messages have already given it.
	 */
	public static void merge(Char c, byte[] data) throws IOException {
		Bundle b = Saves.read(data);
		Bundle one = b.getBundle(Saves.ACTOR);
		if (one == null) throw new IOException("the save holds no creature");
		Bundle[] buffs = one.getBundleArray(BUFFS);
		one.put(BUFFS, new ArrayList<Buff>());
		int pos = c.pos, hp = c.HP;
		boolean hidden = c.invisible > 0;
		// Wearing its items again brings their effects back.
		if (c instanceof Hero) for (Buff x : new ArrayList<>(c.buffs())) if (inner(x.getClass())) c.remove(x);
		// A remote hero's items look for a hero to reward and a quickslot to go to; it is not this player's.
		Hero own = Dungeon.hero;
		QuickSlot slots = Dungeon.quickslot;
		Dungeon.hero = null;
		Dungeon.quickslot = new QuickSlot();
		try {
			// Reading an actor gives it a new id if its own is taken, and here the owner is already on the floor.
			Globals.apart(() -> {
				c.restoreFromBundle(one);
				// Its effects, though, do look at the player's own hero: some redraw what that hero sees.
				Dungeon.hero = own;
				Dungeon.quickslot = slots;
				c.pos = pos;
				c.HP = hp;
				int[] f = b.getIntArray(Saves.FIELDS);
				mergeBuffs(c, buffs, f != null && f.length == 5 ? f[3] : c.invisible);
				// Dropping that effect does not give the things back by itself, and without them a hero is drawn bare.
				if (c instanceof Hero h) h.belongings.lostInventory(h.buff(LostInventory.class) != null);
				// After the buffs: some count themselves in when they attach, and the host's count has them already.
				if (f != null && f.length == 5) {
					c.paralysed = f[0];
					c.rooted = f[1] != 0;
					c.flying = f[2] != 0;
					c.invisible = f[3];
					seen(c, hidden);
					if (f[4] >= 0) c.alignment = Char.Alignment.values()[f[4]];
				}
			});
		} finally {
			Dungeon.hero = own;
			Dungeon.quickslot = slots;
		}
	}

	/**
	 * Brings {@code c}'s buffs to the save's: one of the same class keeps its object, a new one attaches,
	 * the rest drop off.
	 *
	 * @param invisible how many things hide {@code c} now; one that ends shows it again only at 0
	 */
	private static void mergeBuffs(Char c, Bundle[] buffs, int invisible) {
		Map<String, Deque<Buff>> before = new HashMap<>();
		for (Buff x : c.buffs()) {
			if (!inner(x.getClass())) before.computeIfAbsent(x.getClass().getName(), k -> new ArrayDeque<>()).add(x);
		}
		for (Bundle one : buffs) {
			Deque<Buff> same = before.get(one.getString(CLASS));
			if (!(object(one) instanceof Buff fresh)) continue; // a worn item's own effect
			if (same == null || same.isEmpty()) {
				attach(c, fresh);
			} else {
				Buff x = same.poll();
				copy(fresh, x);
				x.target = c;
			}
		}
		c.invisible = invisible;
		for (Deque<Buff> gone : before.values()) for (Buff x : gone) drop(c, x);
	}

	/**
	 * Fades a creature that has just been hidden, or shows it again. An effect that ends does so by
	 * itself, but not a cloak: that goes with the bag, before the count of what hides its hero is here.
	 */
	private static void seen(Char c, boolean hidden) {
		if (c.sprite == null || hidden == c.invisible > 0) return;
		if (hidden) c.sprite.remove(CharSprite.State.INVISIBLE);
		else c.sprite.add(CharSprite.State.INVISIBLE);
	}

	/** Puts a buff on. Frost would freeze something in the bag as well, but the host has done that, and picked something else. */
	private static void attach(Char c, Buff x) {
		if (!(x instanceof Frost)) {
			x.attachTo(c);
			return;
		}
		x.target = c;
		if (c.add(x) && c.sprite != null) x.fx(true);
	}

	/**
	 * Takes everything off a creature that leaves this window. The game does that itself, but by its rules: a creature
	 * marked for the sacrificial fire would feed the window's copy of it, which then paid out before the host's.
	 */
	public static void strip(Char c) { for (Buff x : new ArrayList<>(c.buffs())) drop(c, x); }

	/** Takes a buff off without the rules its own way of ending would run. */
	private static void drop(Char c, Buff x) {
		c.remove(x);
		if (c.sprite != null) x.fx(false);
	}

	/** The action button may have been given a buff that was only read to be copied from. */
	private static void settleAction(Hero h) {
		if (!(ActionIndicator.action instanceof Buff shown) || h.buffs().contains(shown)) return;
		ActionIndicator.Action same = null;
		for (Buff x : h.buffs()) if (x.getClass() == shown.getClass()) same = (ActionIndicator.Action) x;
		if (same == null) ActionIndicator.clearAction();
		else ActionIndicator.setAction(same);
	}

	private static Object object(Bundle b) {
		Bundle box = new Bundle();
		box.put("it", b);
		return box.get("it");
	}

	/** Buffs that live inside an item object. A save leaves them out; wearing the item makes them. */
	private static boolean inner(Class<?> c) { return Reflection.isMemberClass(c) && !Reflection.isStatic(c); }

	private static void copy(Object from, Object to) {
		try {
			for (Class<?> k = from.getClass(); k != Object.class; k = k.getSuperclass()) {
				for (Field f : k.getDeclaredFields()) {
					if (Modifier.isStatic(f.getModifiers()) || f.isSynthetic()) continue;
					f.setAccessible(true);
					Object now = f.get(from);
					// What shows it on the screen is this window's own. Without it, it could never be turned off again.
					if (now == null && Gizmo.class.isAssignableFrom(f.getType())) continue;
					f.set(to, now);
				}
			}
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}
}
