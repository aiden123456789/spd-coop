package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Signal;
import java.io.IOException;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import spdcoop.net.Codec;
import spdcoop.net.Message;
import spdcoop.net.Messages;
import spdcoop.net.Protocol;
import spdcoop.net.ProtocolException;
import spdcoop.net.WsFrame;
import spdcoop.realtime.HeroInput;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.RtHero;
import spdcoop.server.headless.Stage;
import spdcoop.server.ws.WsConnection;
import spdcoop.server.ws.WsServer;

/**
 * The host: takes connections, turns what players send into play, and tells everyone what
 * happened. All of it runs on the one thread that calls {@link #beat}; the socket threads only
 * fill queues. See {@code docs/06-multiplayer.md}.
 *
 * <p>Nothing a client sends is trusted. A message that makes no sense is ignored, one that cannot
 * be read ends the connection, and rules only ever run on the player's own hero.
 */
public final class GameServer implements AutoCloseable {
	/** How long a new connection may stay silent before it is dropped. */
	static final long HELLO_MS = 10_000;
	/** How long a player may stay silent; clients ping every couple of seconds. */
	static final long SILENT_MS = 15_000;
	/** Connections that may wait to say hello at one time. */
	static final int MAX_WAITING = 16;
	/** Messages one player may send in one beat. */
	static final int MAX_PER_BEAT = 64;
	/** Beats between looks at what each player carries: about seven looks a second. */
	static final int NEWS_BEATS = 6;

	private static final String NOT_YET = "That does not work in multiplayer yet.";

	private record Waiting(WsConnection conn, long since) {}

	private static final class Player {
		final Session session;
		final Hero hero;
		/** What the player last asked for, or null. Carried out once the hero is free. */
		Message wish;
		long heard;
		/** What the player was last told they carry and are. */
		String bag = "", self = "";
		/** Whether the last news could not be made. Said once, not on every beat. */
		boolean stale;
		/** Whether the window may still show the floor the hero just left, so that a click in it means nothing. */
		boolean away;

		Player(Session session, Hero hero, long now) {
			this.session = session;
			this.hero = hero;
			heard = now;
		}
	}

	private final String password;
	private final WsServer socket;
	private final Server server = new Server();
	/** Something to show or play, the floor it happened on and the hero whose turn it was about. */
	private record Shown(Messages.GameEvent event, Level floor, Hero about) {}
	/** What happened since the last report. Orders and answers cause some of it before a floor's own step. */
	private final List<Shown> events = new ArrayList<>();
	private final Lobby lobby;
	private final ConcurrentLinkedQueue<WsConnection> arrivals = new ConcurrentLinkedQueue<>();
	private final List<Waiting> waiting = new ArrayList<>();
	private final Map<Session, Player> players = new HashMap<>();
	private final Map<Room, Broadcaster> broadcasters = new HashMap<>();
	private final Questions questions = new Questions(this::tell);
	/** The rules' own lines go to the player whose hero they are about. */
	private final Signal.Listener<String> log = line -> {
		if (Dungeon.hero != null && !line.equals(GLog.NEW_LINE)) tell(Dungeon.hero, new Messages.Event(new Messages.Text(line)));
		return false;
	};
	/** Heroes the rules sent to another floor since the last look. */
	private final Map<Hero, Trip> trips = new LinkedHashMap<>();
	private int beats, failures;
	private volatile boolean stopped;

