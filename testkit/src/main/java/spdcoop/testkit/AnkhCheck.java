package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack;
import com.shatteredpixel.shatteredpixeldungeon.items.TengusMask;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel.State;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.watabou.utils.PathFinder;
import java.util.ArrayList;
import java.util.List;
import spdcoop.net.Messages;
import spdcoop.realtime.RtHero;
import spdcoop.server.Room;

/** Heroes die at every stage of the Tengu's fight and come back with an ankh, and the fight has to go on to its end. */
final class AnkhCheck {
	/** When the hero dies, and whether the floor changes before their window is answered. */
	enum When { CELL, CELL_TO_HALLWAY, HALLWAY, HALLWAY_TO_ARENA, ARENA, ARENA_TO_END, CELL_TO_ARENA, CELL_TO_END, AFTER }
	enum How { BLESSED, PLAIN }

	private final FallCheck f;
	private final List<NetCheck.Client> clients = new ArrayList<>();
	private final List<Hero> heroes = new ArrayList<>();
	private Room room;
	private String story = "";

	private AnkhCheck(FallCheck f) { this.f = f; }

	/** Whoever is AFK when a boss's door shuts joins the fight when they are back. */
	static void away(NetCheck.Check check) {
		for (int who = 0; who < 2; who++) {
			int w = who;
			for (State s : new State[] {State.FIGHT_START, State.FIGHT_PAUSE, State.FIGHT_ARENA, State.WON}) {
				String name = (who == 0 ? "the first" : "the second") + " of the tengu's floor is AFK outside, and back at " + s;
				FallCheck.run(check, f -> new AnkhCheck(f).away(name, w, s, false));
			}
		}
		FallCheck.run(check, f -> new AnkhCheck(f).away("back from AFK with nobody left inside, one is with the tengu", 0, State.FIGHT_START, true));
		FallCheck.run(check, f -> new AnkhCheck(f).king("back from AFK outside the king's door, one is inside with the others"));
	}

	static void run(NetCheck.Check check, int party) {
		for (When when : When.values()) {
			for (How how : How.values()) {
				boolean later = when.name().contains("_TO_");
				if (later && (how == How.BLESSED || party == 1)) continue; // a blessed one asks nothing more, and alone nobody moves the fight on
				for (int who = 0; who < (party == 1 ? 1 : later ? 2 : 3); who++) {
					String name = "an ankh in the tengu's fight: " + when + ", " + how + ", " + (party == 1 ? "alone" : who == 2 ? "both" : who == 0 ? "the first of two" : "the second of two");
					int w = who;
					FallCheck.run(check, f -> new AnkhCheck(f).play(name, party, when, how, w));
				}
			}
		}
	}

	/** Somebody is AFK outside when the door shuts, and comes back while the fight is at this stage. */
	private void away(String name, int who, State back, boolean alone) throws Exception {
		clients.add(f.join("ann", "WARRIOR"));
		clients.add(f.join("bob", "MAGE"));
		for (NetCheck.Client c : clients) heroes.add(f.hero(c));
		down(10);
		int w = room.level().width(), before = f.failures();
		Hero gone = heroes.get(who), other = heroes.get(1 - who);
		afk(who, 10 + 14 * w);
		put(other, 8 + 25 * w);
		say("began " + state());
		boolean met = false;
		for (State s : new State[] {State.FIGHT_START, State.FIGHT_PAUSE, State.FIGHT_ARENA, State.WON}) {
			if (s == State.FIGHT_ARENA) put(other, 10 + 8 * w);
			else if (s != State.FIGHT_START) beat(other, () -> state() == s);
			f.until(20, () -> { live(); return false; });
			if (state() != s) break;
			if (s == State.FIGHT_START) beat(other, () -> tengu() < 160); // he has jumped, and laid traps
			if (s != back) continue;
			if (alone) {
				clients.get(1 - who).conn.close(1000, "bye");
				f.until(400, () -> room.heroes().size() == 1);
			}
			clients.get(who).send(new Messages.Order(Messages.Order.AFK, ""));
			f.until(100, () -> !((RtHero) gone).spdcoop$afk());
			met = alone ? meets(gone, null) : meets(gone, other);
			live();
			say("back " + where());
			if (alone) break;
		}
		boolean ok = met && (alone || state() == State.WON && way()) && f.failures() == before && (alone || f.differs() == null);
		f.check(name, ok, "met " + met + ", failures " + (f.failures() - before) + (alone ? "" : ", " + f.differs()) + " |" + story);
	}

