package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlast;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.noosa.Game;
import com.watabou.utils.PathFinder;
import java.io.IOException;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;
import spdcoop.net.Messages;
import spdcoop.net.Protocol;
import spdcoop.server.GameServer;
import spdcoop.server.Lobby;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import spdcoop.server.Room;
import spdcoop.server.headless.Stage;

/** One run on many floors: two players part, meet again, and every floor waits while nobody is on it. */
public final class StairsCheck {
	/** An ally clever enough to follow a hero. Public, as the game's saves need it. */
	public static final class Friend extends Rat {
		public Friend() { intelligentAlly = true; }
	}

	private final NetCheck.Check check;
	private final GameServer server;
	private final List<NetCheck.Client> clients = new ArrayList<>();
	private long now = 1_000_000;

	private StairsCheck(NetCheck.Check check) throws IOException {
		this.check = check;
		server = new GameServer(0, InetAddress.getLoopbackAddress(), "", 4242);
	}

	static void run(NetCheck.Check check) {
		try {
			StairsCheck s = new StairsCheck(check);
			try {
				s.play();
			} finally {
				for (NetCheck.Client c : s.clients) c.conn.close(1000, "");
				s.server.close();
			}
		} catch (Exception e) {
			e.printStackTrace();
			check.check("players take the stairs", false, e.toString());
		}
	}

	private boolean until(int beats, BooleanSupplier done) throws IOException, InterruptedException {
		for (int i = 0; i < beats; i++) {
			if (i % 80 == 79) for (NetCheck.Client c : clients) if (!c.conn.closed()) c.send(new Messages.Ping(now));
			server.beat(now += 25);
			for (NetCheck.Client c : clients) c.read();
			if (done.getAsBoolean()) return true;
			Thread.sleep(1);
		}
		return false;
	}

	private NetCheck.Client join(String name, String cls) throws IOException, InterruptedException {
		NetCheck.Client c = new NetCheck.Client(server.port(), name, "", Protocol.VERSION, cls);
		c.watchFloor = true;
		clients.add(c);
		until(2000, () -> c.party > 0 && c.bags > 0);
		return c;
	}

	/** The floor a player's hero is on, as the host has it. */
	private Lobby.Slot slot(NetCheck.Client c) {
		for (Lobby.Slot s : server.lobby().slots()) for (Hero h : s.heroes()) if (h.id() == c.welcome.heroId()) return s;
		return null;
	}

	private Hero hero(NetCheck.Client c) {
		for (Hero h : slot(c).heroes()) if (h.id() == c.welcome.heroId()) return h;
		return null;
	}

