package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ShopRoom;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import java.util.ArrayList;
import java.util.List;
import spdcoop.realtime.Settings;
import spdcoop.server.Fx;
import spdcoop.server.Room;
import spdcoop.shopkeeper.AngryShopkeeper;
import spdcoop.shopkeeper.GuardOwner;
import spdcoop.shopkeeper.Provoke;

/** How a fight with a shopkeeper begins when several play: chains for all he can hit, no door, and help for him. */
final class ShopFightCheck {
	private final FallCheck f;
	private final List<NetCheck.Client> clients = new ArrayList<>();
	private final List<Hero> heroes = new ArrayList<>();
	private Room room;
	private Level level;
	private Shopkeeper keeper;
	private int door, corner, inside, beyond;

	private ShopFightCheck(FallCheck f) { this.f = f; }

	static void play(FallCheck f) throws Exception {
		ShopFightCheck c = new ShopFightCheck(f);
		Settings.extraLives(false);
		String[] classes = {"WARRIOR", "MAGE", "ROGUE", "HUNTRESS", "DUELIST"};
		for (int i = 0; i < 5; i++) c.clients.add(f.join("p" + i, classes[i]));
		for (NetCheck.Client x : c.clients) {
			Hero h = f.hero(x);
			c.heroes.add(h);
			FallCheck.send(f.room(h.id()), h, 6);
			f.until(200, () -> x.snapshot.depth() == 6);
		}
		c.shop();
		c.withoutDoor();
		c.busy();
		c.begins();
		c.ends();
	}

	/** Only the keeper is left on the floor. */
	private void shop() {
		room = f.room(heroes.get(0).id());
		level = room.level();
		room.withGlobals(() -> {
			for (Mob m : new ArrayList<>(level.mobs)) {
				if (m instanceof Shopkeeper s) keeper = s;
				else {
					Actor.remove(m);
					level.mobs.remove(m);
				}
			}
			ShopRoom shop = (ShopRoom) ((RegularLevel) level).room(keeper.pos);
			for (int cell = 0; cell < level.length(); cell++) {
				com.watabou.utils.Point p = level.cellToPoint(cell);
				boolean edge = p.x >= shop.left && p.x <= shop.right && p.y >= shop.top && p.y <= shop.bottom && !shop.inside(p);
				if (edge && level.map[cell] == Terrain.DOOR) door = cell;
			}
			for (int o : new int[] {1, -1, level.width(), -level.width()}) if (shop.inside(level.cellToPoint(door + o))) {
				inside = door + o;
			}
			corner = inside;
			for (int cell = 0; cell < level.length(); cell++) if (shop.inside(level.cellToPoint(cell)) && level.passable[cell] && level.distance(cell, door) > level.distance(corner, door)) corner = cell;
			// Somebody in the next room whom he cannot see.
			for (int cell = 0; cell < level.length(); cell++) if (level.passable[cell] && !shop.inside(level.cellToPoint(cell)) && level.distance(cell, door) > 5 && level.getTransition(cell) == null) beyond = cell;
		});
	}

	private void put(Hero h, int cell) {
		room.withHero(h, () -> {
			h.HP = h.HT = 5000;
			h.pos = cell;
			level.occupyCell(h);
			Dungeon.observe();
		});
	}

	/** Where there is no door, he goes by the heroes he has fought: the others on the floor do not matter. */
	private void withoutDoor() throws Exception {
		for (int i = 0; i < 4; i++) put(heroes.get(i), i == 0 ? inside : corner);
		Hero h = heroes.remove(4);
		clients.remove(4);
		put(h, beyond);
		AngryShopkeeper k = new AngryShopkeeper(6, false);
		room.withHero(h, () -> {
			for (int o : com.watabou.utils.PathFinder.NEIGHBOURS8) if (level.passable[beyond + o]) k.pos = beyond + o;
			GameScene.add(k);
			k.aggro(h);
		});
		boolean fights = f.until(400, () -> spdcoop.server.headless.Stage.attacks(k) > 0);
		room.withHero(h, () -> h.damage(90_000, new Rat()));
		boolean calm = f.until(200, () -> angry() == null);
		int[] left = {0};
		room.withGlobals(() -> {
			for (Mob m : new ArrayList<>(level.mobs)) if (m instanceof Shopkeeper && m != keeper) {
				left[0]++;
				Actor.remove(m);
				level.mobs.remove(m);
			}
		});
		f.until(20, () -> false);
		f.check.check("without a door he calms down when all he fought are dead", fights && calm && left[0] == 1, "fought " + fights + ", calm " + calm + ", peaceful " + left[0]);
	}