	/** The same at the Dwarf King's door. */
	private void king(String name) throws Exception {
		clients.add(f.join("ann", "WARRIOR"));
		clients.add(f.join("bob", "MAGE"));
		for (NetCheck.Client c : clients) heroes.add(f.hero(c));
		down(20);
		Level l = room.level();
		int w = l.width(), door = -1, before = f.failures();
		for (int c = 0; c < l.length(); c++) if (l.map[c] == Terrain.DOOR) door = c;
		afk(0, door + 3 * w);
		put(heroes.get(1), door - 3 * w);
		f.until(20, () -> { live(); return false; });
		boolean shut = l.locked && !meets(heroes.get(0), heroes.get(1));
		clients.get(0).send(new Messages.Order(Messages.Order.AFK, ""));
		f.until(100, () -> !((RtHero) heroes.get(0)).spdcoop$afk());
		f.check(name, shut && meets(heroes.get(0), heroes.get(1)) && f.failures() == before, "shut " + shut + ", " + where());
	}

	private void down(int depth) throws Exception {
		for (int i = 0; i < 2; i++) {
			int n = i;
			FallCheck.send(f.room(heroes.get(i).id()), heroes.get(i), depth);
			f.until(200, () -> clients.get(n).snapshot.depth() == depth);
		}
		f.until(20, () -> false);
		room = f.room(heroes.get(0).id());
	}

	private void afk(int who, int cell) throws Exception {
		put(heroes.get(who), cell);
		clients.get(who).send(new Messages.Order(Messages.Order.AFK, ""));
		if (!f.until(100, () -> ((RtHero) heroes.get(who)).spdcoop$afk())) say("NOT AWAY");
	}

	private void beat(Hero h, java.util.function.BooleanSupplier done) throws Exception {
		int[] n = {0};
		f.until(4000, () -> {
			live();
			if (++n[0] % 8 == 0) room.withHero(h, () -> { for (Mob m : new ArrayList<>(room.level().mobs)) if (m instanceof Tengu && room.level().mobs.contains(m)) m.damage(25, h); });
			return done.getAsBoolean();
		});
	}

	private int tengu() {
		for (Mob m : room.level().mobs) if (m instanceof Tengu) return m.HP;
		return 0;
	}

	/** Whether this hero can walk to the boss, if he is there, and to the friend, on a cell of their own. */
	private boolean meets(Hero h, Hero friend) {
		boolean[] ok = {false};
		room.withGlobals(() -> {
			Level l = room.level();
			PathFinder.buildDistanceMap(h.pos, l.passable);
			ok[0] = l.passable[h.pos] && Actor.findChar(h.pos) == h;
			if (friend != null) ok[0] &= friend.pos != h.pos && PathFinder.distance[friend.pos] != Integer.MAX_VALUE;
			for (Mob m : l.mobs) if (m instanceof Tengu) ok[0] &= PathFinder.distance[m.pos] != Integer.MAX_VALUE;
		});
		return ok[0];
	}