	/** Listens on {@code address}, or on every network interface when it is null. */
	public GameServer(int port, InetAddress address, String password, long seed) throws IOException {
		this.password = password == null ? "" : password;
		if (GamesInProgress.selectedClass == null) GamesInProgress.selectedClass = HeroClass.WARRIOR;
		server.start(seed);
		lobby = new Lobby(server, new Stands.Sink() {
			@Override public void record(String what) {}
			@Override public void swing(Char who, int cell) {
				int w = Dungeon.level.width();
				show(new Messages.Swing(who.id(), cell % w, cell / w));
			}
			@Override public void bolt(int type, Char who, int cell) {
				int w = Dungeon.level.width();
				show(new Messages.Bolt(type, who.pos % w, who.pos / w, cell % w, cell / w));
			}
			@Override public void thrown(int image, int from, int to) {
				int w = Dungeon.level.width();
				show(new Messages.Bolt(-1 - image, from % w, from / w, to % w, to / w));
			}
			@Override public void status(Char who, int color, String text, int icon) {
				show(new Messages.Status(who.id(), color, text, icon));
			}
			@Override public void pose(Char who, String name, int[] args) {
				List<Integer> boxed = new ArrayList<>();
				for (int a : args) boxed.add(a);
				show(new Messages.Pose(who.id(), name, boxed));
			}
			@Override public void sound(String name, float volume, float pitch) {
				show(new Messages.Sound(name, (int) (volume * 100), (int) (pitch * 100)));
			}
			@Override public void warning(int cell, float delay) {
				int w = Dungeon.level.width();
				show(new Messages.Warning(cell % w, cell / w, (int) (delay * RealTime.turnSeconds() * 1000)));
			}
		});
		socket = new WsServer(port, address);
		socket.start(arrivals::add);
		GLog.update.add(log);
		Stage.asker = questions;
		Stage.door = this::leaving;
	}

	public int port() { return socket.port(); }
	public Lobby lobby() { return lobby; }

	/** Runs until {@link #stop}, 40 beats a second. Falls behind rather than racing to catch up. */
	public void run() {
		long step = (long) (RealTime.DT * 1e9);
		long next = System.nanoTime();
		while (!stopped) {
			beat(System.currentTimeMillis());
			next += step;
			long wait = next - System.nanoTime();
			if (wait < -5 * step) next = System.nanoTime();
			if (wait > 0) {
				try {
					Thread.sleep(wait / 1_000_000, (int) (wait % 1_000_000));
				} catch (InterruptedException e) {
					stopped = true;
				}
			}
		}
		close();
	}

	/** Asks {@link #run} to end. Safe from any thread. */
	public void stop() { stopped = true; }

	@Override public void close() {
		socket.close();
		GLog.update.remove(log);
		if (Stage.asker == questions) {
			Stage.asker = null;
			Stage.door = null;
		}
	}

	/** One step of everything: listen, act, advance, report, then let newcomers in. */
	public void beat(long now) {
		beats++;
		questions.time(now);
		dropLost(now);
		for (Player p : new ArrayList<>(players.values())) listen(p, now);
		for (Lobby.Slot slot : lobby.slots()) {
			if (slot.size() == 0) continue; // a floor without players waits for the next one
			Room room = slot.room();
			try {
				for (Session s : slot.players()) {
					Player p = players.get(s);
					room.withHero(p.hero, () -> attempt(p, () -> {
						if (questions.late(p.hero)) questions.cancel(p.hero);
						act(p);
					}));
				}
				room.step();
				report(slot);
			} catch (RuntimeException e) {
				// A rule broke on this floor. Its players hear about it; other floors play on.
				Game.reportException(e);
				e.printStackTrace();
				for (Session s : slot.players()) leave(s, WsFrame.CLOSE_GOING_AWAY, "The game on this floor broke");
				lobby.close(slot);
			}
		}
		events.clear();
		travel(now);
		broadcasters.keySet().retainAll(lobby.rooms());
		greet(now);
	}

	// ---- joining and leaving ----

	private void greet(long now) {
		for (WsConnection c; (c = arrivals.poll()) != null; ) {
			if (waiting.size() >= MAX_WAITING) c.close(WsFrame.CLOSE_POLICY, "busy");
			else waiting.add(new Waiting(c, now));
		}
		for (Waiting w : new ArrayList<>(waiting)) {
			List<byte[]> frames = new ArrayList<>();
			w.conn.drain(frames);
			if (frames.isEmpty()) {
				if (!w.conn.closed() && now - w.since < HELLO_MS) continue;
				w.conn.close(WsFrame.CLOSE_POLICY, "no hello");
			} else {
				hello(w.conn, frames.get(0), now);
			}
			waiting.remove(w);
		}
	}

