package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.function.BooleanSupplier;
import spdcoop.net.Messages;
import spdcoop.net.Protocol;
import spdcoop.realtime.HeldWay;
import spdcoop.server.GameServer;
import spdcoop.server.Lobby;

/** The blacksmith's quest in a network game, from his first words to his reward. */
final class QuestCheck {
	private static final Path SAVE = Path.of("saves", "check", "quest.dat");
	/** The blacksmith is on this floor at the latest. */
	private static final int CAVES = 14;

	private final NetCheck.Check check;
	private final GameServer server;
	private final NetCheck.Client c;
	private long now = 1_000_000;

	private QuestCheck(NetCheck.Check check) throws IOException {
		this.check = check;
		Files.deleteIfExists(SAVE);
		server = new GameServer(0, InetAddress.getLoopbackAddress(), "", 4242, SAVE, false);
		c = new NetCheck.Client(server.port(), "ann", "", Protocol.VERSION, "WARRIOR");
		c.watchFloor = true;
	}

	static void run(NetCheck.Check check) {
		try {
			QuestCheck q = new QuestCheck(check);
			try {
				q.play();
			} finally {
				q.c.conn.close(1000, "");
				q.server.close();
				Files.deleteIfExists(SAVE);
			}
		} catch (Exception e) {
			e.printStackTrace();
			check.check("the blacksmith's quest can be finished", false, e.toString());
		}
	}

	private boolean until(int beats, BooleanSupplier done) throws IOException, InterruptedException {
		for (int i = 0; i < beats; i++) {
			if (i % 80 == 79) c.send(new Messages.Ping(now));
			server.beat(now += 25);
			c.read();
			if (done.getAsBoolean()) return true;
			Thread.sleep(1);
		}
		return false;
	}

	private void pause() throws IOException, InterruptedException { until(20, () -> false); }

	private Lobby.Slot slot() {
		for (Lobby.Slot s : server.lobby().slots()) for (Hero h : s.heroes()) if (h.id() == c.welcome.heroId()) return s;
		return null;
	}

	private Hero hero() { return slot().heroes().get(0); }
	private Level level() { return slot().room().level(); }

	private boolean on(int depth, int branch) {
		Lobby.Slot s = slot();
		return s != null && s.room().depth() == depth && s.room().branch() == branch;
	}

	private void act(int cell) throws IOException {
		int w = level().width();
		c.send(new Messages.Act(cell % w, cell / w));
	}

	/** Puts the hero beside this cell. */
	private void beside(int cell) throws IOException, InterruptedException {
		for (int d : PathFinder.NEIGHBOURS8) if (level().passable[cell + d] && Actor.findChar(cell + d) == null) hero().pos = cell + d;
		pause();
	}

	private void calm() throws IOException, InterruptedException {
		pause();
		slot().room().withGlobals(() -> {
			for (Mob m : new ArrayList<>(Dungeon.level.mobs)) {
				if (m instanceof Blacksmith) continue;
				Actor.remove(m);
				Dungeon.level.mobs.remove(m);
			}
		});
		hero().HP = hero().HT = 5000;
	}

	private int find(int terrain) {
		Level l = level();
		for (int cell = 0; cell < l.length(); cell++) {
			if (l.map[cell] != terrain || !l.insideMap(cell)) continue;
			for (int d : PathFinder.NEIGHBOURS8) if (l.passable[cell + d]) return cell;
		}
		return -1;
	}

	private static int count(Hero h, Class<? extends Item> what) {
		Item i = h.belongings.getItem(what);
		return i == null ? 0 : i.quantity();
	}