	/** He cannot be attacked while he is after a monster, nor before he is back. */
	private void busy() throws Exception {
		put(heroes.get(0), inside);
		put(heroes.get(1), beyond);
		put(heroes.get(2), beyond);
		put(heroes.get(3), beyond);
		int post = keeper.pos;
		boolean[] no = {false, false, false};
		Rat r = new Rat();
		room.withHero(heroes.get(0), () -> {
			int cell = -1;
			ShopRoom shop = (ShopRoom) ((RegularLevel) level).room(post);
			for (int i = 0; i < level.length(); i++) if (level.passable[i] && shop.inside(level.cellToPoint(i)) && level.distance(i, post) == 2 && Actor.findChar(i) == null) cell = i;
			r.pos = cell;
			r.state = r.PASSIVE;
			GameScene.add(r);
			no[0] = Provoke.start(keeper) == null;
			for (int i = 0; i < 5; i++) keeper.damage(3, heroes.get(0));
		});
		boolean away = f.until(400, () -> keeper.pos != post);
		room.withHero(heroes.get(0), () -> no[1] = Provoke.start(keeper) == null);
		boolean killed = f.until(800, () -> !level.mobs.contains(r)); // others may have come to the floor meanwhile
		if (keeper.pos != post) room.withHero(heroes.get(0), () -> no[2] = Provoke.start(keeper) == null);
		else no[2] = true;
		boolean home = f.until(800, () -> keeper.pos == post && ((GuardOwner) keeper).spdcoop$guard().ready());
		f.check.check("a shopkeeper cannot be attacked while he throws a monster out", no[0] && no[1] && no[2] && away && killed && home && level.mobs.contains(keeper),
				"refused " + no[0] + no[1] + no[2] + ", left " + away + ", killed it " + killed + ", home " + home);
	}

	private AngryShopkeeper angry() {
		for (Mob m : level.mobs) if (m instanceof AngryShopkeeper a) return a;
		return null;
	}

	/** One just inside, one in the doorway, one in the far corner, and one elsewhere on the floor. */
	private void begins() throws Exception {
		put(heroes.get(1), door);
		put(heroes.get(2), corner);
		f.until(20, () -> false);
		int post = keeper.pos;
		boolean[] could = new boolean[4];
		room.withGlobals(() -> { for (int i = 0; i < 4; i++) could[i] = new Ballistica(post, heroes.get(i).pos, Ballistica.STOP_TARGET | Ballistica.STOP_SOLID).collisionPos == heroes.get(i).pos; });
		int[] was = heroes.stream().mapToInt(h -> h.pos).toArray();
		for (NetCheck.Client c : clients) c.effects.clear();
		int[] at = new int[4];
		boolean[] crippled = new boolean[4];
		room.withHero(heroes.get(0), () -> {
			Provoke.start(keeper);
			for (int i = 0; i < 4; i++) {
				at[i] = heroes.get(i).pos;
				crippled[i] = heroes.get(i).buff(Cripple.class) != null;
			}
		});
		AngryShopkeeper k = angry();
		boolean right = true;
		StringBuilder how = new StringBuilder();
		for (int i = 0; i < 4; i++) {
			boolean pulled = at[i] != was[i];
			right &= pulled == could[i] && (!pulled || level.adjacent(at[i], post) && crippled[i]);
			how.append(could[i] ? " could be hit" : " safe").append(pulled ? ", pulled;" : ", left;");
		}
		right &= could[0] && could[1] && could[2] && !could[3] && java.util.Arrays.stream(at).distinct().count() == 4;
		boolean standsOpen = level.map[door] != Terrain.WALL;
		f.until(4, () -> false);
		long chains = clients.get(0).effects.stream().filter(p -> p.name().equals(Fx.CHAINS)).count();
		f.check.check("he pulls everyone he could hit beside him at the same moment, and nobody else", right && chains == java.util.stream.IntStream.range(0, 4).filter(i -> could[i]).count(),
				how + " " + chains + " chains seen");

		boolean shut = f.until(120, () -> level.map[door] == Terrain.WALL);
		int early = k.casts();
		f.until(4, () -> false);
		boolean told = clients.stream().allMatch(c -> c.level.map[door] == Terrain.WALL);
		boolean smoke = clients.get(0).effects.stream().anyMatch(p -> p.name().startsWith(Fx.EMIT + "speck"));
		f.check.check("then the door goes up in smoke, for every player", standsOpen && shut && k.doorShut() && told && smoke && early == 0,
				"open at first " + standsOpen + ", shut " + shut + ", every window " + told + ", smoke " + smoke + ", spells before " + early);

		int punches = spdcoop.server.headless.Stage.attacks(k);
		boolean cast = f.until(400, () -> { keep(); return k.casts() > 0 || spdcoop.server.headless.Stage.attacks(k) > punches; });
		f.check.check("his first move is to call for help", cast && k.casts() == 1 && k.lastSpell().summons() && level.mobs.size() >= 2, k.lastSpell() + ", " + level.mobs.size() + " creatures");
		boolean fights = f.until(800, () -> { keep(); return spdcoop.server.headless.Stage.attacks(k) > punches + 2; });
		f.until(20, () -> false);
		f.check.check("then he fights as ever, and the door stays shut", fights && level.map[door] == Terrain.WALL && f.differs() == null, f.differs());
	}