	private void hello(WsConnection conn, byte[] frame, long now) {
		Messages.Hello hello;
		try {
			if (!(Codec.decode(frame) instanceof Messages.Hello h)) throw new ProtocolException("expected hello");
			hello = h;
		} catch (ProtocolException e) {
			conn.close(WsFrame.CLOSE_PROTOCOL, "expected hello");
			return;
		}
		String name = hello.name().strip();
		HeroClass cls = heroClass(hello.heroClass());
		String no = null;
		if (hello.proto() != Protocol.VERSION) no = "This server uses a different version of the mod";
		else if (!hello.gameVer().equals(Game.version)) no = "This server runs game version " + Game.version;
		else if (!same(hello.password(), password)) no = "Wrong password";
		else if (name.isEmpty() || name.length() > Protocol.NAME_MAX || name.chars().anyMatch(Character::isISOControl))
			no = "Choose a name of 1 to " + Protocol.NAME_MAX + " characters";
		else if (cls == null) no = "Unknown hero class";
		else if (lobby.playerCount() >= Lobby.MAX_PLAYERS) no = "This game is full";
		if (no != null) {
			try {
				conn.send(Codec.encode(new Messages.Refuse(no)));
			} catch (IOException e) {
				// already gone
			}
			conn.close(WsFrame.CLOSE_NORMAL, "refused");
			return;
		}
		Session s = new Session(lobby.nextId(), name, conn);
		Lobby.Slot slot = lobby.join(s, cls);
		Hero hero = slot.heroOf(s);
		send(s, new Messages.Welcome(s.id(), Protocol.VERSION, hero.id()));
		show(s, slot, now);
		players.put(s, new Player(s, hero, now));
		party();
	}

	/** Shows a player the floor they have just come to, and shows them to the others on it. */
	private void show(Session s, Lobby.Slot slot, long now) {
		Hero hero = slot.heroOf(s);
		Room room = slot.room();
		Broadcaster b = broadcasters.computeIfAbsent(room, r -> new Broadcaster());
		room.withHero(hero, () -> {
			// Bring the others up to date first, so that this player starts level with them.
			List<Messages.Delta.Change> news = b.changes(room);
			for (Session other : slot.players()) if (other != s && !news.isEmpty()) send(other, new Messages.Delta(news));
			send(s, new Messages.Snapshot(room.depth(), now, Saves.floor(room.level()), Saves.actor(hero)));
			// The floor as it is now, over and above whatever the snapshot's save carried.
			send(s, new Messages.Floor(room.news().full(room.level())));
			List<Messages.Delta.Change> others = Broadcaster.others(room, hero);
			if (!others.isEmpty()) send(s, new Messages.Delta(others));
		});
	}

	// ---- from floor to floor ----

	/** The rules want to show the current hero another screen. The one between two floors is a trip. */
	private void leaving(Class<?> scene) {
		Hero h = Dungeon.hero;
		Trip t = scene == InterlevelScene.class ? Trip.asked() : null;
		if (t != null) {
			trips.put(h, t);
			return;
		}
		tell(h, new Messages.Event(new Messages.Text(GLog.WARNING + NOT_YET)));
		// The rules think the hero is on that screen by now. They are not, and can do something else.
		h.curAction = null;
		if (!h.ready) h.next();
	}

	/** Moves everyone who took a way off their floor. Floors are between steps now, so they can be swapped. */
	private void travel(long now) {
		if (trips.isEmpty()) return;
		Map<Hero, Trip> all = new LinkedHashMap<>(trips);
		trips.clear();
		boolean moved = false;
		for (Player p : new ArrayList<>(players.values())) {
			Trip t = all.get(p.hero);
			if (t == null || !p.hero.isAlive()) continue;
			moved = true;
			questions.forget(p.hero);
			p.wish = null;
			p.away = true;
			// The window starts over with the new floor, and has to be told everything again.
			p.bag = p.self = "";
			try {
				show(p.session, lobby.travel(p.session, t), now);
			} catch (RuntimeException e) {
				failures++;
				Game.reportException(e);
				e.printStackTrace();
				leave(p.session, WsFrame.CLOSE_GOING_AWAY, "The way to the next floor broke");
			}
		}
		if (moved) party();
	}