	private void play() throws Exception {
		until(2000, () -> c.party > 0 && c.bags > 0);
		pause();
		slot().room().withHero(hero(), () -> {
			InterlevelScene.mode = InterlevelScene.Mode.RETURN;
			InterlevelScene.returnDepth = CAVES;
			InterlevelScene.returnBranch = 0;
			InterlevelScene.returnPos = -1;
			Game.switchScene(InterlevelScene.class);
		});
		until(200, () -> on(CAVES, 0));
		calm();
		int kind = Blacksmith.Quest.Type();
		Mob smith = null;
		for (Mob m : level().mobs) if (m instanceof Blacksmith) smith = m;

		beside(smith.pos);
		act(smith.pos);
		boolean spoke = until(100, () -> c.question != null);
		c.answer(-1);
		boolean pick = until(100, () -> count(c.own, Pickaxe.class) == 1);
		until(100, () -> c.question != null);
		if (c.question != null) c.answer(-1);
		pause();
		c.question = null;

		c.lines.clear();
		int vein = find(Terrain.WALL_DECO);
		beside(vein);
		act(vein);
		boolean told = until(100, () -> c.lines.stream().anyMatch(s -> s.contains("can't be mined")));
		check.check("gold in the caves cannot be mined, and the hero is told where the mine is", told && level().map[vein] == Terrain.WALL_DECO, c.lines.toString());

		int ladder = level().getTransition(LevelTransition.Type.BRANCH_EXIT).cell();
		beside(ladder);
		act(ladder);
		boolean asked = until(400, () -> c.question != null);
		if (asked) c.answer(0);
		boolean down = until(400, () -> on(CAVES, 1));
		calm();
		Bundle seen = Bundle.read(new ByteArrayInputStream(c.snapshot.floor()));
		int shown = seen.getBundle("blacksmith").getInt("type");
		check.check("the mine is drawn for the right quest, so crystals and boulders can be seen", down && level() instanceof MiningLevel && kind > 0 && shown == kind, "is " + kind + ", shown " + shown);

		int mined = 0, same = 0;
		for (int terrain : new int[] {Terrain.WALL_DECO, Terrain.WALL_DECO, Terrain.WALL_DECO, Terrain.WALL, Terrain.MINE_CRYSTAL, Terrain.MINE_BOULDER}) {
			int cell = find(terrain);
			if (cell < 0) { // no crystals among the gnolls, and no boulders among the crystals
				mined++;
				same++;
				continue;
			}
			beside(cell);
			HeldWay way = new HeldWay();
			slot().room().withHero(hero(), () -> way.ordered(cell));
			boolean[] goesOn = {true, false};
			slot().room().withHero(hero(), () -> goesOn[0] = way.changed(cell));
			act(cell);
			if (until(100, () -> level().passable[cell])) mined++;
			pause();
			slot().room().withHero(hero(), () -> goesOn[1] = way.changed(cell));
			if (c.level.map[cell] == level().map[cell] && !goesOn[0] && goesOn[1]) same++;
		}
		int gold = count(hero(), DarkGold.class);
		check.check("the pickaxe mines gold, walls, crystals and boulders, and a held key then goes on", mined == 6 && same == 6 && gold == 3 && count(c.own, DarkGold.class) == 3,
				mined + " mined, " + same + " shown, " + gold + " gold");

		slot().room().withHero(hero(), () -> {
			DarkGold more = new DarkGold();
			more.quantity(37);
			more.collect();
		});
		int out = level().getTransition(LevelTransition.Type.BRANCH_ENTRANCE).cell();
		beside(out);
		act(out);
		asked &= until(400, () -> c.question != null);
		if (c.question != null) c.answer(0);
		boolean up = until(400, () -> on(CAVES, 0));
		calm();
		int favor = Blacksmith.Quest.favor;
		beside(smith.pos);
		c.question = null;
		act(smith.pos);
		boolean reward = until(100, () -> c.question != null) && c.question.choices().size() > 2;
		check.check("the blacksmith's quest can be finished", spoke && pick && asked && up && favor == 2000 && reward && count(hero(), DarkGold.class) == 0,
				"spoke " + spoke + ", pickaxe " + pick + ", asked " + asked + ", back " + up + ", favor " + favor + ", offers " + (c.question == null ? null : c.question.choices()));
	}
}
