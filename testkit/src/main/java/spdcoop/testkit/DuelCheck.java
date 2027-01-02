package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Smite;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.DuelistArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.PathFinder;
import java.lang.reflect.Method;
import spdcoop.realtime.Readied;
import spdcoop.net.Messages;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import spdcoop.server.CustomNotes;
import spdcoop.server.Room;

/** A duelist's Challenge takes her and one enemy to a copy of the floor, and everybody else plays on. */
final class DuelCheck {
	private final FallCheck f;
	private NetCheck.Client ann, bob;
	private Hero a, b;
	private Room room;

	private DuelCheck(FallCheck f) { this.f = f; }

	static void run(NetCheck.Check check) { 
		FallCheck.run(check, f -> new DuelCheck(f).all());
		FallCheck.run(check, f -> new DuelCheck(f).combo());
	}

	/** A gladiator picks a move in his own window, and the host makes it. */
	private void combo() throws Exception {
		ann = f.join("ann", "WARRIOR");
		bob = f.join("bob", "MAGE");
		a = f.hero(ann);
		b = f.hero(bob);
		room = f.room(a.id());
		Mob[] two = set(100_000);
		a.subClass = HeroSubClass.GLADIATOR;
		ann.lines.clear();
		ann.send(new Messages.Order(Messages.Order.ABILITY, Messages.Order.COMBO + "SLAM"));
		boolean told = f.until(80, () -> ann.lines.stream().anyMatch(l -> l.contains("combo is over")));
		room.withHero(a, () -> {
			Combo c = Buff.affect(a, Combo.class);
			for (int i = 0; i < 4; i++) c.hit(two[0]);
		});
		ann.question = null;
		ann.send(new Messages.Order(Messages.Order.ABILITY, Messages.Order.COMBO + "SLAM"));
		boolean holds = f.until(80, () -> Readied.is(a));
		f.until(40, () -> false);
		holds &= ann.question == null && two[0].HP == two[0].HT && Readied.is(a);
		ann.send(new Messages.Order(Messages.Order.ABILITY, Messages.Order.COMBO + "SLAM")); // which does not call it off
		f.until(10, () -> false);
		holds &= Readied.is(a);
		int had = two[0].HP;
		ann.send(new Messages.Act(two[0].pos % room.level().width(), two[0].pos / room.level().width()));
		boolean hit = f.until(120, () -> two[0].HP < had && a.buff(Combo.class) == null && !Readied.is(a));
		room.withHero(a, () -> {
			Combo c = Buff.affect(a, Combo.class);
			for (int i = 0; i < 4; i++) c.hit(two[0]);
			c.useMove(Combo.ComboMove.SLAM);
		});
		hit &= Readied.is(a);
		room.withHero(a, () -> a.buff(Combo.class).detach());
		hit &= f.until(20, () -> !Readied.is(a));

		// With a friend there she has 5 seconds to pick a place in stopped time, and a moment more for the answer to arrive.
		int[] side = {-1};
		room.withHero(a, () -> {
			a.heroClass = HeroClass.DUELIST; // only she can
			a.STR = 30;
			Dagger dagger = new Dagger();
			a.belongings.weapon = dagger;
			dagger.activate(a);
			Buff.affect(a, MeleeWeapon.Charger.class).charges = 5;
			Dungeon.observe();
			for (int d : com.watabou.utils.PathFinder.NEIGHBOURS8) if (Dungeon.level.passable[a.pos + d] && com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(a.pos + d) == null) side[0] = a.pos + d;
			ann.question = null;
			dagger.execute(a, "ABILITY");
		});
		f.until(20, () -> ann.question != null);
		Messages.Question where = ann.question;
		boolean five = where != null && where.timeoutMs() == 5000;
		long began = System.nanoTime();
		f.until(206, () -> false); // just over 5 seconds
		if (where != null) ann.send(new Messages.Choose(where.questionId(), side[0]));
		boolean lands = f.until(40, () -> a.pos == side[0]);
		f.check("whoever has not picked a place after 5 seconds goes where they stand", five && side[0] >= 0 && lands, (where == null ? "nothing asked" : where.timeoutMs() + "") + " " + lands + " " + (System.nanoTime() - began) / 1_000_000 + " ms");
		a.heroClass = HeroClass.WARRIOR;
		f.until(80, () -> false);

		// One journal for everybody.
		ann.send(new Messages.Order(Messages.Order.NOTE, "+77\nDEPTH\n3\n\nShop here\nBuy the armor\nlater"));
		ann.send(new Messages.Order(Messages.Order.NOTE, "+78\nITEM_TYPE\n0\njava.lang.Runtime\nBad\n"));
		ann.send(new Messages.Order(Messages.Order.NOTE, "nonsense"));
		boolean wrote = f.until(80, () -> Notes.findCustomRecord(77) != null) && Notes.findCustomRecord(77).desc().equals("Buy the armor\nlater") && Notes.findCustomRecord(77).depth() == 3;
		bob.send(new Messages.Order(Messages.Order.NOTE, CustomNotes.written(Notes.findCustomRecord(77)).replace("later", "now")));
		boolean changed = f.until(80, () -> Notes.findCustomRecord(77).desc().endsWith("now")) && Notes.findCustomRecord(78) == null;
		bob.send(new Messages.Order(Messages.Order.NOTE, CustomNotes.gone(Notes.findCustomRecord(77))));
		boolean gone = f.until(80, () -> Notes.findCustomRecord(77) == null);
		f.check("everybody writes into the same journal", wrote && changed && gone, wrote + " " + changed + " " + gone);

		// What a monk can do is asked for by name as well.
		room.withHero(a, () -> {
			a.subClass = HeroSubClass.MONK;
			Buff.affect(a, MonkEnergy.class).energy = 3;
		});
		ann.send(new Messages.Order(Messages.Order.ABILITY, Messages.Order.MONK + "Focus"));
		boolean focus = f.until(80, () -> a.buff(MonkEnergy.MonkAbility.Focus.FocusBuff.class) != null) && a.buff(MonkEnergy.class).energy < 2.5f;
		ann.send(new Messages.Order(Messages.Order.ABILITY, Messages.Order.MONK + "DragonKick")); // too dear
		ann.send(new Messages.Order(Messages.Order.ABILITY, Messages.Order.MONK + "Nonsense"));
		f.until(20, () -> false);
		boolean dear = !Readied.is(a);
		room.withHero(a, () -> {
			a.buff(MonkEnergy.class).energy = 3;
			two[0].pos = a.pos + (Dungeon.level.passable[a.pos + 3] ? 3 : -3);
			two[1].pos = two[0].pos + Dungeon.level.width();
		});
		ann.send(new Messages.Order(Messages.Order.ABILITY, Messages.Order.MONK + "Flurry"));
		boolean flurry = f.until(80, () -> Readied.is(a));
		int whole = two[0].HP;
		room.withHero(a, () -> {
			// Or she would go on with the fight from before by herself.
			((spdcoop.realtime.RtHero) a).spdcoop$current(-1);
			((spdcoop.realtime.RtHero) a).spdcoop$tapped(-1);
			two[0].pos = a.pos + (Dungeon.level.passable[a.pos + 1] ? 1 : -1);
		});
		f.until(20, () -> false);
		flurry &= two[0].HP == whole && Readied.is(a); // it waits for her attack
		ann.send(new Messages.Act(two[0].pos % room.level().width(), two[0].pos / room.level().width()));
		flurry &= f.until(80, () -> two[0].HP < whole && !Readied.is(a));
		f.check("a monk's abilities are asked for by name", focus && dear && flurry, focus + " " + dear + " " + flurry);
		f.until(40, () -> false);

		// A paladin's blow comes with the next attack.
		com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome tome = new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome();
		room.withHero(a, () -> {
			a.subClass = HeroSubClass.PALADIN;
			tome.identify();
			a.belongings.artifact = tome;
			tome.activate(a);
			tome.directCharge(5);
			two[0].pos = a.pos + (Dungeon.level.passable[a.pos + 3] ? 3 : -3);
			two[1].pos = two[0].pos + Dungeon.level.width();
			Smite.INSTANCE.onCast(tome, a);
		});
		f.until(60, () -> false);
		boolean waits = Readied.is(a);
		int left = two[0].HP;
		room.withHero(a, () -> {
			// Or she would go on with the fight from before by herself.
			((spdcoop.realtime.RtHero) a).spdcoop$current(-1);
			((spdcoop.realtime.RtHero) a).spdcoop$tapped(-1);
			two[0].pos = a.pos + (Dungeon.level.passable[a.pos + 1] ? 1 : -1);
		});
		f.until(20, () -> false);
		waits &= two[0].HP == left && Readied.is(a);
		ann.send(new Messages.Act(two[0].pos % room.level().width(), two[0].pos / room.level().width()));
		boolean smites = f.until(80, () -> two[0].HP < left && !Readied.is(a));
		f.check("a Smite takes the place of the next attack", waits && smites, waits + " " + smites);
		f.check("a gladiator's move is asked for by name, and made with the next attack if the combo is long enough", told && holds && hit && f.failures() == 0, told + " " + holds + " " + hit + " " + f.failures());
	}


