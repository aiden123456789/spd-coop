package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.journal.Journal;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.AttackIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import spdcoop.api.AttackMode;
import spdcoop.api.Balance;
import spdcoop.api.HeroControl;
import spdcoop.api.HeroControls;
import spdcoop.net.Codec;
import spdcoop.net.Deltas;
import spdcoop.net.Message;
import spdcoop.net.Messages;
import spdcoop.net.Messages.Delta;
import spdcoop.net.ProtocolException;
import spdcoop.realtime.Combat;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.RtHero;
import spdcoop.realtime.Settings;
import spdcoop.server.Saves;
import spdcoop.server.ws.WsConnection;

/**
 * A game someone else's computer runs. The floor shown here is a picture of the host's: creatures
 * move, are hurt and vanish because a message said so, and no rule runs in this window. Everything
 * except the pings happens on the game's own drawing thread.
 */
public final class NetGame {
	private static final long PING_MS = 2000;
	private static NetGame current;
	/** Why the last game ended, for the title screen to show once. */
	private static String notice;

	private final WsConnection conn;
	private final Map<Integer, Char> creatures = new HashMap<>();
	private final HeroControl solo = HeroControls.get();
	private final int slot;
	/** Lines to print once the dungeon screen, and with it the log, exists. */
	private final List<String> greetings;
	private AttackMode sentMode;
	private boolean sentHeld;
	private boolean ended;

	/** Whether this window is showing a network game. */
	public static boolean active() { return current != null; }

	static String takeNotice() {
		String n = notice;
		notice = null;
		return n;
	}

	/** Shows the floor in {@code s} and starts playing on it. */
	static void start(WsConnection conn, int heroId, Messages.Snapshot s, HeroClass cls, List<String> greetings) throws IOException {
		leave();
		// Anything solo play still had to write goes out now; nothing is written until this game ends.
		Badges.saveGlobal();
		Journal.saveGlobal();
		GamesInProgress.selectedClass = cls;
		Dungeon.daily = Dungeon.dailyReplay = false;
		Dungeon.customSeedText = "";
		// Not one of the player's own slots: starting a game writes its difficulty to the current slot.
		int slot = GamesInProgress.curSlot;
		GamesInProgress.curSlot = 0;
		try {
			Saves.load(s.depth(), s.floor(), s.hero());
			Dungeon.challenges = 0;
			if (Dungeon.hero.id() != heroId) throw new IOException("the host sent someone else's hero");
			current = new NetGame(conn, heroId, slot, greetings);
		} finally {
			if (current == null) GamesInProgress.curSlot = slot;
		}
	}

	private NetGame(WsConnection conn, int heroId, int slot, List<String> greetings) {
		this.conn = conn;
		this.slot = slot;
		this.greetings = new ArrayList<>(greetings);
		creatures.put(heroId, Dungeon.hero);
		for (Mob m : Dungeon.level.mobs) creatures.put(m.id(), m);
		Hero h = Dungeon.hero;
		h.fieldOfView = Dungeon.level.heroFOV;
		h.viewDistance = Dungeon.level.viewDistance;
		InterlevelScene.mode = InterlevelScene.Mode.NONE;
		RealTime.replica = this::frame;
		RealTime.replicaFighting = false;
		RealTime.replicaFoe.clear();
		HeroControls.set(new NetControl());
		Thread t = new Thread(this::ping, "net-ping");
		t.setDaemon(true);
		t.start();
		Dungeon.observe();
		ShatteredPixelDungeon.switchScene(GameScene.class);
	}

	/** Ends the network game, if there is one, and hands the window back to solo play. */
	public static void leave() {
		NetGame g = current;
		if (g == null) return;
		current = null;
		RealTime.replica = null;
		HeroControls.set(g.solo);
		GamesInProgress.curSlot = g.slot;
		Combat.held = false;
		Dungeon.hero = null;
		Dungeon.level = null;
		Actor.clear();
		// Forget what this game added to the journal and badges, and take the player's own back.
		Badges.unload();
		Badges.loadGlobal();
		Journal.unload();
		Journal.loadGlobal();
		g.conn.close(1000, "left");
		HostProcess.stop();
	}

	/** Keeps the connection alive even while the window is minimised and draws nothing. */
	private void ping() {
		while (!conn.closed()) {
			send(new Messages.Ping(System.currentTimeMillis()));
			try {
				Thread.sleep(PING_MS);
			} catch (InterruptedException e) {
				return;
			}
		}
	}

