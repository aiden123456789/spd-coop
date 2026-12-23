package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import java.io.IOException;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import spdcoop.net.Messages;
import spdcoop.net.Protocol;
import spdcoop.server.GameServer;
import spdcoop.server.Room;
import spdcoop.server.Server;
import spdcoop.server.Stands;

/** Nobody is in the dungeon: everyone waits, the first player starts, and the floor is made for all of them. */
final class WaitCheck {
	private static final long SEED = 8181;
	private final NetCheck.Check check;
	private final GameServer server;
	private final List<NetCheck.Client> clients = new ArrayList<>();
	private long now = 1_000_000;

	private WaitCheck(NetCheck.Check check) throws IOException {
		this.check = check;
		server = new GameServer(0, InetAddress.getLoopbackAddress(), "", SEED);
		server.host(GameServer.fingerprint("secret of gil"));
	}

	static void run(NetCheck.Check check) {
		try {
			WaitCheck c = new WaitCheck(check);
			List<String> found;
			try {
				found = c.play();
			} finally {
				for (NetCheck.Client x : c.clients) x.conn.close(1000, "");
				c.server.close();
			}
			List<String> alone = made(1), three = made(3);
			check.check("the first floor is made for everyone who starts together", found.equals(three) && three.size() > alone.size(),
					differ(found, three) + found.size() + " items, " + three.size() + " for three, " + alone.size() + " for one");
		} catch (Exception e) {
			e.printStackTrace();
			check.check("players wait for each other", false, e.toString());
		}
	}

	private static String differ(List<String> a, List<String> b) {
		List<String> x = new ArrayList<>(a), y = new ArrayList<>(b);
		x.removeAll(b);
		y.removeAll(a);
		return x + " or " + y + ", ";
	}

	private static List<String> made(int living) {
		Server s = new Server();
		s.start(SEED);
		return items(s.open(1, 0, Room.hero(HeroClass.WARRIOR), living, new Stands.Recording()));
	}

	/** What lies there, but not where: the game puts its guidebook anywhere. */
	private static List<String> items(Room room) {
		List<String> all = new ArrayList<>();
		for (Heap h : room.level().heaps.valueList()) for (Item i : h.items) all.add(i.getClass().getSimpleName());
		all.sort(null);
		return all;
	}

	private boolean until(int beats, BooleanSupplier done) throws IOException, InterruptedException {
		for (int i = 0; i < beats; i++) {
			server.beat(now += 25);
			if (i % 80 == 79) for (NetCheck.Client c : clients) if (!c.conn.closed()) c.send(new Messages.Ping(now));
			Thread.sleep(1);
			for (NetCheck.Client c : clients) c.read();
			if (done.getAsBoolean()) return true;
		}
		return false;
	}

	/** Gil, hal and ida do not go down by themselves. */
	private NetCheck.Client join(String name) throws IOException, InterruptedException {
		NetCheck.Client c = new NetCheck.Client(server.port(), name, "", Protocol.VERSION, "WARRIOR");
		clients.add(c);
		until(2000, () -> c.party > 0);
		return c;
	}

	private void leave(NetCheck.Client c) throws IOException, InterruptedException {
		clients.remove(c);
		c.conn.close(1000, "");
		until(40, () -> false);
	}

	private static void order(NetCheck.Client c, int what) throws IOException { c.send(new Messages.Order(what, "")); }

	/** Whether anybody got in within a second. */
	private boolean begins() throws IOException, InterruptedException {
		return until(40, () -> clients.stream().anyMatch(c -> c.welcome != null));
	}

	private List<String> play() throws IOException, InterruptedException {
		int ready = Messages.Order.READY;
		NetCheck.Client gil = join("gil"), hal = join("hal"), ida = join("ida");
		boolean waits = until(40, () -> gil.party == 3) && gil.waiting && server.lobby().roomCount() == 0 && gil.members.get(0).name().equals("gil");
		check.check("with nobody in the dungeon everyone waits, and no floor is made yet", waits, "" + gil.members);

		gil.enter();
		boolean early = begins();
		order(hal, ready);
		order(ida, ready);
		boolean seen = until(40, () -> gil.members.stream().filter(Messages.Party.Member::ready).count() == 2);
		hal.enter();
		boolean other = begins();
		order(ida, Messages.Order.NOT_READY);
		until(5, () -> false);
		gil.enter();
		boolean unready = begins();
		check.check("only the first player starts the game, and only when the others are ready", !early && seen && !other && !unready, early + ", " + seen + ", " + other + ", " + unready);

		ida.send(new Messages.Order(Messages.Order.KICK, "hal"));
		gil.send(new Messages.Order(Messages.Order.KICK, "GIL"));
		boolean safe = !until(40, () -> hal.conn.closed() || gil.conn.closed());
		NetCheck.Client jo = new NetCheck.Client(server.port(), "ida2", "", Protocol.VERSION, "WARRIOR");
		clients.add(jo);
		until(200, () -> gil.party == 4);
		gil.send(new Messages.Order(Messages.Order.KICK, "ida2"));
		boolean gone = until(200, jo.conn::closed) && jo.conn.closeReason().equals("You were removed from the game") && until(40, () -> gil.party == 3);
		clients.remove(jo);
		boolean marked = gil.members.stream().allMatch(m -> m.op() == m.name().equals("gil"));
		check.check("the host can send somebody away, and nobody else can", safe && gone && marked, safe + ", " + gone + ", " + gil.members);

		leave(gil);
		NetCheck.Client again = join("gil");
		boolean next = until(40, () -> hal.party == 3) && hal.members.get(0).name().equals("hal");
		order(ida, ready);
		order(again, ready);
		until(5, () -> false);
		hal.enter();
		boolean all = until(400, () -> clients.stream().allMatch(c -> c.welcome != null && !c.waiting));
		check.check("when the first player leaves the next one starts, and everyone goes down together", next && all && server.lobby().roomCount() == 1 && server.lobby().playerCount() == 3,
				next + ", " + all + ", " + hal.where);
		List<String> found = items(server.lobby().rooms().get(0));

		leave(ida);
		NetCheck.Client late = join("ida");
		boolean running = !late.waiting;
		late.enter();
		check.check("whoever joins a game that is on goes down when they like", running && until(200, () -> late.welcome != null), "" + late.members);

		int hero = hal.welcome.heroId();
		for (NetCheck.Client c : new ArrayList<>(clients)) leave(c);
		NetCheck.Client back = join("hal");
		boolean empty = back.waiting && !begins();
		back.enter();
		check.check("an empty server waits again, and the run goes on from there", empty && until(200, () -> back.welcome != null) && back.welcome.heroId() == hero, "" + back.members);
		return found;
	}
}