	private void play() throws Exception {
		NetCheck.Client a = join("ann", "WARRIOR"), b = join("bob", "MAGE");
		Room first = slot(a).room();
		Hero ha = hero(a), hb = hero(b);
		calm(first);
		Level one = first.level();
		int w = one.width();
		LevelTransition down = one.getTransition(LevelTransition.Type.REGULAR_EXIT);

		// Ann walks onto the stairs with a click, carrying what she has.
		first.withHero(ha, () -> {
			Dungeon.gold += 33;
			ha.pos = beside(one, down.cell());
			Dungeon.observe();
		});
		until(20, () -> false);
		String had = belongings(first, ha);
		a.send(new Messages.Act(down.cell() % w, down.cell() / w));
		boolean gone = beatsUntil(4000, () -> slot(a).room() != first);
		Room second = slot(a).room();
		// Her window still shows the old floor, and a click in it must not move her on the new one.
		int stood = ha.pos;
		calm(second);
		a.send(new Messages.Act(far(second, ha) % second.level().width(), far(second, ha) / second.level().width()));
		beatsUntil(60, () -> false);
		boolean still = ha.pos == stood;
		int bags = a.bags;
		boolean came = until(400, () -> a.floors == 2 && a.bags > bags);
		until(20, () -> false);
		String da = differs(a), db = differs(b);
		check.check("a hero takes the stairs alone, and both players see their own floor", gone && came && a.snapshot.depth() == 2 && slot(b).room() == first
				&& !b.world.containsKey(ha.id()) && !a.world.containsKey(hb.id()) && stood == second.level().getTransition(LevelTransition.Type.REGULAR_ENTRANCE).cell() && da == null && db == null,
				"gone " + gone + ", came " + came + ", ann: " + da + ", bob: " + db);
		second.withHero(ha, () -> Notes.add(Notes.Landmark.ALCHEMY));
		int knew = b.bags;
		until(200, () -> b.bags > knew);
		String told = b.bag == null ? "" : spdcoop.server.Saves.read(b.bag).toString();
		check.check("whoever stays on the first floor gets the notes of the second, and how deep the others are", told.contains("\"spdcoop_deepest\":2") && told.contains("ALCHEMY"),
				told.replaceAll(".*(\"spdcoop_deepest\":\\d+).*", "$1") + " " + told.contains("ALCHEMY"));
		check.check("a click meant for the old floor does nothing on the new one", still, "from " + stood + " to " + ha.pos);
		String has = belongings(second, ha);
		check.check("a hero keeps everything on the way", had.equals(has) && a.gold == 33 && a.item(ThrowingStone.class) != null, had.equals(has) ? "" : had + " became " + has);
		check.check("everyone hears who is on which floor", a.where.equals("ann 2, bob 1") && b.where.equals(a.where), a.where + " / " + b.where);

		float c1 = first.clock(), c2 = second.clock();
		int goal = far(second, ha);
		a.send(new Messages.Act(goal % second.level().width(), goal / second.level().width()));
		boolean walked = until(4000, () -> ha.pos == goal);
		int there = NetCheck.step(first, hb) + hb.pos;
		b.send(new Messages.Act(there % w, there / w));
		walked &= until(400, () -> hb.pos == there);
		until(40, () -> false);
		da = differs(a);
		db = differs(b);
		check.check("both floors run at the same time", walked && first.clock() > c1 + 1 && second.clock() > c2 + 1 && da == null && db == null,
				String.format("%.1f s and %.1f s, ann: %s, bob: %s", first.clock() - c1, second.clock() - c2, da, db));

		a.send(new Messages.Chat("down here"));
		b.lines.clear();
		boolean heard = until(200, () -> b.chat.contains("down here"));
		check.check("players talk from floor to floor", heard, "");

		// Something falls first, and lands beside ann. Then bob jumps after it.
		int edge = hb.pos, hole = edge + NetCheck.step(first, hb);
		int mark = spare(first, hb.pos);
		first.withHero(hb, () -> {
			Level.set(hole, Terrain.CHASM);
			one.drop(new Gold(7), mark);
			one.drop(new StoneOfBlast(), hole);
		});
		boolean fell = until(200, () -> heap(second.level(), StoneOfBlast.class) != null);
		check.check("what falls down a chasm lands on the floor below", fell, "");
		int hp = hb.HP;
		Messages.Act over = new Messages.Act(hole % w, hole / w);
		b.send(over);
		boolean pestered = until(80, () -> b.question != null);
		check.check("one step at a chasm stops at the edge and asks nothing", !pestered && hb.pos == edge && hb.ready && hb.isAlive(), pestered + ", " + hb.pos + " at " + edge);
		boolean asked = false;
		int held = 0;
		for (; held < 100 && !asked; held++) { // the key stays down
			b.send(over);
			asked = until(2, () -> b.question != null);
		}
		check.check("walking on at it asks after half a second", asked && held * 2 * 0.025f > 0.4f && held * 2 * 0.025f < 0.8f, held * 2 * 0.025f + " s");
		if (asked) b.answer(0);
		boolean landed = until(400, () -> b.floors == 2 && a.world.containsKey(hb.id()) && hb.buff(Cripple.class) != null);
		until(40, () -> false);
		da = differs(a);
		db = differs(b);
		check.check("a hero jumps down a chasm and lands hurt beside the other", asked && landed && slot(b).room() == second && hb.HP < hp && da == null && db == null,
				"asked " + asked + ", landed " + landed + ", HP " + hp + " to " + hb.HP + ", ann: " + da + ", bob: " + db);

		c1 = first.clock();
		c2 = second.clock();
		int turns = first.actions();
		until(200, () -> false);
		check.check("a floor nobody is on stands still", first.clock() == c1 && first.actions() == turns && second.clock() > c2 + 4 && server.lobby().roomCount() == 2,
				String.format("%.2f s passed there, %.2f s here", first.clock() - c1, second.clock() - c2));

		// Each has an ally, both near enough to follow the one who leaves. Ann goes back up, and only hers follows.
		LevelTransition up = second.level().getTransition(LevelTransition.Type.REGULAR_ENTRANCE);
		second.withHero(ha, () -> {
			ha.pos = beside(second.level(), up.cell());
			PathFinder.buildDistanceMap(ha.pos, second.level().passable);
			int[] dist = PathFinder.distance.clone();
			for (int c = 0; c < dist.length; c++) if (dist[c] != Integer.MAX_VALUE && second.level().distance(c, ha.pos) == 4 && Actor.findChar(c) == null) hb.pos = c;
			Dungeon.observe();
		});
		Rat hers = ally(second, ha), his = ally(second, hb);
		int apart = second.level().distance(his.pos, ha.pos);
		until(20, () -> false);
		int uw = second.level().width();
		a.send(new Messages.Act(up.cell() % uw, up.cell() / uw));
		boolean back = until(4000, () -> a.floors == 3);
		until(40, () -> false);
		da = differs(a);
		db = differs(b);
		check.check("an ally follows its own hero", back && first.level().mobs.contains(hers) && a.world.containsKey(hers.id()) && !b.world.containsKey(hers.id())
				&& second.level().mobs.contains(his) && b.world.containsKey(his.id()) && apart <= 5, "hers above " + first.level().mobs.contains(hers) + ", his below " + second.level().mobs.contains(his) + ", his was " + apart + " away");
		check.check("a floor is as it was left, and runs on", slot(a).room() == first && first.clock() > c1 && first.clock() < c1 + 5 && one.heaps.get(mark) != null
				&& a.level.heaps.get(mark) != null && a.level.map[hole] == Terrain.CHASM && ha.pos == down.cell() && da == null && db == null,
				String.format("%.2f s later, dropped gold %s and %s, hole %d, at %d for stairs %d, ann: %s, bob: %s", first.clock() - c1, one.heaps.get(mark) != null, a.level.heaps.get(mark) != null, a.level.map[hole], ha.pos, down.cell(), da, db));

		NetCheck.Client c = join("cat", "ROGUE");
		until(20, () -> false);
		check.check("a newcomer starts beside whoever is highest up", slot(c).room() == first && c.snapshot.depth() == 1 && differs(c) == null, "cat: " + differs(c));
		c.conn.close(1000, "bye");
		clients.remove(c);
		until(400, () -> a.party == 2);

		tour(a, ha);

		for (NetCheck.Client x : clients) x.conn.close(1000, "bye");
		clients.clear();
		until(400, () -> server.lobby().playerCount() == 0);
		int left = server.lobby().roomCount();
		NetCheck.Client d = join("dan", "WARRIOR");
		until(20, () -> false);
		check.check("the run waits when everyone has left, and a new player starts at its top", left > 1 && server.lobby().roomCount() == left && d.snapshot.depth() == 1
				&& d.level.heaps.get(mark) != null && differs(d) == null, left + " floors, dan: " + differs(d));
	}

