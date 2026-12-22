package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import java.io.IOException;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;
import spdcoop.api.AttackMode;
import spdcoop.net.Codec;
import spdcoop.net.Deltas;
import spdcoop.net.Message;
import spdcoop.net.Messages;
import spdcoop.net.Messages.Delta;
import spdcoop.net.Protocol;
import spdcoop.server.GameServer;
import spdcoop.server.Globals;
import spdcoop.server.Lobby;
import spdcoop.server.Room;
import spdcoop.server.Saves;
import spdcoop.server.headless.Stage;
import spdcoop.server.ws.WsConnection;

/** Two players join a real server over real sockets, walk, fight, die and leave. */
final class NetCheck {
	interface Check { void check(String name, boolean ok, String detail); }

	/** A player's end: only what the messages said, never a look at the server's state. */
	private static final class Client {
		final WsConnection conn;
		Messages.Welcome welcome;
		Messages.Snapshot snapshot;
		String refused;
		int swings, party;
		boolean orphan;
		/** The host says this player's hero is in a fight. */
		boolean fighting;
		int foeTurns;
		float foeTurn;
		/** Another hero's arrival changed this player's quickslots. */
		boolean slotsTaken;
		/** Actor id to {x, y, hp}, built from the snapshot and the deltas alone. */
		final Map<Integer, int[]> world = new TreeMap<>();

		Client(int port, String name, String password, int proto, String cls) throws IOException {
			conn = WsConnection.connect("127.0.0.1", port, 5000);
			send(new Messages.Hello(proto, "4.0.4", name, password, cls));
		}

		void send(Message m) throws IOException { conn.send(Codec.encode(m)); }

		void read() {
			List<byte[]> in = new ArrayList<>();
			conn.drain(in);
			for (byte[] b : in) {
				Message m = Codec.decode(b);
				if (m instanceof Messages.Welcome x) welcome = x;
				else if (m instanceof Messages.Refuse x) refused = x.reason();
				else if (m instanceof Messages.Snapshot x) snapshot(x);
				else if (m instanceof Messages.Event x && x.event() instanceof Messages.Swing) swings++;
				else if (m instanceof Messages.Party x) party = x.members().size();
				else if (m instanceof Delta x) for (Delta.Change c : x.changes()) change(c);
			}
		}

		private void snapshot(Messages.Snapshot s) {
			snapshot = s;
			// A real client has a game to itself. Here the server's floor shares these statics, so
			// give the load its own instead of letting it clear the server's.
			Bundle ids = new Bundle();
			Actor.storeNextID(ids);
			Globals.fresh();
			Dungeon.quickslot = new QuickSlot();
			try {
				Saves.load(s.depth(), s.floor(), s.hero());
			} catch (IOException e) {
				throw new IllegalStateException(e);
			}
			Actor.restoreNextID(ids);
			put(Dungeon.hero);
			for (Mob m : Dungeon.level.mobs) put(m);
		}

		private void change(Delta.Change c) {
			int[] at = world.get(c.entityId());
			if (at == null && c.kind() != Delta.KIND_ADD) {
				orphan = true;
				return;
			}
			switch (c.kind()) {
				case Delta.KIND_MOVE -> { int[] xy = Deltas.readMove(c.payload()); at[0] = xy[0]; at[1] = xy[1]; }
				case Delta.KIND_HP -> at[2] = Deltas.readHp(c.payload());
				case Delta.KIND_STATE -> {
					if (c.entityId() == welcome.heroId()) fighting = (c.payload()[0] & Delta.STATE_FIGHTING) != 0;
				}
				case Delta.KIND_FOE_TURN -> {
					if (c.entityId() == welcome.heroId()) { foeTurns++; foeTurn = Deltas.readFoeTurn(c.payload())[0]; }
				}
				case Delta.KIND_REMOVE -> world.remove(c.entityId());
				case Delta.KIND_ADD -> {
					try {
						QuickSlot mine = Dungeon.quickslot;
						Item first = mine.getItem(0), second = mine.getItem(1);
						Char ch = Saves.readActor(c.payload());
						slotsTaken |= Dungeon.quickslot != mine || mine.getItem(0) != first || mine.getItem(1) != second;
						world.put(c.entityId(), new int[] {ch.pos % width(), ch.pos / width(), ch.HP});
					} catch (IOException e) {
						throw new IllegalStateException(e);
					}
				}
				default -> { }
			}
		}

		private int width;
		private int width() { return width; }

		private void put(Char c) {
			width = Dungeon.level.width();
			world.put(c.id(), new int[] {c.pos % width, c.pos / width, c.HP});
		}

		int[] me() { return world.get(welcome.heroId()); }
	}

	private final Check check;
	private final GameServer server;
	private final List<Client> clients = new ArrayList<>();
	private long now = 1_000_000;

	private NetCheck(Check check) throws IOException {
		this.check = check;
		server = new GameServer(0, InetAddress.getLoopbackAddress(), "sesame", 4242);
	}