	private void send(Message m) {
		try {
			conn.send(Codec.encode(m));
		} catch (IOException e) {
			// the next frame sees the closed connection
		}
	}

	/** Asks the host to act on a cell, as a click there would. */
	public static void act(int cell) {
		if (current == null || Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return;
		int w = Dungeon.level.width();
		current.send(new Messages.Act(cell % w, cell / w));
	}

	/** Says that something is not possible yet, for the controls that would need the rules here. */
	public static void notYet() { GLog.w("That does not work in multiplayer yet."); }

	// ---- every frame ----

	private void frame() {
		boolean closed = conn.closed(); // looked at first, so that the last messages still count
		List<byte[]> in = new ArrayList<>();
		conn.drain(in);
		boolean changed = false;
		try {
			for (byte[] b : in) changed |= apply(Codec.decode(b));
		} catch (ProtocolException | IOException e) {
			end("The host sent something this version does not understand");
			return;
		}
		if (closed) {
			end(conn.closeReason().isEmpty() ? "The connection to the host was lost" : conn.closeReason());
			return;
		}
		while (!greetings.isEmpty()) GLog.p(greetings.remove(0));
		Hero h = Dungeon.hero;
		// The host decides when the hero may act, so the controls here are never held back.
		h.ready = h.isAlive();
		if (changed && h.isAlive()) {
			Dungeon.observe();
			h.checkVisibleMobs();
			AttackIndicator.updateState();
		}
		if (changed) for (Char c : creatures.values()) if (c != h && c.sprite != null) c.sprite.visible = Dungeon.level.heroFOV[c.pos];
		AttackMode mode = Settings.attackMode();
		if (mode != sentMode) send(new Messages.Mode(sentMode = mode));
		if (Combat.held != sentHeld) send(new Messages.Attack(sentHeld = Combat.held));
	}

	/** The title screen does the leaving: this screen still needs its hero until it is gone. */
	private void end(String why) {
		if (ended) return;
		ended = true;
		notice = why;
		ShatteredPixelDungeon.switchNoFade(TitleScene.class);
	}

	/** Returns whether the floor looks different now. */
	private boolean apply(Message m) throws IOException {
		if (m instanceof Delta d) {
			for (Delta.Change c : d.changes()) change(c);
			return true;
		}
		if (m instanceof Messages.Event e) event(e.event());
		else if (m instanceof Messages.ChatMessage c) GLog.i("%s: %s", c.name(), c.text());
		else if (m instanceof Messages.Party p)
			GLog.i("Playing: %s", p.members().stream().map(Messages.Party.Member::name).collect(Collectors.joining(", ")));
		return false;
	}

	private void event(Messages.GameEvent e) {
		if (e instanceof Messages.Text t) GLog.w("%s", t.text());
		if (!(e instanceof Messages.Swing s)) return;
		Char c = creatures.get(s.actorId());
		if (c != null && c.sprite != null && c.isAlive()) {
			CharSprite sprite = c.sprite;
			// With a callback the sprite only animates; without one it would run the attack itself.
			sprite.attack(s.x() + s.y() * Dungeon.level.width(), sprite::idle);
			if (c == Dungeon.hero) turn(Dungeon.hero.attackDelay());
		}
	}

	private void change(Delta.Change d) throws IOException {
		Char c = creatures.get(d.entityId());
		if (d.kind() == Delta.KIND_ADD) {
			if (c != null) remove(c);
			c = Saves.readActor(d.payload());
			if (c == null || !inside(c.pos)) throw new IOException("bad arrival");
			creatures.put(d.entityId(), c);
			if (c instanceof Mob m) {
				GameScene.add(m);
			} else if (c instanceof Hero h) {
				Actor.add(h);
				show(h);
			}
			return;
		}
		if (c == null) return;
		switch (d.kind()) {
			case Delta.KIND_MOVE -> {
				int[] xy = Deltas.readMove(d.payload());
				int to = xy[0] + xy[1] * Dungeon.level.width();
				if (xy[0] < 0 || xy[0] >= Dungeon.level.width() || !inside(to)) throw new IOException("bad move");
				move(c, to);
			}
			case Delta.KIND_STATE -> {
				if (c == Dungeon.hero) RealTime.replicaFighting = (d.payload()[0] & Delta.STATE_FIGHTING) != 0;
			}
			case Delta.KIND_FOE_TURN -> {
				if (c != Dungeon.hero) return;
				float[] t = Deltas.readFoeTurn(d.payload());
				float until = RealTime.replicaTime + t[1];
				if (t[0] > 0) RealTime.replicaFoe.set(until - t[0], until);
				else RealTime.replicaFoe.clear();
			}
			case Delta.KIND_HP -> health(c, Deltas.readHp(d.payload()));
			case Delta.KIND_REMOVE -> {
				creatures.remove(d.entityId());
				remove(c);
			}
			default -> { }
		}
	}

	/** Shows our hero as busy for this many turns. The host does not say; it knows better, but not by much. */
	private static void turn(float turns) {
		((RtHero) Dungeon.hero).spdcoop$turn().begin(RealTime.shownTime(), turns * Balance.get().combatTurn());
	}

	private static boolean inside(int cell) { return cell >= 0 && cell < Dungeon.level.length(); }

	private static void move(Char c, int to) {
		int from = c.pos;
		boolean step = Dungeon.level.adjacent(from, to);
		// The host's doors and tall grass change under whoever walks; do the same to this copy.
		if (Dungeon.level.map[from] == Terrain.OPEN_DOOR) Door.leave(from);
		c.pos = to;
		if (c == Dungeon.hero && step) turn(1 / c.speed());
		if (!c.flying) {
			int t = Dungeon.level.map[to];
			if (t == Terrain.DOOR) Door.enter(to);
			else if (t == Terrain.HIGH_GRASS || t == Terrain.FURROWED_GRASS) {
				Level.set(to, Terrain.GRASS);
				GameScene.updateMap(to);
			}
		}
		if (c.sprite == null) return;
		c.sprite.interruptMotion();
		if (step) c.sprite.move(from, to);
		else c.sprite.place(to);
	}

	private void health(Char c, int hp) {
		int lost = c.HP - hp;
		boolean lived = c.HP > 0;
		c.HP = hp;
		if (hp > c.HT) c.HT = hp;
		CharSprite s = c.sprite;
		if (s == null) return;
		if (lost > 0) {
			s.showStatusWithIcon(CharSprite.NEGATIVE, Integer.toString(lost), FloatingText.PHYS_DMG);
			s.flash();
			if (s.visible) Sample.INSTANCE.play(Assets.Sounds.HIT);
		} else if (lost < 0) {
			s.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(-lost), FloatingText.HEALING);
		}
		if (lived && hp <= 0 && c instanceof Hero) {
			s.die();
			if (c == Dungeon.hero) GLog.n("You died. Open the menu to leave the game.");
		}
	}