	private void keep() { for (Hero h : heroes) if (h.isAlive()) h.HP = h.HT = 5000; }

	/** The door comes back once nobody in the shop is alive, though somebody is elsewhere. */
	private void ends() throws Exception {
		int post = keeper.pos;
		room.withGlobals(() -> angry().HP = 7);
		List<Hero> in = new ArrayList<>();
		room.withGlobals(() -> { for (Hero h : heroes) if (((RegularLevel) level).room(h.pos) instanceof ShopRoom) in.add(h); });
		for (int i = 0; i < in.size(); i++) {
			Hero h = in.get(i);
			if (i == in.size() - 1) {
				f.until(100, () -> { keep(); return false; });
				f.check.check("one hero left standing in the shop keeps it shut", level.map[door] == Terrain.WALL, "");
			}
			room.withHero(h, () -> h.damage(90_000, new Rat()));
		}
		boolean back = f.until(400, () -> level.map[door] != Terrain.WALL);
		f.until(4, () -> false);
		f.check.check("the door is back when nobody in the shop is alive", back && level.map[door] == Terrain.DOOR || level.map[door] == Terrain.OPEN_DOOR, "terrain " + level.map[door]);
		List<Shopkeeper> keepers = new ArrayList<>();
		for (Mob m : level.mobs) if (m instanceof Shopkeeper s) keepers.add(s);
		boolean calm = angry() == null && keepers.size() == 1;
		Shopkeeper again = calm ? keepers.get(0) : null;
		boolean refuses = calm && again.pos != post;
		boolean[] no = {!refuses};
		if (refuses) room.withHero(heroes.get(3), () -> no[0] = Provoke.start(again) == null);
		boolean home = calm && f.until(800, () -> again.pos == post);
		f.until(60, () -> false);
		boolean windows = f.differs() == null;
		put(heroes.get(3), inside);
		int[] hp = {0, 0};
		boolean[] pulled = {false};
		if (home) room.withHero(heroes.get(3), () -> {
			AngryShopkeeper k = Provoke.start(again);
			if (k == null) return;
			hp[0] = k.HP;
			hp[1] = k.HT;
			pulled[0] = level.adjacent(heroes.get(3).pos, k.pos);
		});
		f.check.check("after winning he is peaceful, goes back to his spot, and has all his health for the next fight",
				calm && no[0] && home && windows && hp[0] > 7 && hp[0] == hp[1] && pulled[0],
				"calm " + calm + ", not to be attacked on the way " + no[0] + ", home " + home + ", windows " + windows + ", HP " + hp[0] + " of " + hp[1] + ", chain " + pulled[0]);
		f.check.check("and shuts the door again", f.until(200, () -> level.map[door] == Terrain.WALL), "");
		f.check.check("no rule broke in the shop", f.failures() == 0, f.failures() + " failures");
	}
}