	private void all() throws Exception {
		ann = f.join("ann", "DUELIST");
		bob = f.join("bob", "MAGE");
		a = f.hero(ann);
		b = f.hero(bob);
		room = f.room(a.id());
		time();
		wins();
		stairs();
		leaves();
		falls();
		boss();
		f.check("no rule broke over a duel", f.failures() == 0 && !ann.conn.closed() && !bob.conn.closed(), f.failures() + " errors");
		breaks();
	}

	/** Alone on the floor but for two enemies that do nothing, one of them right beside her. */
	private Mob[] set(int health) {
		StairsCheck.calm(room);
		Mob[] two = {new Still(), new Still()};
		room.withHero(a, () -> {
			for (Mob m : room.level().mobs.toArray(new Mob[0])) {
				room.level().mobs.remove(m);
				Actor.remove(m);
			}
			for (Hero h : new Hero[] {a, b}) {
				h.lvl = 20;
				h.exp = 0;
				h.HP = h.HT = 1000;
			}
			for (Mob m : two) {
				m.HP = m.HT = health;
				m.pos = free(a.pos);
				m.state = m.HUNTING;
				GameScene.add(m);
			}
		});
		return two;
	}

	/** It has something to drop, and never strikes. */
	public static final class Still extends Gnoll {
		{
			EXP = 10;
			maxLvl = 30;
			loot = MysteryMeat.class;
			lootChance = 1;
		}
		int turns;