	/** Every floor there is, with the quest areas beside them: the hero arrives, and the window shows it. */
	private void tour(NetCheck.Client a, Hero ha) throws Exception {
		List<String> wrong = new ArrayList<>();
		int seen = 0;
		for (int depth = 2; depth <= 26; depth++) {
			boolean quest = depth >= 11 && depth <= 14 || depth >= 16 && depth <= 19;
			for (int branch = 0; branch <= (quest ? 1 : 0); branch++) {
				int floors = a.floors, d = depth, br = branch;
				slot(a).room().withHero(ha, () -> {
					ha.HP = ha.HT = 100_000;
					Level.beforeTransition();
					InterlevelScene.mode = InterlevelScene.Mode.RETURN;
					InterlevelScene.returnDepth = d;
					InterlevelScene.returnBranch = br;
					InterlevelScene.returnPos = -1;
					Game.switchScene(InterlevelScene.class);
				});
				boolean there = until(200, () -> a.floors > floors);
				boolean ready = until(400, () -> ha.ready);
				until(10, () -> false);
				Room r = slot(a).room();
				String diff = differs(a);
				if (!there || !ready || r.depth() != d || r.branch() != br || diff != null || !r.level().passable[ha.pos])
					wrong.add(d + (br > 0 ? " quest area" : "") + ": arrived " + there + ", ready " + ready + ", " + diff);
				seen++;
			}
		}
		check.check("a hero can arrive on every floor of the dungeon", wrong.isEmpty() && server.failures() == 0, seen + " floors" + (wrong.isEmpty() ? "" : ", " + wrong));
	}