	private static void remove(Char c) {
		CharSprite s = c.sprite;
		if (c instanceof Mob m) Dungeon.level.mobs.remove(m);
		Actor.remove(c);
		if (s == null) return;
		if (c instanceof Mob) s.die();
		else {
			s.visible = false; // its health bar goes by this
			s.killAndErase();
		}
	}

	// ---- the dungeon screen ----

	/** The dungeon screen was built, or rebuilt after a resize: put the other players back on it. */
	public static void sceneReady() {
		if (current == null) return;
		for (Char c : current.creatures.values()) if (c instanceof Hero h && h != Dungeon.hero) show(h);
	}

	private static void show(Hero h) {
		if (!GameSceneParts.showing()) return;
		GuestSprite s = GuestSprite.of(h);
		GameSceneParts.addMobSprite(s);
		s.place(h.pos);
		s.visible = Dungeon.level.heroFOV[h.pos];
	}

	/** The pad and any other input mod end up here instead of at the local rules. */
	private final class NetControl implements HeroControl {
		@Override public void move(int dx, int dy) { send(new Messages.Move(Integer.signum(dx), Integer.signum(dy))); }
		@Override public void attack(boolean pressed) { Combat.held = pressed; }
		@Override public void target(int actorId) {
			if (creatures.get(actorId) instanceof Mob m) AttackIndicator.target(m);
			send(new Messages.Target(actorId));
		}
		@Override public void attackMode(AttackMode mode) { Settings.attackMode(mode); }
		@Override public AttackMode attackMode() { return Settings.attackMode(); }
		@Override public boolean realTime() { return true; }
	}
}