		@Override protected boolean act() {
			turns++;
			spend(TICK);
			return true;
		}
	}

	private static int free(int near) {
		PathFinder.buildDistanceMap(near, Dungeon.level.passable);
		int best = -1;
		for (int c = 0; c < Dungeon.level.length(); c++)
			if (PathFinder.distance[c] != Integer.MAX_VALUE && !Dungeon.level.avoid[c] && Actor.findChar(c) == null && Dungeon.level.getTransition(c) == null && (best < 0 || PathFinder.distance[c] < PathFinder.distance[best])) best = c;
		return best;
	}

	/** Uses the ability on whoever is on this cell. */
	static void activate(Hero a, int cell) {
		ClassArmor armor = new DuelistArmor();
		armor.charge = 100;
		try {
			Method m = Challenge.class.getDeclaredMethod("activate", ClassArmor.class, Hero.class, Integer.class);
			m.setAccessible(true);
			m.invoke(new Challenge(), armor, a, cell);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private void challenge(Mob foe) {
		room.withHero(a, () -> {
			Dungeon.observe();
			activate(a, foe.pos);
		});
	}

	private boolean away() throws Exception { return f.until(40, () -> f.room(a.id()) != room); }
	private boolean back(int beats) throws Exception { return f.until(beats, () -> f.room(a.id()) == room); }
	private boolean here(Char c) {
		boolean[] is = {false};
		room.withGlobals(() -> is[0] = Actor.chars().contains(c) && (c instanceof Hero || room.level().mobs.contains(c)));
		return is[0];
	}

	private void time() throws Exception {
		Mob[] two = set(500);
		f.until(20, () -> false);
		int from = a.pos;
		ann.sounds.clear();
		bob.sounds.clear();
		challenge(two[0]);
		boolean went = away();
		Room duel = f.room(a.id());
		f.until(20, () -> false);
		boolean puff = bob.sounds.contains(Assets.Sounds.PUFF) && !ann.sounds.contains(Assets.Sounds.PUFF);
		f.check("those who stay see her vanish in a puff of smoke", puff, bob.sounds + " / " + ann.sounds);
		boolean alone = duel.heroes().size() == 1 && duel.level().mobs.size() == 1 && duel.level().mobs.contains(two[0]) && duel.level() != room.level() && duel.level().getClass() == room.level().getClass();
		boolean gone = !here(a) && !here(two[0]) && here(b) && here(two[1]);
		boolean unseen = !bob.world.containsKey(a.id()) && !bob.world.containsKey(two[0].id()) && bob.world.containsKey(two[1].id());
		boolean sees = ann.world.containsKey(two[0].id()) && !ann.world.containsKey(two[1].id()) && !ann.world.containsKey(b.id());
		int turns = ((Still) two[1]).turns;
		f.until(80, () -> false);
		boolean on = ((Still) two[1]).turns > turns && two[1].buff(Challenge.SpectatorFreeze.class) == null;
		f.check("a duel is fought where nobody else is, and nobody is frozen for it", went && alone && gone && unseen && sees && on, went + " " + alone + " " + gone + " " + unseen + " " + sees + " " + on);

		// Somebody stands where she was, and far apart is not over.
		room.withHero(b, () -> b.pos = from);
		duel.withHero(a, () -> {
			int far = a.pos;
			PathFinder.buildDistanceMap(a.pos, Dungeon.level.passable);
			for (int c = 0; c < Dungeon.level.length(); c++) if (PathFinder.distance[c] != Integer.MAX_VALUE && Dungeon.level.distance(c, a.pos) > Dungeon.level.distance(far, a.pos) && Actor.findChar(c) == null) far = c;
			two[0].pos = far;
		});
		int apart = duel.level().distance(a.pos, two[0].pos);
		f.until(80, () -> false);
		boolean lasts = f.room(a.id()) == duel && apart > 5;
		duel.withHero(a, () -> two[0].pos = a.pos + (Actor.findChar(a.pos + 1) == null && Dungeon.level.passable[a.pos + 1] ? 1 : -1));
		int[] beats = {0};
		boolean ends = f.until(1600, () -> ++beats[0] > 0 && f.room(a.id()) == room);
		f.until(20, () -> false);
		boolean both = here(a) && here(two[0]) && two[0].isAlive() && a.pos != two[0].pos && a.pos != b.pos && two[0].pos != b.pos && a.buff(Challenge.DuelParticipant.class) == null && two[0].buff(Challenge.DuelParticipant.class) == null;
		boolean near = room.level().distance(a.pos, from) <= 2;
		int then = ((Still) two[0]).turns;
		f.until(120, () -> false);
		boolean acts = ((Still) two[0]).turns > then;
		boolean seen = bob.world.containsKey(a.id()) && bob.world.containsKey(two[0].id()) && ann.world.containsKey(b.id()) && ann.world.containsKey(two[1].id());
		f.check("when its time is over both are back, each on a tile of their own", lasts && ends && both && near && acts && seen, lasts + " " + ends + " " + both + " " + near + " " + acts + " " + seen + ", after " + beats[0] + " beats more");
	}

	private void wins() throws Exception {
		Mob[] two = set(500);
		int exp = b.exp + b.lvl * 1000, lay = lying(b), hers = lying(a);
		room.withHero(a, () -> a.talents.get(3).put(Talent.INVIGORATING_VICTORY, 4));
		challenge(two[0]);
		away();
		f.until(20, () -> false);
		Room duel = f.room(a.id());
		a.HP = 500;
		duel.withHero(a, () -> two[0].damage(5000, a));
		boolean waits = !back(20), ends = back(200);
		f.until(20, () -> false);
		f.check("a duel that is won brings her back with what the enemy had, and a friend gets a share", waits && ends && here(a) && !here(two[0]) && a.HP > 500 && lying(a) > hers && lying(b) > lay && b.exp + b.lvl * 1000 > exp,
				waits + " " + ends + ", " + a.HP + " HP, " + hers + " to " + lying(a) + " and " + lay + " to " + lying(b) + ", " + (b.exp + b.lvl * 1000 - exp) + " experience");
	}

	private int lying(Hero h) {
		int[] n = {0};
		room.withHero(h, () -> room.level().heaps.valueList().forEach(x -> n[0] += x.items.size()));
		return n[0];
	}

	/** The stairs of the copy lead nowhere, and a fall takes her down with the enemy left behind. */
	private void stairs() throws Exception {
		Mob[] two = set(500);
		challenge(two[0]);
		away();
		f.until(20, () -> false);
		Room duel = f.room(a.id());
		Level l = duel.level();
		int down = l.getTransition(null).cell(), w = l.width();
		duel.withHero(a, () -> a.pos = free(down));
		ann.send(new Messages.Act(down % w, down / w));
		f.until(60, () -> false);
		boolean stays = f.room(a.id()) == duel;
		duel.withHero(a, () -> com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm.heroFall(a.pos));
		boolean fell = f.until(80, () -> f.room(a.id()) != duel && f.room(a.id()) != room);
		f.until(20, () -> false);
		f.check("no stairs lead out of a duel, and whoever falls down a chasm leaves the enemy behind", stays && fell && f.room(a.id()).depth() == 2 && here(two[0]), stays + " " + fell + " " + here(two[0]));
		room = f.room(a.id());
		Room above = f.room(b.id());
		above.withHero(b, () -> com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm.heroFall(b.pos));
		f.until(80, () -> f.room(b.id()) == room);
		f.until(20, () -> false);
	}

	private void leaves() throws Exception {
		Mob[] two = set(500);
		challenge(two[0]);
		boolean went = away();
		f.until(20, () -> false);
		f.leave(ann);
		f.until(20, () -> false);
		boolean foe = here(two[0]) && here(two[1]);
		ann = f.join("ann", "DUELIST");
		a = f.hero(ann);
		f.check("a player who leaves in a duel is on the floor again when they come back, and so is the enemy", went && foe && f.room(a.id()) == room && a.isAlive() && here(two[0]), went + " " + foe);
	}

	private void falls() throws Exception {
		Mob[] two = set(500);
		challenge(two[0]);
		boolean went = away();
		f.until(20, () -> false);
		f.room(a.id()).withHero(a, () -> a.damage(100_000, new Gold()));
		boolean home = back(40);
		f.until(20, () -> false);
		boolean lies = !a.isAlive() && here(two[0]) && room.heroes().contains(a) && bob.world.containsKey(a.id());
		f.check("whoever loses a duel lies on the floor again, where a friend can help", went && home && lies, went + " " + home + " " + lies);
		room.withGlobals(() -> {
			for (Mob m : room.level().mobs.toArray(new Mob[0])) {
				room.level().mobs.remove(m);
				Actor.remove(m);
			}
		});
		f.stepOnto(room, bob, b, a.pos);
		f.check("and they do", f.until(400, a::isAlive) && f.room(a.id()) == room, a.HP + " HP");
	}

	private void boss() throws Exception {
		Mob[] two = set(500);
		Goo goo = new Goo();
		Rat rat = new Rat();
		room.withHero(a, () -> {
			room.level().mobs.remove(two[0]);
			Actor.remove(two[0]);
			goo.pos = free(a.pos);
			GameScene.add(goo);
			rat.pos = free(a.pos);
			GameScene.add(rat);
		});
		challenge(goo);
		f.until(40, () -> false);
		f.check("a boss is fought on the spot, and nobody is frozen for that either", f.room(a.id()) == room && goo.buff(Challenge.DuelParticipant.class) != null && rat.buff(Challenge.SpectatorFreeze.class) == null, "");
	}

	/** One whose rules can be made to break. It can be saved, so it is no nameless class. */
	public static class Faulty extends Rat {
		static boolean turn, floor;

		@Override protected boolean act() {
			if (turn) throw new IllegalStateException("for the check: a turn");
			return super.act();
		}

		@Override public boolean isAlive() {
			if (floor) {
				floor = false;
				throw new IllegalStateException("for the check: a floor");
			}
			return super.isAlive();
		}
	}

	/** An error costs the one who made it a turn. One outside of anybody's turn puts the players out, and the floor is still as it was when they are back. */
	private void breaks() throws Exception {
		Faulty it = new Faulty();
		it.HP = it.HT = 77;
		room = f.room(a.id());
		room.withHero(a, () -> {
			it.pos = free(a.pos);
			GameScene.add(it);
		});
		f.until(10, () -> false);
		int had = f.failures();
		Faulty.turn = true;
		f.until(200, () -> false);
		Faulty.turn = false;
		boolean on = f.failures() > had && !ann.conn.closed() && f.room(a.id()) == room && here(it);
		Faulty.floor = true;
		boolean out = f.until(100, () -> ann.conn.closed() && f.room(a.id()) == null);
		ann = f.join("ann", "DUELIST");
		a = f.hero(ann);
		Room again = f.room(a.id());
		boolean kept = again == room && here(it);
		f.until(100, () -> false);
		f.restart();
		ann = f.join("ann", "DUELIST");
		a = f.hero(ann);
		boolean saved = f.room(a.id()).level().mobs.stream().anyMatch(m -> m instanceof Faulty && m.HT == 77);
		f.check("an error costs one turn, and a floor that breaks is kept as it was", on && out && kept && saved, on + " " + out + " " + kept + " " + saved);
	}
}