	// ---- helpers ----

	/** Beats the host while no window reads anything. */
	private boolean beatsUntil(int beats, BooleanSupplier done) throws InterruptedException {
		for (int i = 0; i < beats; i++) {
			server.beat(now += 25);
			if (done.getAsBoolean()) return true;
			Thread.sleep(1);
		}
		return false;
	}

	/** What a player's window has wrong about their floor and everyone on it, or null. */
	private String differs(NetCheck.Client c) throws InterruptedException {
		String d = null;
		for (int i = 0; i < 100; i++) {
			c.read();
			Room room = slot(c).room();
			d = FloorCheck.compare(room, c);
			Map<Integer, String> host = new TreeMap<>(), window = new TreeMap<>();
			int w = room.level().width();
			List<Char> all = new ArrayList<>(room.heroes());
			all.addAll(room.level().mobs);
			for (Char x : all) host.put(x.id(), x.pos % w + "," + x.pos / w + " hp " + x.HP);
			c.world.forEach((id, v) -> window.put(id, v[0] + "," + v[1] + " hp " + v[2]));
			if (d == null && !host.equals(window)) d = "host " + host + ", window " + window;
			if (d == null && c.orphan) d = "news about a creature it never met";
			if (d == null) return null;
			Thread.sleep(5);
		}
		return d;
	}

	static void calm(Room room) {
		room.withGlobals(() -> {
			for (Mob m : new ArrayList<>(room.level().mobs)) Actor.remove(m);
			room.level().mobs.clear();
			for (Hero h : room.heroes()) h.HP = h.HT = 1000;
		});
	}

	/** Everything that must survive a trip: items, purse, quickslots and effects. */
	private static String belongings(Room room, Hero h) {
		String[] out = {null};
		room.withHero(h, () -> {
			List<String> all = new ArrayList<>();
			h.belongings.forEach(i -> all.add(i.toString()));
			for (int i = 0; i < 4; i++) all.add("slot " + Dungeon.quickslot.getItem(i));
			List<String> buffs = new ArrayList<>();
			for (Buff x : h.buffs()) {
				buffs.add(x.getClass().getSimpleName());
				if (!Actor.all().contains(x)) buffs.add("(stopped)");
			}
			buffs.sort(null);
			out[0] = all + ", " + Dungeon.gold + " gold, " + buffs;
		});
		return out[0];
	}

	private static Rat ally(Room room, Hero h) {
		Friend r = new Friend();
		room.withHero(h, () -> {
			r.pos = h.pos + NetCheck.step(room, h);
			r.alignment = Char.Alignment.ALLY;
			r.state = r.WANDERING;
			room.level().mobs.add(r);
			Stage.dress(r);
			Actor.add(r);
		});
		return r;
	}

	private static int beside(Level l, int cell) {
		for (int o : PathFinder.NEIGHBOURS8) if (l.passable[cell + o] && l.getTransition(cell + o) == null && Actor.findChar(cell + o) == null) return cell + o;
		throw new IllegalStateException("no way to the stairs");
	}

	/** An empty cell near this one that nobody is about to step on. */
	private static int spare(Room room, int from) {
		Level l = room.level();
		for (int c = 0; c < l.length(); c++) if (l.map[c] == Terrain.EMPTY && l.heaps.get(c) == null && l.distance(c, from) >= 3) return c;
		throw new IllegalStateException("no empty cell");
	}

	private static int far(Room room, Hero h) { return NetCheck.far(room, h); }

	private static Heap heap(Level l, Class<?> item) {
		for (Heap h : l.heaps.valueList()) if (h.items.stream().anyMatch(item::isInstance)) return h;
		return null;
	}
}