	static void run(Check check) {
		try {
			NetCheck n = new NetCheck(check);
			try {
				n.play();
			} finally {
				for (Client c : n.clients) c.conn.close(1000, "");
				n.server.close();
			}
		} catch (IOException | InterruptedException | RuntimeException e) {
			e.printStackTrace();
			check.check("two players play over the network", false, e.toString());
		}
	}

	/** Beats the server until {@code done}, giving the sockets time to deliver. */
	private boolean until(int beats, BooleanSupplier done) throws InterruptedException, IOException {
		for (int i = 0; i < beats; i++) {
			// A real client pings every couple of seconds; without that it counts as gone.
			if (i % 80 == 79) for (Client c : clients) if (!c.conn.closed()) c.send(new Messages.Ping(now));
			server.beat(now += 25);
			for (Client c : clients) c.read();
			if (done.getAsBoolean()) return true;
			Thread.sleep(1);
		}
		return false;
	}

	private Client join(String name, String password, int proto) throws IOException, InterruptedException {
		Client c = new Client(server.port(), name, password, proto, name.equals("bob") ? "MAGE" : "WARRIOR");
		clients.add(c);
		until(2000, () -> c.refused != null || c.party > 0);
		return c;
	}

	/**
	 * How this client's picture differs from the server's floor, or null. What the last beat sent may
	 * still be on its way, so this reads for up to a second - without beating the server, so that a
	 * change it failed to send stays missing.
	 */
	private String differs(Client c) throws InterruptedException {
		String d = compare(c);
		for (int i = 0; d != null && i < 200; i++) {
			Thread.sleep(5);
			c.read();
			d = compare(c);
		}
		return d;
	}

	private String compare(Client c) {
		Room room = server.lobby().rooms().get(0);
		String[] out = {null};
		room.withGlobals(() -> {
			Map<Integer, String> truth = new TreeMap<>(), seen = new TreeMap<>();
			int w = room.level().width();
			List<Char> all = new ArrayList<>(room.heroes());
			all.addAll(room.level().mobs);
			for (Char x : all) truth.put(x.id(), x.pos % w + "," + x.pos / w + " hp " + x.HP);
			c.world.forEach((id, v) -> seen.put(id, v[0] + "," + v[1] + " hp " + v[2]));
			if (!truth.equals(seen)) out[0] = "server " + truth + " client " + seen;
		});
		return out[0];
	}

