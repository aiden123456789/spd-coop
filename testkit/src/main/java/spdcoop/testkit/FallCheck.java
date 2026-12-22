package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.noosa.Game;
import com.watabou.utils.PathFinder;
import java.io.IOException;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;
import spdcoop.api.Difficulty;
import spdcoop.net.Messages;
import spdcoop.net.Protocol;
import spdcoop.realtime.RtActor;
import spdcoop.realtime.Settings;
import spdcoop.server.GameServer;
import spdcoop.server.Lobby;
import spdcoop.server.Room;
import spdcoop.server.RunSave;

/** Heroes fall, get up, leave, come back, and outlive the host program; and in the end a run is lost. */
final class FallCheck {
	private static final Path SAVE = Path.of("saves", "check", "run.dat");

	private final NetCheck.Check check;
	private GameServer server;
	private final List<NetCheck.Client> clients = new ArrayList<>();
	private long now = 1_000_000;

	private FallCheck(NetCheck.Check check) throws IOException {
		this.check = check;
		Files.deleteIfExists(SAVE);
		server = open(false);
	}

	private static GameServer open(boolean resume) throws IOException {
		return new GameServer(0, InetAddress.getLoopbackAddress(), "", 4242, SAVE, resume);
	}

	static void run(NetCheck.Check check) {
		Difficulty before = Settings.difficulty();
		try {
			FallCheck f = new FallCheck(check);
			try {
				f.play();
			} finally {
				for (NetCheck.Client c : f.clients) c.conn.close(1000, "");
				f.server.close();
				Files.deleteIfExists(SAVE);
			}
		} catch (Exception e) {
			e.printStackTrace();
			check.check("heroes fall and get up", false, e.toString());
		} finally {
			Settings.difficulty(before);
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
		until(2000, () -> c.refused != null || c.party > 0 && c.bags > 0);
		until(20, () -> false);
		return c;
	}

	private void leave(NetCheck.Client c) throws IOException, InterruptedException {
		int n = server.lobby().playerCount();
		c.conn.close(1000, "bye");
		clients.remove(c);
		until(400, () -> server.lobby().playerCount() == n - 1);
	}

	private Room room(int id) {
		for (Lobby.Slot s : server.lobby().slots()) for (Hero h : s.heroes()) if (h.id() == id) return s.room();
		return null;
	}

	private Hero hero(NetCheck.Client c) {
		for (Lobby.Slot s : server.lobby().slots()) for (Hero h : s.heroes()) if (h.id() == c.welcome.heroId()) return h;
		return null;
	}

	private void play() throws Exception {
		Settings.difficulty(Difficulty.NORMAL);
		NetCheck.Client a = join("ann", "WARRIOR"), b = join("bob", "MAGE");
		Hero ha = hero(a), hb = hero(b);
		Room room = room(ha.id());
		Level l = room.level();
		int w = l.width();
		StairsCheck.calm(room);
		room.withHero(ha, () -> {
			Dungeon.gold = 12;
			new PotionOfHealing().quantity(2).collect();
			// Away from the stairs, so that getting up there is a move.
			PathFinder.buildDistanceMap(ha.pos, l.passable);
			int[] dist = PathFinder.distance.clone();
			for (int c = 0; c < dist.length; c++) if (dist[c] == 12 && l.heaps.get(c) == null && !l.avoid[c]) ha.pos = c;
			Dungeon.observe();
		});
		until(20, () -> false);

		// The blow lands while the rules are about bob, as a bomb of his would.
		String had = carries(room, ha);
		int seen = count(l.visited), fell = ha.pos, floors = a.floors;
		room.withHero(hb, () -> ha.damage(5000, new Gold()));
		boolean told = until(100, () -> a.respawn > 0 && b.world.get(ha.id())[2] <= 0);
		boolean[] clear = {false};
		room.withGlobals(() -> clear[0] = Actor.findChar(fell) == null);
		check.check("a fallen hero lies there, in nobody's way, with nothing lost or given away", told && clear[0] && count(l.visited) <= seen + 60 && had(ha, had) && b.where.equals(a.where)
				&& l.heaps.get(fell) == null && differs() == null, "told " + told + ", clear " + clear[0] + ", " + differs());

		boolean up = until(450, () -> a.floors > floors);
		int stairs = l.getTransition(null).cell();
		until(60, () -> ha.ready);
		until(20, () -> false);
		Heap pack = l.heaps.get(fell);
		check.check("after ten seconds they get up at the stairs with half their health", up && ha.isAlive() && ha.HP >= ha.HT / 2 && ha.HP <= ha.HT / 2 + 5 && l.distance(ha.pos, stairs) <= 1
				&& ha.ready && a.respawn == 0 && differs() == null, "HP " + ha.HP + " of " + ha.HT + ", " + differs());
		boolean[] kept = {false};
		room.withHero(ha, () -> kept[0] = ha.belongings.weapon() != null && ha.belongings.armor() != null && ha.belongings.getItem(PotionOfHealing.class) == null);
		check.check("they keep weapon and armour, and the rest waits in a backpack", kept[0] && ha.buff(LostInventory.class) != null && pack != null && pack.peek() instanceof LostBackpack
				&& a.own.buff(LostInventory.class) != null, "kept " + kept[0] + ", pack " + pack);

		// Bob cannot take it. Ann can.
		room.withHero(hb, () -> { hb.pos = fell; });
		until(20, () -> false);
		b.send(new Messages.Act(fell % w, fell / w));
		boolean refused = until(400, () -> b.lines.stream().anyMatch(x -> x.contains("Only ann")));
		room.withHero(hb, () -> hb.pos = away(room, fell));
		room.withHero(ha, () -> { ha.pos = fell; });
		until(20, () -> false);
		if (l.heaps.get(fell) != null) a.send(new Messages.Act(fell % w, fell / w));
		boolean got = until(400, () -> ha.buff(LostInventory.class) == null);
		until(20, () -> false);
		check.check("only its owner can pick a backpack up, and then has everything again", refused && got && had(ha, carries(room, ha)) && carries(room, ha).equals(had) && l.heaps.get(fell) == null,
				"refused " + refused + ", got " + got + ", had " + had + ", has " + carries(room, ha));

		// A friend beside them is quicker, and costs nothing.
		int again = ha.pos, n = a.floors;
		room.withHero(ha, () -> ha.damage(5000, new Gold()));
		until(20, () -> false);
		room.withHero(hb, () -> hb.pos = again + NetCheck.step(room, ha));
		long from = now;
		up = until(200, () -> a.floors > n);
		long took = now - from;
		until(40, () -> false);
		check.check("a friend helps them up where they fell, with everything", up && took >= 2900 && took < 4000 && l.distance(ha.pos, again) <= 1 && carries(room, ha).equals(had)
				&& ha.buff(LostInventory.class) == null && differs() == null, "took " + took + " ms, has " + carries(room, ha) + ", " + differs());

		ankhs(room, ha, hb, a, had);

		// Two returns are left after the first one. Then only a friend helps.
		room.withHero(hb, () -> hb.pos = away(room, ha.pos));
		int returns = 0;
		for (int i = 0; i < 4; i++) {
			int f = a.floors;
			a.respawn = -1;
			room.withHero(ha, () -> ha.damage(5000, new Gold()));
			until(20, () -> false);
			if (a.respawn == 0) break;
			room.withHero(hb, () -> hb.pos = away(room, ha.pos));
			if (until(450, () -> a.floors > f)) returns++;
			until(20, () -> false);
			room.withHero(hb, () -> hb.pos = away(room, ha.pos));
		}
		int f = a.floors;
		boolean stays = !until(500, () -> a.floors > f);
		long packs = l.heaps.valueList().stream().mapToLong(h -> h.items.stream().filter(i -> i instanceof LostBackpack).count()).sum();
		check.check("the fourth time nobody gets up alone", returns == 2 && stays && !ha.isAlive() && packs == 1, returns + " more returns, " + packs + " backpacks");

		// Ann leaves as she lies there, and comes back under the same name, whatever class she picks.
		leave(a);
		boolean gone = until(100, () -> !b.world.containsKey(ha.id()));
		NetCheck.Client twin = join("BOB", "ROGUE");
		clients.remove(twin);
		NetCheck.Client a2 = join("Ann", "HUNTRESS");
		check.check("whoever comes back under a name gets their hero back", gone && a2.welcome.heroId() == ha.id() && hero(a2) == ha && !ha.isAlive() && a2.respawn == 0 && differs() == null, differs());
		check.check("nobody can play under a name that is taken", twin.refused != null && twin.refused.contains("already playing"), twin.refused);
		int f2 = a2.floors;
		room.withHero(hb, () -> hb.pos = ha.pos + NetCheck.step(room, ha));
		up = until(200, () -> a2.floors > f2);
		until(20, () -> false);
		check.check("a friend can still help them up", up && ha.isAlive() && ha.buff(LostInventory.class) != null, "");

		saves(room, ha, hb, a2, b);
	}

	private void ankhs(Room room, Hero ha, Hero hb, NetCheck.Client a, String had) throws Exception {
		Ankh blessed = new Ankh();
		blessed.bless();
		int f = a.floors;
		room.withHero(ha, () -> {
			blessed.collect();
			ha.damage(5000, new Gold());
		});
		until(40, () -> false);
		boolean first = ha.isAlive() && a.floors == f && ha.belongings.getItem(Ankh.class) == null;

		room.withHero(hb, () -> hb.pos = away(room, ha.pos));
		room.withHero(ha, () -> {
			ha.buff(Invulnerability.class).detach(); // the blessing's
			new Ankh().collect();
			ha.damage(5000, new Gold());
		});
		boolean asked = until(100, () -> a.question != null);
		// Lying there while the window is open, with enemies and effects about, changes nothing.
		until(600, () -> false);
		boolean waits = a.question != null && !ha.isAlive() && a.floors == f;
		List<String> choices = a.question == null ? List.of() : a.question.choices();
		// Swap the armour for the potions, then go on.
		if (choices.size() >= 3) {
			a.answer(1);
			until(100, () -> a.question != null && a.question.kind() == Messages.Question.KIND_ITEM);
			a.answer(a.known.id(a.item(PotionOfHealing.class)));
			until(100, () -> a.question != null && a.question.kind() == Messages.Question.KIND_BUTTON);
			a.answer(choices.size() - 1);
		}
		boolean up = until(200, () -> a.floors > f && ha.isAlive());
		until(20, () -> false);
		boolean[] kept = {false};
		room.withHero(ha, () -> kept[0] = ha.belongings.weapon() != null && ha.belongings.armor() == null && ha.belongings.getItem(PotionOfHealing.class) != null);
		check.check("an ankh works: a blessed one at once, another after asking what to keep", first && asked && waits && up && kept[0] && differs() == null,
				"blessed " + first + ", asked " + asked + " " + choices + ", waits " + waits + ", up " + up + ", kept what was chosen " + kept[0] + ", " + differs());
		int at = pack(room.level());
		room.withHero(ha, () -> ha.pos = at);
		until(20, () -> false);
		if (at >= 0 && room.level().heaps.get(at) != null) a.send(new Messages.Act(at % room.level().width(), at / room.level().width()));
		until(400, () -> ha.buff(LostInventory.class) == null);
		until(20, () -> false);
		if (!carries(room, ha).equals(had)) check.check("the ankh's backpack gives everything back", false, "had " + had + ", has " + carries(room, ha));
	}

	/** The host program ends and starts again, with the heroes on two floors. */
	private void saves(Room room, Hero ha, Hero hb, NetCheck.Client a, NetCheck.Client b) throws Exception {
		send(room, hb, 3);
		until(200, () -> b.snapshot.depth() == 3);
		until(100, () -> false);
		Room third = room(hb.id());
		String annHad = carries(room, ha), bobHad = carries(third, hb);
		int annHp = ha.HP, bobPos = hb.pos;
		leave(a);
		until(5, () -> false);
		String one = look(room), three = look(third);
		int bobHp = hb.HP;
		float clock = third.clock();
		int annId = ha.id();
		b.conn.close(1000, "");
		clients.clear();
		server.close();
		String summary = RunSave.summary(SAVE);
		server = open(true);
		Room r1 = null, r3 = null;
		for (Room r : server.lobby().rooms()) if (r.depth() == 1) r1 = r; else if (r.depth() == 3) r3 = r;
		boolean floors = r1 != null && r3 != null && look(r1).equals(one) && look(r3).equals(three);
		check.check("a run outlives the host program", floors && summary != null && summary.contains("Ann".toLowerCase()) && summary.contains("floor 3"),
				summary + (floors ? "" : "\nwas " + one + "\nis  " + (r1 == null ? null : look(r1)) + "\nwas " + three + "\nis  " + (r3 == null ? null : look(r3))));

		NetCheck.Client a2 = join("ann", "WARRIOR"), b2 = join("bob", "MAGE");
		Hero na = hero(a2), nb = hero(b2);
		Room ra = room(na.id()), rb = room(nb.id());
		boolean same = ra == r1 && rb == r3 && na.id() == annId && carries(ra, na).equals(annHad) && carries(rb, nb).equals(bobHad) && Math.abs(na.HP - annHp) <= 2
				&& Math.abs(nb.HP - bobHp) <= 2 && rb.level().distance(nb.pos, bobPos) <= 1;
		check.check("everyone gets the hero they had", same && differs() == null, same ? "" + differs() : "ann had " + annHad + ", has " + carries(ra, na) + "; bob had " + bobHad + ", has " + carries(rb, nb));
		float began = rb.clock();
		until(400, () -> false);
		check.check("a floor from a save runs on from its own time", Math.abs(began - clock) < 3 && rb.clock() > began + 9 && rb.spins() == 0 && server.failures() == 0 && differs() == null,
				String.format("saved at %.1f, went on at %.1f, now %.1f, %s", clock, began, rb.clock(), differs()));

		lost(ra, na, a2, b2, nb);
	}

	/** Easy keeps everything; a boss floor gives no returns; and when nobody is left the run is over. */
	private void lost(Room ra, Hero ha, NetCheck.Client ann, NetCheck.Client b, Hero hb) throws Exception {
		Settings.difficulty(Difficulty.EASY);
		Room rb = room(hb.id());
		String had = carries(rb, hb);
		int f = b.floors;
		rb.withHero(hb, () -> hb.damage(5000, new Gold()));
		boolean up = until(500, () -> b.floors > f);
		until(20, () -> false);
		check.check("on easy a hero gets up with everything", up && carries(rb, hb).equals(had) && hb.buff(LostInventory.class) == null, "had " + had + ", has " + carries(rb, hb));
		Settings.difficulty(Difficulty.NORMAL);

		send(rb, hb, 5);
		until(200, () -> b.snapshot.depth() == 5);
		b.respawn = -1;
		Room boss = room(hb.id());
		boss.withHero(hb, () -> hb.damage(5000, new Gold()));
		until(40, () -> false);
		boolean none = b.respawn == 0;
		boolean on = !until(500, () -> b.snapshot.depth() == 1);
		boolean saved = Files.exists(SAVE);
		check.check("nobody gets up alone on a boss floor, and the run goes on while a friend lives", none && on && !hb.isAlive() && saved, "");

		leave(ann);
		until(500, () -> false);
		boolean waits = Files.exists(SAVE) && b.snapshot.depth() == 5 && !hb.isAlive();
		NetCheck.Client a = join("Ann", "WARRIOR");
		check.check("the run waits for a player who left with a living hero", waits && hero(a) == ha && ha.isAlive(), "");

		ra.withHero(ha, () -> ha.damage(5000, new Gold()));
		until(20, () -> false);
		boolean deleted = !Files.exists(SAVE);
		boolean anew = until(500, () -> a.snapshot.depth() == 1 && b.snapshot.depth() == 1 && a.own.isAlive() && b.own.isAlive());
		until(40, () -> false);
		Lobby.Slot slot = server.lobby().slots().get(0);
		check.check("when everyone has fallen the run is lost and a new one starts", deleted && anew && server.lobby().roomCount() == 1 && slot.size() == 2 && !slot.heroes().contains(ha)
				&& slot.heroes().get(0).lvl == 1 && Files.exists(SAVE) && server.failures() == 0, "deleted " + deleted + ", anew " + anew + ", " + server.lobby().roomCount() + " floors");

		// A file that is no save is refused, and left alone.
		for (NetCheck.Client c : clients) c.conn.close(1000, "");
		clients.clear();
		server.close();
		byte[] good = Files.readAllBytes(SAVE);
		Files.write(SAVE, java.util.Arrays.copyOf(good, good.length / 2));
		String why = null;
		try {
			open(true).close();
		} catch (IOException e) {
			why = String.valueOf(e.getMessage());
		}
		check.check("a damaged save is refused and not written over", why != null && Files.size(SAVE) == good.length / 2, why);
		server = open(false);
	}

	// ---- helpers ----

	private static void send(Room from, Hero h, int depth) {
		from.withHero(h, () -> {
			InterlevelScene.mode = InterlevelScene.Mode.RETURN;
			InterlevelScene.returnDepth = depth;
			InterlevelScene.returnBranch = 0;
			InterlevelScene.returnPos = -1;
			Game.switchScene(InterlevelScene.class);
		});
	}

	private static int count(boolean[] b) {
		int n = 0;
		for (boolean x : b) if (x) n++;
		return n;
	}

	private static int pack(Level l) {
		for (Heap h : l.heaps.valueList()) if (h.items.stream().anyMatch(i -> i instanceof LostBackpack)) return h.pos;
		return -1;
	}

	/** A cell at least five steps away with nobody on it. */
	private static int away(Room room, int from) {
		Level l = room.level();
		PathFinder.buildDistanceMap(from, l.passable);
		for (int c = 0; c < l.length(); c++) {
			if (PathFinder.distance[c] != Integer.MAX_VALUE && PathFinder.distance[c] > 5 && !l.avoid[c] && l.heaps.get(c) == null && l.getTransition(c) == null && Actor.findChar(c) == null) return c;
		}
		throw new IllegalStateException("nowhere to go");
	}

	/** Whether the hero still holds all that this line lists. Looks past a lost backpack, which hides things. */
	private static boolean had(Hero h, String line) { return line.startsWith(NetCheck.list(h).toString()); }

	private static String carries(Room room, Hero h) {
		String[] out = {null};
		room.withHero(h, () -> {
			List<String> slots = new ArrayList<>();
			for (int i = 0; i < 4; i++) slots.add(Dungeon.quickslot.getItem(i) == null ? "-" : Dungeon.quickslot.getItem(i).getClass().getSimpleName());
			out[0] = NetCheck.list(h) + ", " + Dungeon.gold + " gold, slots " + slots + ", level " + h.lvl;
		});
		return out[0];
	}

	/** Everything about a floor that a save must bring back, with how long each creature still waits. */
	private static String look(Room room) {
		Map<String, Object> out = new TreeMap<>(FloorCheck.floor(room.level()));
		room.withGlobals(() -> {
			Map<Integer, String> mobs = new TreeMap<>();
			for (Mob m : room.level().mobs) {
				List<String> buffs = new ArrayList<>();
				for (Buff x : m.buffs()) buffs.add(x.getClass().getSimpleName());
				buffs.sort(null);
				mobs.put(m.id(), m.getClass().getSimpleName() + " at " + m.pos + " HP " + m.HP + " waits " + Math.round(10 * (((RtActor) (Char) m).spdcoop$rtTime() - Actor.now())) + " " + buffs);
			}
			out.put("creatures", mobs);
		});
		return out.toString();
	}

	/** What any window has wrong, or null. */
	private String differs() throws InterruptedException {
		String d = null;
		for (int i = 0; i < 100; i++) {
			d = null;
			for (NetCheck.Client c : clients) {
				c.read();
				Room r = room(c.welcome.heroId());
				if (d == null) d = FloorCheck.compare(r, c);
				Map<Integer, String> host = new TreeMap<>(), window = new TreeMap<>();
				int w = r.level().width();
				List<Char> all = new ArrayList<>(r.heroes());
				all.addAll(r.level().mobs);
				for (Char x : all) host.put(x.id(), x.pos + " hp " + x.HP);
				c.world.forEach((id, v) -> window.put(id, (v[0] + v[1] * w) + " hp " + v[2]));
				if (d == null && !host.equals(window)) d = "host " + host + ", window " + window;
			}
			if (d == null) return null;
			Thread.sleep(5);
		}
		return d;
	}
}