	private void dropLost(long now) {
		for (Player p : new ArrayList<>(players.values())) {
			if (p.session.lost()) leave(p.session, WsFrame.CLOSE_NORMAL, "gone");
			else if (now - p.heard > SILENT_MS) leave(p.session, WsFrame.CLOSE_POLICY, "Timed out");
		}
	}

	private void leave(Session s, int code, String reason) {
		Player gone = players.remove(s);
		if (gone == null) return;
		s.close(code, reason);
		questions.forget(gone.hero);
		trips.remove(gone.hero);
		lobby.drop(s);
		party();
	}

	/** Tells everyone who is playing, and on which floor. */
	private void party() {
		List<Messages.Party.Member> all = new ArrayList<>();
		for (Lobby.Slot slot : lobby.slots()) {
			for (Session s : slot.players()) {
				Hero h = slot.heroOf(s);
				all.add(new Messages.Party.Member(s.id(), s.name(), h.HP, h.HT, slot.room().depth(), h.isAlive()));
			}
		}
		all.sort(Comparator.comparingInt(Messages.Party.Member::playerId));
		for (Session s : lobby.players()) send(s, new Messages.Party(all));
	}

	// ---- playing ----

	private void listen(Player p, long now) {
		List<Message> in = p.session.take();
		if (in.isEmpty()) return;
		p.heard = now;
		if (in.size() > MAX_PER_BEAT) {
			leave(p.session, WsFrame.CLOSE_POLICY, "Too many messages");
			return;
		}
		Lobby.Slot slot = lobby.slotOf(p.session);
		Room room = slot.room();
		for (Message m : in) {
			if (m instanceof Messages.Ping x) send(p.session, new Messages.Pong(now, x.clientTime()));
			else if (m instanceof Messages.Chat x) chat(p.session, x.text());
			else room.withHero(p.hero, () -> attempt(p, () -> input(p, room.level(), m)));
		}
	}

	/** Carries out what one player asked for. If a rule breaks over it, only that order is lost. */
	private void attempt(Player p, Runnable what) {
		try {
			what.run();
		} catch (RuntimeException e) {
			failures++;
			Game.reportException(e);
			e.printStackTrace();
			questions.forget(p.hero);
			send(p.session, new Messages.Event(new Messages.Text(GLog.WARNING + "That went wrong on the host's side.")));
		}
	}

	/** Orders lost to a broken rule so far. */
	public int failures() { return failures; }

	private void input(Player p, Level level, Message m) {
		Hero h = p.hero;
		RtHero r = (RtHero) h;
		HeroInput in = r.spdcoop$input();
		int w = level.width();
		if (p.away && (m instanceof Messages.Move || m instanceof Messages.Act)) return;
		if (m instanceof Messages.Move x) {
			p.wish = new Messages.Act(h.pos % w + Integer.signum(x.dx()), h.pos / w + Integer.signum(x.dy()));
		} else if (m instanceof Messages.Act x) {
			p.wish = x;
		} else if (m instanceof Messages.Order x && x.what() == Messages.Order.ARRIVED) {
			p.away = false;
		} else if (m instanceof Messages.UseItem || m instanceof Messages.Order o && o.what() != Messages.Order.TALENT) {
			p.wish = m;
		} else if (m instanceof Messages.Order x) {
			Orders.talent(h, x.name());
		} else if (m instanceof Messages.Slot x) {
			Orders.slot(h, x.slot(), x.itemId());
		} else if (m instanceof Messages.Choose x) {
			questions.answer(h, x.questionId(), x.choice());
		} else if (m instanceof Messages.Attack x) {
			in.held = x.pressed();
			if (x.pressed()) r.spdcoop$presses().press(RealTime.world(), r.spdcoop$tapped());
		} else if (m instanceof Messages.Target x) {
			r.spdcoop$tapped(Actor.findById(x.actorId()) instanceof Mob ? x.actorId() : -1);
		} else if (m instanceof Messages.Mode x) {
			in.mode = x.mode();
		}
		// Anything else is a message only a server sends, and is ignored.
	}

	private static int cell(Level level, int x, int y) {
		return x < 0 || y < 0 || x >= level.width() || y >= level.height() ? -1 : x + y * level.width();
	}