	private void play(String name, int party, When when, How how, int who) throws Exception {
		clients.add(f.join("ann", "WARRIOR"));
		if (party > 1) clients.add(f.join("bob", "MAGE"));
		for (NetCheck.Client c : clients) heroes.add(f.hero(c));
		for (int i = 0; i < party; i++) {
			int n = i;
			FallCheck.send(f.room(heroes.get(i).id()), heroes.get(i), 10);
			f.until(200, () -> clients.get(n).snapshot.depth() == 10);
		}
		f.until(20, () -> false);
		room = f.room(heroes.get(0).id());
		int w = room.level().width(), before = f.failures();
		for (int i = 0; i < party; i++) put(heroes.get(i), 8 + 4 * i + 25 * w);
		say("began " + state());

		List<Integer> dead = who == 2 ? List.of(0, 1) : List.of(who);
		State[] order = {State.FIGHT_START, State.FIGHT_PAUSE, State.FIGHT_ARENA, State.WON};
		String from = when == When.AFTER ? "WON" : when.name().startsWith("CELL") ? "FIGHT_START" : when.name().startsWith("HALLWAY") ? "FIGHT_PAUSE" : "FIGHT_ARENA";
		String to = when.name().endsWith("TO_HALLWAY") ? "FIGHT_PAUSE" : when.name().endsWith("TO_ARENA") ? "FIGHT_ARENA" : when.name().endsWith("TO_END") ? "WON" : from;
		for (State s : order) {
			reach(s, dead);
			if (state() != s) break;
			if (s.name().equals(from)) for (int i : dead) die(i, how);
			if (s.name().equals(from)) wait(120);
			if (s.name().equals(to)) for (int i : dead) if (how == How.PLAIN) answer(i);
			if (s.name().equals(to)) wait(200);
		}
		wait(40);
		if (f.room(heroes.get(0).id()) == null) {
			f.check(name, false, "the run is over |" + story);
			return;
		}
		boolean alive = true;
		for (Hero h : heroes) alive &= h.isAlive();
		String packs = packs(how, dead);
		for (int i = 0; i < party; i++) {
			if (f.room(heroes.get(i).id()) != null && f.hero(clients.get(i)) != null) continue;
			f.check(name, false, "player " + i + " is gone, closed " + clients.get(i).conn.closed() + ", refused " + clients.get(i).refused + ", " + clients.get(i).lines + " |" + story + " packs " + packs);
			return;
		}
		// Everyone sees one of their own.
		int[] masks = {0, 0};
		for (Hero h : heroes) room.withHero(h, () -> {
			int n = 0;
			for (Heap heap : room.level().heaps.valueList()) for (Item i : heap.items) if (i instanceof TengusMask) n += i.quantity();
			masks[0] += n;
			masks[1] = Math.max(masks[1], n);
		});
		boolean ok = state() == State.WON && !room.level().locked && alive && way() && packs.isEmpty() && masks[0] == party && masks[1] == 1 && f.failures() == before && f.differs() == null;
		f.check(name, ok, state() + ", locked " + room.level().locked + ", alive " + alive + ", way out " + way() + ", packs [" + packs + "], masks " + masks[0] + ", failures "
				+ (f.failures() - before) + ", " + f.differs() + ", " + where() + " |" + story);
	}

	private void say(String s) { story += " " + s + ";"; }
	private void wait(int beats) throws Exception { f.until(beats, () -> { live(); return false; }); }
	private State state() { return ((PrisonBossLevel) room.level()).state(); }

	/** Whoever is up stays up: one bomb is enough for a hero of the first level. */
	private void live() { for (Hero h : heroes) if (h.isAlive()) h.HP = h.HT = 5000; }

	private void put(Hero h, int cell) {
		room.withHero(h, () -> {
			h.pos = cell;
			room.level().occupyCell(h);
		});
	}

	/** Plays on until the fight is at this stage. */
	private void reach(State s, List<Integer> dead) throws Exception {
		if (state() == s) return;
		if (s == State.FIGHT_ARENA) {
			for (Hero h : heroes) if (h.isAlive() && state() == State.FIGHT_PAUSE) put(h, 10 + 8 * room.level().width());
			f.until(20, () -> { live(); return false; });
		} else {
			int[] n = {0};
			f.until(4000, () -> {
				live();
				if (++n[0] % 8 == 0) for (Hero h : heroes) {
					if (!h.isAlive()) continue;
					room.withHero(h, () -> { for (Mob m : new ArrayList<>(room.level().mobs)) if (m instanceof Tengu && room.level().mobs.contains(m)) m.damage(25, h); });
					break;
				}
				return state() == s;
			});
			f.until(20, () -> { live(); return false; });
		}
		say("reached " + state() + (state() == s ? "" : " instead of " + s) + " " + where());
	}

	/** The Tengu does it himself if he is there and hits within ten seconds. */
	private void die(int i, How how) throws Exception {
		Hero h = heroes.get(i);
		int floors = clients.get(i).floors;
		room.withHero(h, () -> {
			Ankh ankh = new Ankh();
			if (how == How.BLESSED) ankh.bless();
			ankh.collect();
		});
		boolean[] his = {false};
		his[0] = f.until(400, () -> {
			for (Hero o : heroes) if (o != h && o.isAlive()) o.HP = o.HT = 5000;
			if (h.isAlive() && h.buff(Invulnerability.class) == null) h.HP = 1;
			return h.belongings.getItem(Ankh.class) == null || !h.isAlive();
		});
		if (!his[0]) room.withHero(h, () -> h.damage(5000, new Gold()));
		if (!h.isAlive() && heroes.stream().anyMatch(o -> o != h && o.isAlive())) {
			if (!f.uses(clients.get(i))) say(i + " CANNOT CHOOSE");
			f.until(40, () -> { live(); return h.isAlive(); });
		}
		boolean asked = how == How.BLESSED || f.until(100, () -> clients.get(i).question != null);
		live();
		say((his[0] ? "killed by him " : "killed ") + i + (asked ? "" : " AND NOT ASKED") + (how == How.BLESSED ? " alive " + h.isAlive() + " used " + (h.belongings.getItem(Ankh.class) == null) : ""));
	}