	private void play() throws IOException, InterruptedException {
		Client wrong = join("eve", "guess", Protocol.VERSION);
		Client old = join("old", "sesame", 1);
		check.check("a wrong password or an old version is refused", "Wrong password".equals(wrong.refused) && old.refused != null
				&& server.lobby().playerCount() == 0, wrong.refused + " / " + old.refused);
		clients.clear();

		Client a = join("ann", "sesame", Protocol.VERSION);
		// Long enough for the floor to be hunting ann, which bob's copy then has to cope with.
		until(200, () -> false);
		Client b = join("bob", "sesame", Protocol.VERSION);
		check.check("two players join one floor", server.lobby().rooms().size() == 1 && server.lobby().playerCount() == 2
				&& a.world.containsKey(b.welcome.heroId()) && b.world.containsKey(a.welcome.heroId()),
				"snapshot " + (a.snapshot.floor().length + a.snapshot.hero().length) + " bytes");
		check.check("another hero's arrival leaves a player's quickslots alone", !a.slotsTaken && !b.slotsTaken, "");

		Lobby.Slot slot = server.lobby().slots().get(0);
		Room room = slot.room();
		Hero ha = slot.heroes().get(0), hb = slot.heroes().get(1);
		room.withGlobals(() -> {
			for (Mob m : new ArrayList<>(room.level().mobs)) Actor.remove(m);
			room.level().mobs.clear();
			ha.HP = ha.HT = hb.HP = hb.HT = 1000;
		});
		until(20, () -> false);

		// Walk somewhere with one click, and step with the keys.
		int start = ha.pos, goal = far(room, ha);
		int w = room.level().width();
		a.send(new Messages.Act(goal % w, goal / w));
		boolean arrived = until(4000, () -> a.me()[0] == goal % w && a.me()[1] == goal / w);
		until(40, () -> false);
		int from = hb.pos, dir = step(room, hb);
		b.send(new Messages.Move((from + dir) % w - from % w, (from + dir) / w - from / w));
		boolean stepped = until(2000, () -> hb.pos == from + dir);
		until(40, () -> false);
		String da = differs(a), db = differs(b);
		check.check("clicks and keys move heroes, and both players see it", arrived && stepped && da == null && db == null,
				"from " + start + " to " + goal + ", at " + ha.pos + " ready " + ha.ready + " doing " + ha.curAction + ": arrived " + arrived + ", stepped " + stepped + (da == null ? "" : ", ann: " + da) + (db == null ? "" : ", bob: " + db));

		// Nonsense from a client changes nothing.
		int before = ha.pos;
		a.send(new Messages.Act(-5, 100_000));
		a.send(new Messages.Target(987654));
		a.send(new Messages.UseItem(99, 1, 1));
		until(80, () -> false);
		check.check("nonsense from a player is ignored", ha.pos == before && !a.conn.closed(), "");

		boolean calm = !a.fighting && !b.fighting;
		int quiet = a.foeTurns;
		// Both fight, in their own modes; one of the rats arrives mid-game.
		Rat[] rats = {rat(room, ha), rat(room, hb)};
		a.send(new Messages.Mode(AttackMode.AUTO));
		// Auto carries on a fight the player starts, so ann clicks the rat once - after seeing it, since
		// a new enemy coming into view stops whatever the hero is doing.
		until(40, () -> false);
		a.send(new Messages.Act(rats[0].pos % w, rats[0].pos / w));
		b.send(new Messages.Mode(AttackMode.MANUAL));
		int swings = a.swings;
		until(400, () -> false);
		int untouched = rats[1].HT - rats[1].HP;
		b.send(new Messages.Target(rats[1].id()));
		b.send(new Messages.Attack(true));
		boolean hurt = until(4000, () -> rats[0].HP < rats[0].HT && rats[1].HP < rats[1].HT);
		b.send(new Messages.Attack(false));
		until(40, () -> false);
		check.check("both players are told when their hero is in a fight", calm && a.fighting && b.fighting, calm + " " + a.fighting + " " + b.fighting);
		check.check("each player is told of the turns of the enemy they face", a.foeTurns > quiet + 2 && b.foeTurns > 2 && Math.abs(a.foeTurn - 0.75f) < 0.06f && Math.abs(b.foeTurn - 0.75f) < 0.06f,
				String.format("%d and %d turns, of %.2f and %.2f s", a.foeTurns - quiet, b.foeTurns, a.foeTurn, b.foeTurn));
		da = differs(a);
		db = differs(b);
		check.check("two players fight on one floor", hurt && untouched == 0 && a.swings > swings && da == null && db == null,
				"rats lost " + (rats[0].HT - rats[0].HP) + " and " + (rats[1].HT - rats[1].HP) + " HP, " + (a.swings - swings) + " swings seen"
						+ (da == null ? "" : ", ann: " + da) + (db == null ? "" : ", bob: " + db));

		// One dies; the other keeps playing at the normal pace.
		float clock = room.clock();
		int turns = room.actions();
		room.withHero(ha, () -> ha.die(null));
		boolean told = until(2000, () -> a.me()[2] <= 0 && b.world.get(a.welcome.heroId())[2] <= 0);
		until(400, () -> false);
		float passed = room.clock() - clock;
		int rate = Math.round((room.actions() - turns) / passed);
		check.check("one hero's death leaves the floor running for the other", told && hb.isAlive() && passed >= 9.9f && rate < 200 && room.spins() == 0,
				String.format("%.1f s played on, %d turns a second, %d stuck", passed, rate, room.spins()));

		// The first player leaves, and the hero goes with them.
		int gone = a.welcome.heroId();
		a.conn.close(1000, "bye");
		clients.remove(a);
		boolean left = until(2000, () -> !b.world.containsKey(gone) && b.party == 1);
		until(200, () -> false);
		db = differs(b);
		check.check("a player who leaves takes their hero along", left && room.heroes().size() == 1 && db == null && !b.orphan,
				db == null ? "" : db);

		// Silence for too long ends the connection, and an empty floor closes.
		now += 60_000;
		boolean dropped = until(2000, b.conn::closed);
		check.check("a silent player is dropped and the floor closes", dropped && server.lobby().roomCount() == 0, b.conn.closeReason());
	}

	private static Rat rat(Room room, Hero h) {
		Rat rat = new Rat();
		rat.HP = rat.HT = 100_000;
		room.withGlobals(() -> {
			for (int o : PathFinder.NEIGHBOURS8) {
				if (!room.level().passable[h.pos + o] || Actor.findChar(h.pos + o) != null) continue;
				rat.pos = h.pos + o;
				break;
			}
			room.level().mobs.add(rat);
			Stage.dress(rat);
			Actor.add(rat);
		});
		return rat;
	}

	/** A cell some steps away with nothing on it that a click would do instead of walking. */
	private static int far(Room room, Hero h) {
		int[] best = {h.pos};
		room.withGlobals(() -> {
			// The game only finds paths over cells the players have seen.
			boolean[] known = new boolean[room.level().length()];
			for (int c = 0; c < known.length; c++) known[c] = room.level().passable[c] && room.level().visited[c];
			PathFinder.buildDistanceMap(h.pos, known);
			int most = 0;
			for (int c = 0; c < room.level().length(); c++) {
				int d = PathFinder.distance[c];
				if (d == Integer.MAX_VALUE || d > 8 || d <= most || !plain(room, c)) continue;
				most = d;
				best[0] = c;
			}
		});
		return best[0];
	}

	private static boolean plain(Room room, int c) {
		return room.level().passable[c] && !room.level().avoid[c] && room.level().heaps.get(c) == null
				&& room.level().getTransition(c) == null && Actor.findChar(c) == null;
	}

	/** The offset of a free cell beside the hero. */
	private static int step(Room room, Hero h) {
		int[] out = {0};
		room.withGlobals(() -> { for (int o : PathFinder.NEIGHBOURS8) if (plain(room, h.pos + o)) out[0] = o; });
		return out[0];
	}
}