	/** Starts what the player asked for, as soon as the hero can do something new. */
	private void act(Player p) {
		Hero h = p.hero;
		if (p.wish == null) return;
		if (!h.isAlive()) {
			p.wish = null;
			return;
		}
		if (!h.ready) {
			// Busy with an earlier order: finish the current step of it, then take this one.
			if (h.curAction != null) h.interrupt();
			return;
		}
		Message wish = p.wish;
		p.wish = null;
		if (wish instanceof Messages.UseItem x) {
			questions.cancel(h);
			Orders.use(h, x);
			return;
		}
		if (wish instanceof Messages.Order x) {
			questions.cancel(h);
			Orders.order(h, x);
			return;
		}
		Messages.Act at = (Messages.Act) wish;
		int cell = cell(Dungeon.level, at.x(), at.y());
		if (cell < 0 || !h.handle(cell)) return;
		if (h.curAction instanceof HeroAction.Alchemy) {
			// This opens another scene, which a server has none of.
			h.curAction = null;
			send(p.session, new Messages.Event(new Messages.Text(GLog.WARNING + NOT_YET)));
			return;
		}
		h.next();
	}

	private void report(Lobby.Slot slot) {
		Room room = slot.room();
		List<Messages.Delta.Change> news = new ArrayList<>();
		byte[][] floor = new byte[1][];
		room.withGlobals(() -> {
			news.addAll(broadcasters.get(room).changes(room));
			floor[0] = room.news().changes(room.level());
		});
		for (Session s : slot.players()) {
			for (Shown e : events) {
				if (e.floor() != room.level() || e.event() instanceof Messages.Sound && !sees(slot.heroOf(s), e.about())) continue;
				send(s, new Messages.Event(e.event()));
			}
			if (floor[0] != null) send(s, new Messages.Floor(floor[0]));
			if (!news.isEmpty()) send(s, new Messages.Delta(news));
			if (beats % NEWS_BEATS == 0) room.withHero(slot.heroOf(s), () -> news(players.get(s)));
		}
	}

	private void show(Messages.GameEvent e) { events.add(new Shown(e, Dungeon.level, Dungeon.hero)); }

	private static boolean sees(Hero h, Hero about) {
		return h == about || about == null || h.fieldOfView != null && about.pos < h.fieldOfView.length && h.fieldOfView[about.pos];
	}

	/** Something that cannot be saved spoils one player's news, not the game of everyone on the floor. */
	private void news(Player p) {
		try {
			own(p);
			p.stale = false;
		} catch (RuntimeException e) {
			if (p.stale) return;
			p.stale = true;
			attempt(p, () -> { throw e; });
		}
	}

	/** Tells a player what changed about their own hero. Call it with that hero current. */
	private void own(Player p) {
		Bundle bag = Carried.bag(p.hero);
		String is = bag.toString();
		if (!is.equals(p.bag)) {
			p.bag = is;
			send(p.session, new Messages.Bag(Saves.bytes(bag)));
		}
		Bundle self = Carried.self(p.hero);
		is = self.toString();
		if (!is.equals(p.self)) {
			p.self = is;
			send(p.session, new Messages.Self(Carried.stamped(self)));
		}
	}

	/** To the player of this hero, if it has one. */
	private void tell(Hero h, Message m) {
		for (Player p : players.values()) if (p.hero == h) send(p.session, m);
	}

	private void chat(Session from, String text) {
		String line = text.strip();
		if (line.isEmpty() || line.length() > Protocol.CHAT_MAX) return;
		for (Session s : lobby.players()) send(s, new Messages.ChatMessage(from.id(), from.name(), line));
	}

	/** A failed send marks the session lost; {@link #dropLost} cleans up on the next beat. */
	private static void send(Session s, Message m) {
		if (s.lost()) return;
		try {
			s.send(m);
		} catch (IOException e) {
			// marked lost by the session
		}
	}

	private static HeroClass heroClass(String name) {
		for (HeroClass c : HeroClass.values()) if (c.name().equals(name)) return c;
		return null;
	}

	private static boolean same(String a, String b) {
		return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
	}
}