	private void answer(int i) throws Exception {
		NetCheck.Client c = clients.get(i);
		if (c.question == null) {
			say(i + " HAS NO WINDOW");
			return;
		}
		c.answer(c.question.choices().size() - 1);
		boolean up = f.until(200, () -> heroes.get(i).isAlive());
		live();
		boolean[] open = {false};
		room.withGlobals(() -> open[0] = room.level().passable[heroes.get(i).pos] && Actor.findChar(heroes.get(i).pos) == heroes.get(i));
		say(i + (up ? " up" : " NOT UP") + (open[0] ? "" : " IN ROCK") + " in " + state() + " " + where());
	}

	/** Everyone who left a backpack can walk to it and gets all of it back. */
	private String packs(How how, List<Integer> dead) throws Exception {
		if (how == How.BLESSED) return "";
		String wrong = "";
		for (int i : dead) {
			Hero h = heroes.get(i);
			boolean[] got = {false};
			for (int round = 0; round < 4 && !got[0]; round++) {
				f.until(80, () -> false); // long enough for everybody to be heard from
				for (Heap heap : room.level().heaps.valueList()) {
					if (heap.items.stream().noneMatch(x -> x instanceof LostBackpack)) continue;
					int cell = heap.pos, w = room.level().width();
					boolean[] near = {false};
					for (Hero o : heroes) if (o != h && o.pos == cell) room.withHero(o, () -> { // a friend steps aside
						for (int c = room.level().length() - 1; c >= 0; c--) if (room.level().passable[c] && room.level().heaps.get(c) == null && Actor.findChar(c) == null) o.pos = c;
					});
					room.withHero(h, () -> {
						PathFinder.buildDistanceMap(h.pos, room.level().passable);
						near[0] = PathFinder.distance[cell] != Integer.MAX_VALUE;
						if (near[0] && Actor.findChar(cell) == null) h.pos = cell;
					});
					if (!near[0]) wrong += "one out of reach at " + cell % w + "," + cell / w + " ";
					f.until(20, () -> false);
					for (int t = 0; t < 4 && h.buff(LostInventory.class) != null; t++) {
						clients.get(i).send(new Messages.Act(cell % w, cell / w));
						f.until(60, () -> h.buff(LostInventory.class) == null);
					}
				}
				got[0] = h.buff(LostInventory.class) == null;
			}
			if (got[0]) continue;
			wrong += i + " never got theirs, lost " + (h.buff(LostInventory.class) != null) + ", lying:";
			for (Heap heap : room.level().heaps.valueList()) for (Item x : heap.items) if (x instanceof LostBackpack) wrong += " " + x.name() + " " + heap.pos % room.level().width() + "," + heap.pos / room.level().width() + " under " + heap.items.indexOf(x) + " of " + heap.items.size() + " " + heap.type;
			wrong += " said " + clients.get(i).lines;
		}
		return wrong;
	}

	private boolean way() {
		boolean[] ok = {false};
		room.withGlobals(() -> {
			Level l = room.level();
			LevelTransition t = l.getTransition(LevelTransition.Type.REGULAR_EXIT);
			if (t == null) return;
			PathFinder.buildDistanceMap(t.cell(), l.passable);
			ok[0] = true;
			for (Hero h : heroes) ok[0] &= PathFinder.distance[h.pos] != Integer.MAX_VALUE;
		});
		return ok[0];
	}

	private String where() {
		int w = room.level().width();
		String s = "at";
		for (Hero h : heroes) s += " " + h.pos % w + "," + h.pos / w;
		for (Mob m : room.level().mobs) if (m.alignment == Char.Alignment.ENEMY) s += " tengu " + m.pos % w + "," + m.pos / w + " " + m.HP;
		return s;
	}
}
