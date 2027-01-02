package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.windows.WndMonkAbilities;
import spdcoop.api.AbilitySlot;
import spdcoop.api.SlotPick;
import spdcoop.realtime.ui.WndAbilityPick;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Flash;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dirk;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AssassinsBlade;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.AscendedForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpiritHawk;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.mage.WarpBeacon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.DeathMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.Endure;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.AuraOfProtection;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Cleanse;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.DivineIntervention;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.SummonElemental;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import spdcoop.api.StepAim;
import spdcoop.realtime.Owners;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.Words;
import spdcoop.server.Room;
import spdcoop.server.Server;
import spdcoop.server.Stands;
import spdcoop.server.headless.Stage;

/** Class abilities and spells with two heroes on a floor: who they help, and whose a summon is. */
final class ClassCheck {
	/** Reaches what an item only does when it is used. */
	private static final class Fire extends SummonElemental {
		void cast(Hero h) {
			curUser = h;
			curItem = this;
			onCast(h);
		}
	}

	private static final class Earth extends WandOfLivingEarth {
		void zap(Hero h, int cell) {
			curUser = h;
			curItem = this;
			onZap(new Ballistica(h.pos, cell, Ballistica.STOP_TARGET));
		}
	}

	private final NetCheck.Check check;
	private final Server server = new Server();
	private final Room room;
	/** The first to join, and the second. Whatever the rules do for "the hero" by mistake, they do for the first. */
	private final Hero first, second;
	/** An open field with room around it. */
	private int spot;

	static void run(NetCheck.Check check) {
		ClassCheck c = new ClassCheck(check);
		c.words();
		c.shadows();
		c.cleanse();
		c.intervention();
		c.aura();
		c.marks();
		c.shield();
		c.summons();
		c.feint();
		c.flurry();
		c.others();
		c.sight();
		c.beacon();
		c.places();
	}

	private ClassCheck(NetCheck.Check check) {
		this.check = check;
		server.start(4243);
		room = server.open(1, 0, HeroClass.WARRIOR, new Stands.Recording());
		first = room.hero();
		second = room.addHero(HeroClass.CLERIC);
		room.withGlobals(() -> {
			int w = room.level().width(), most = -1;
			for (int c = 0; c < room.level().length(); c++) {
				int x = c % w, free = 0;
				if (x < 3 || x > w - 4 || c / w < 3 || c / w > room.level().height() - 4) continue;
				for (int dx = -3; dx <= 3; dx++) for (int dy = -2; dy <= 2; dy++) if (clear(c + dx + dy * w)) free++;
				if (clear(c) && free > most) {
					most = free;
					spot = c;
				}
			}
		});
		calm();
	}

	private boolean clear(int c) { return room.level().passable[c] && !room.level().solid[c] && room.level().traps.get(c) == null && room.level().getTransition(c) == null; }

	/** Nobody else about, and both unhurt with nothing on them, the second right beside the first. */
	private void calm() {
		room.withGlobals(() -> {
			for (Char c : new ArrayList<>(Actor.chars())) if (!(c instanceof Hero)) Actor.remove(c);
			room.level().mobs.clear();
			for (Hero h : List.of(first, second)) {
				for (Buff b : new ArrayList<>(h.buffs())) if (b instanceof Barrier || b instanceof AscendedForm.AscendBuff || b instanceof DivineIntervention.DivineShield || b instanceof AuraOfProtection.AuraBuff || b instanceof Invisibility) b.detach();
				h.HP = h.HT = 1000;
				h.lvl = 20;
				h.belongings.armor = null;
			}
			first.pos = spot;
			second.pos = spot + 1;
		});
		server.step();
	}

	private Rat rat(int cell) {
		Rat r = new Rat() {
			@Override protected boolean act() {
				spend(TICK);
				return true;
			}
		};
		r.HP = r.HT = 500;
		r.pos = cell;
		room.withGlobals(() -> GameScene.add(r));
		return r;
	}

	private static void talent(Hero h, Talent t, int points) {
		LinkedHashMap<Talent, Integer> tier = h.talents.get(3);
		tier.put(t, points);
	}

	private static void use(ArmorAbility ability, ClassArmor armor, Hero h, Integer at) {
		try {
			Method m = ability.getClass().getDeclaredMethod("activate", ClassArmor.class, Hero.class, Integer.class);
			m.setAccessible(true);
			m.invoke(ability, armor, h, at);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Presses the button of a window whose words begin with this. */
	private static void press(Window w, String words) {
		try {
			var f = com.watabou.noosa.Group.class.getDeclaredField("members");
			f.setAccessible(true);
			for (Object o : new ArrayList<>((List<?>) f.get(w))) {
				if (!(o instanceof com.shatteredpixel.shatteredpixeldungeon.ui.RedButton b) || !b.text().replace("_", "").startsWith(words)) continue;
				Method m = b.getClass().getDeclaredMethod("onClick");
				m.setAccessible(true);
				m.invoke(b);
				return;
			}
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	/** The first choice of a window. */
	private static void press(Window w) {
		try {
			Method m = w.getClass().getDeclaredMethod("onSelect", int.class);
			m.setAccessible(true);
			m.invoke(w, 0);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static ClassArmor armor(Hero h) {
		ClassArmor a = ClassArmor.upgrade(h, new ClothArmor());
		a.charge = 100;
		return a;
	}

	private void steps(float seconds) { for (int i = 0; i < seconds / RealTime.DT; i++) server.step(); }

	private <T extends Mob> List<T> all(Class<T> what) { return room.level().mobs.stream().filter(what::isInstance).map(what::cast).toList(); }

	// ---- the cleric's spells

	private void cleanse() {
		calm();
		second.subClass = HeroSubClass.PRIEST;
		talent(second, Talent.CLEANSE, 2);
		room.withHero(first, () -> Buff.affect(first, Weakness.class, 50f));
		room.withHero(second, () -> {
			Dungeon.observe();
			Cleanse.INSTANCE.onCast(new HolyTome(), second);
		});
		check.check("Cleanse also clears another player, and gives them the barrier", first.buff(Weakness.class) == null && first.buff(Barrier.class) != null && second.buff(Barrier.class) != null, first.buffs().toString());
	}

	private void intervention() {
		calm();
		talent(second, Talent.DIVINE_INTERVENTION, 1);
		room.withHero(second, () -> {
			Buff.affect(second, AscendedForm.AscendBuff.class).reset();
			DivineIntervention.INSTANCE.onCast(new HolyTome(), second);
		});
		steps(2);
		int had = first.shielding();
		Rat r = rat(spot - 1);
		room.withHero(first, () -> first.damage(40, r));
		check.check("Divine Intervention shields another player", had == 150 && first.HP == 1000 && first.shielding() == 110, had + ", then " + first.shielding() + " and " + first.HP + " HP");
		room.withHero(second, () -> second.buff(AscendedForm.AscendBuff.class).detach());
		steps(1.5f);
		check.check("and no longer than the cleric is ascended", first.shielding() == 0, "" + first.shielding());
	}

	private void aura() {
		calm();
		second.subClass = HeroSubClass.PALADIN;
		second.talents.get(2).put(Talent.AURA_OF_PROTECTION, 2);
		Rat r = new Rat() {
			@Override public int damageRoll() { return 100; }
			@Override public int attackSkill(Char target) { return INFINITE_ACCURACY; }
		};
		r.pos = spot - 1;
		room.withGlobals(() -> GameScene.add(r));
		int[] without = blows(r);
		room.withHero(second, () -> Buff.affect(second, AuraOfProtection.AuraBuff.class, 500f));
		int[] with = blows(r);
		second.pos = spot + 3;
		int[] away = blows(r);
		check.check("Aura of Protection covers another player within 2 tiles, whoever's turn it is",
				Arrays.equals(without, new int[] {100, 100, 100}) && Arrays.equals(with, new int[] {70, 70, 70}) && Arrays.equals(away, without), Arrays.toString(without) + " " + Arrays.toString(with) + " " + Arrays.toString(away));
	}

	/** What the first hero loses to a blow on their own turn and on the other's, and to something that is not a blow. */
	private int[] blows(Mob by) {
		int[] lost = new int[3];
		for (int i = 0; i < 3; i++) {
			int way = i;
			first.HP = 1000;
			room.withHero(way == 1 ? second : first, () -> {
				if (way < 2) by.attack(first);
				else first.damage(100, new ClassCheck.Harm());
			});
			lost[i] = 1000 - first.HP;
		}
		first.HP = 1000;
		return lost;
	}

	/** Neither a creature nor anything a hero could be proof against. */
	private static final class Harm {}

	// ---- the rogue

	private void marks() {
		calm();
		talent(first, Talent.DOUBLE_MARK, 1);
		ClassArmor armor = armor(first);
		Rat aim = rat(spot - 3), near = rat(spot - 1), far = rat(spot + 3);
		float[] left = new float[2];
		boolean[] on = new boolean[3];
		room.withHero(first, () -> {
			Dungeon.observe();
			use(new DeathMark(), armor, first, aim.pos);
			left[0] = armor.charge;
			for (Rat r : List.of(aim, near, far)) on[List.of(aim, near, far).indexOf(r)] = r.buff(DeathMark.DeathMarkTracker.class) != null;
		});
		check.check("Double Mark also marks the nearest enemy that is not marked", on[0] && on[1] && !on[2] && left[0] < 75 && left[0] > 50, Arrays.toString(on) + ", charge left " + left[0]);
		calm();
		Rat alone = rat(spot - 1);
		armor.charge = 100;
		room.withHero(first, () -> {
			Dungeon.observe();
			use(new DeathMark(), armor, first, alone.pos);
			left[1] = armor.charge;
			on[0] = first.buff(DeathMark.DoubleMarkTracker.class) == null;
		});
		check.check("a lone enemy costs one mark", left[1] == 75 && on[0], "charge left " + left[1]);
		talent(first, Talent.DOUBLE_MARK, 0);
	}

	/** Each of them in turn is the rogue, and the other one strikes the last blow. */
	private void shield() {
		int[] got = new int[4];
		for (Hero rogue : List.of(first, second)) for (boolean friend : new boolean[] {false, true}) {
			calm();
			Hero other = rogue == first ? second : first;
			talent(rogue, Talent.DEATHLY_DURABILITY, 4);
			talent(other, Talent.DEATHLY_DURABILITY, 0);
			ClassArmor armor = armor(rogue);
			Rat r = rat(spot - 1);
			r.HP = 100;
			room.withHero(rogue, () -> {
				Dungeon.observe();
				use(new DeathMark(), armor, rogue, r.pos);
			});
			Hero by = friend ? other : rogue;
			room.withHero(by, () -> r.damage(1000, by));
			for (int i = 0; i < 8 / RealTime.DT && r.buff(DeathMark.DeathMarkTracker.class) != null; i++) server.step();
			got[(rogue == first ? 0 : 2) + (friend ? 1 : 0)] = other.buff(Barrier.class) != null ? -1 : rogue.buff(Barrier.class) == null ? 0 : rogue.buff(Barrier.class).shielding();
		}
		check.check("Deathly Durability shields the rogue who set the mark, whoever joined first", Arrays.stream(got).allMatch(n -> n >= 45), Arrays.toString(got));
	}

	// ---- summons

	private void summons() {
		calm();
		room.withHero(first, () -> use(new SpiritHawk(), armor(first), first, first.pos));
		room.withHero(second, () -> use(new SpiritHawk(), armor(second), second, second.pos));
		List<SpiritHawk.HawkAlly> hawks = all(SpiritHawk.HawkAlly.class);
		calm();
		room.withHero(first, () -> use(new ShadowClone(), armor(first), first, first.pos));
		room.withHero(second, () -> use(new ShadowClone(), armor(second), second, second.pos));
		List<ShadowClone.ShadowAlly> clones = all(ShadowClone.ShadowAlly.class);
		check.check("two players each have a hawk, and a shadow clone", owners(hawks) && owners(clones), hawks.size() + " hawks, " + clones.size() + " clones");

		// Each stays with its own hero, also when the other one is nearer. One at a time, as two can block each other's way in a corridor.
		int[] apart = new int[4];
		for (int i = 0; i < 2; i++) {
			calm();
			Hero h = i == 0 ? first : second, o = i == 0 ? second : first;
			room.withHero(h, () -> use(new ShadowClone(), armor(h), h, h.pos));
			ShadowClone.ShadowAlly it = all(ShadowClone.ShadowAlly.class).get(0);
			room.withGlobals(() -> {
				h.pos = spot;
				PathFinder.buildDistanceMap(spot, room.level().passable);
				int best = spot;
				for (int c = 0; c < PathFinder.distance.length; c++) if (PathFinder.distance[c] <= 14 && PathFinder.distance[c] > PathFinder.distance[best] && clear(c)) best = c;
				o.pos = best;
				it.pos = near(o.pos, h.pos);
			});
			apart[i] = way(it, h);
			steps(20);
			apart[i + 2] = way(it, h);
		}
		check.check("a summon goes back to its own hero, past the other", apart[0] > 6 && apart[1] > 6 && apart[2] <= 3 && apart[3] <= 3, Arrays.toString(apart));

		Bundle b = new Bundle();
		int[] saved = new int[2];
		room.withHero(first, () -> {
			clones.get(0).storeInBundle(b);
			ShadowClone.ShadowAlly again = new ShadowClone.ShadowAlly();
			again.restoreFromBundle(b);
			saved[0] = Owners.id(clones.get(0));
			saved[1] = Owners.id(again);
		});
		check.check("a saved summon still knows whose it is", saved[0] != 0 && saved[0] == saved[1], Arrays.toString(saved));

		calm();
		for (int twice = 0; twice < 2; twice++) for (Hero h : List.of(first, second)) room.withHero(h, () -> new Fire().cast(h));
		List<Elemental> fires = all(Elemental.class);
		check.check("each can have a summoned elemental, and calls back their own", owners(fires), fires.size() + "");

		calm();
		for (Hero h : List.of(first, second)) {
			Rat r = rat(h == first ? spot - 3 : spot + 3);
			r.HP = r.HT = 100_000;
			Earth wand = new Earth();
			wand.level(5);
			for (int i = 0; i < 12; i++) room.withHero(h, () -> wand.zap(h, r.pos));
		}
		List<WandOfLivingEarth.EarthGuardian> stones = all(WandOfLivingEarth.EarthGuardian.class);
		check.check("each wand of living earth has its own guardian", owners(stones), stones.size() + "");
	}

	/** The free cell beside this one on the way to that one, so that nobody stands in a dead end behind somebody. */
	private int near(int cell, int to) {
		PathFinder.buildDistanceMap(to, room.level().passable);
		int best = cell;
		for (int n : PathFinder.NEIGHBOURS8) if (clear(cell + n) && Actor.findChar(cell + n) == null && PathFinder.distance[cell + n] < PathFinder.distance[best]) best = cell + n;
		return best;
	}

	private int way(Char from, Hero to) {
		int[] d = new int[1];
		room.withGlobals(() -> {
			PathFinder.buildDistanceMap(to.pos, room.level().passable);
			d[0] = PathFinder.distance[from.pos];
		});
		return d[0];
	}

	/** Two of them, one for each hero. */
	private boolean owners(List<? extends Mob> two) { return two.size() == 2 && two.stream().map(Owners::id).sorted().toList().equals(List.of(first.id(), second.id()).stream().sorted().toList()); }

	// ---- the duelist

	private void feint() {
		calm();
		ClassArmor armor = armor(first);
		int from = first.pos, to = spot + room.level().width();
		room.withHero(first, () -> use(new Feint(), armor, first, to));
		List<Feint.AfterImage> left = all(Feint.AfterImage.class);
		check.check("Feint leaves its image on the tile the duelist was on", left.size() == 1 && left.get(0).pos == from && first.pos == to, left.stream().map(m -> m.pos).toList() + ", from " + from + " to " + first.pos);
	}

	private void flurry() {
		calm();
		first.subClass = HeroSubClass.MONK;
		Rat r = rat(spot - 1);
		r.HP = r.HT = 100_000;
		MonkEnergy.MonkAbility flurry = new MonkEnergy.MonkAbility.Flurry();
		int used = 0, beats = Math.round(6 * RealTime.turnSeconds() / RealTime.DT);
		steps(4);
		float before = Actor.now();
		for (int i = 0; i < beats; i++) {
			boolean[] did = new boolean[1];
			room.withHero(first, () -> {
				MonkEnergy energy = Buff.affect(first, MonkEnergy.class);
				energy.energy = 20;
				if (!first.ready || !flurry.usable(energy)) return;
				flurry.doAbility(first, r.pos);
				did[0] = true;
			});
			if (did[0]) used++;
			server.step();
		}
		float turns = Actor.now() - before;
		check.check("a monk's flurry works about once a turn", used >= turns - 1.5f && used <= turns + 1, used + " in " + turns + " turns");
	}

	// ---- talents that count on somebody else's turn

	/** Hits for exactly 100 and always does. */
	private Gnoll bully(int cell) {
		Gnoll r = new Gnoll() {
			@Override protected boolean act() {
				spend(TICK);
				return true;
			}
			@Override public int damageRoll() { return 100; }
			@Override public int attackSkill(Char target) { return INFINITE_ACCURACY; }
		};
		r.HP = r.HT = 100_000;
		r.pos = cell;
		room.withGlobals(() -> GameScene.add(r));
		return r;
	}

	/** The second hero has the talent, and the rules are about the first when it counts. */
	private void others() {
		calm();
		talent(second, Talent.SHRUG_IT_OFF, 4);
		Gnoll r = bully(spot - 1);
		room.withHero(second, () -> use(new Endure(), armor(second), second, second.pos));
		room.withHero(first, () -> r.attack(second));
		check.check("Shrug It Off protects the warrior on whoever's turn", second.HP >= 1000 - 25, "" + second.HP);

		calm();
		second.subClass = HeroSubClass.WARLOCK;
		talent(second, Talent.SOUL_SIPHON, 3);
		Gnoll marked = bully(spot - 1);
		first.HP = second.HP = 500;
		room.withHero(second, () -> Buff.affect(marked, SoulMark.class, 50f));
		room.withHero(first, () -> marked.defenseProc(first, 100));
		check.check("a friend's blow on a soul mark heals the warlock as an ally's does, and not the friend", first.HP == 500 && second.HP == 516, first.HP + " and " + second.HP);
		talent(second, Talent.NECROMANCERS_MINIONS, 3);
		int wraiths = 0;
		for (int i = 0; i < 40; i++) {
			Rat dies = rat(spot - 1);
			room.withHero(second, () -> Buff.affect(dies, SoulMark.class, 50f));
			room.withHero(first, () -> dies.damage(100_000, first));
			for (Wraith w : all(Wraith.class)) {
				if (Owners.id(w) == second.id()) wraiths++;
				room.withGlobals(() -> w.destroy());
			}
		}
		check.check("and a friend's kill can raise a wraith for the warlock", wraiths > 3, wraiths + " of 40");

		calm();
		talent(second, Talent.RATSISTANCE, 4);
		Gnoll big = bully(spot - 1);
		room.withHero(second, () -> use(new Ratmogrify(), armor(second), second, big.pos));
		Ratmogrify.TransmogRat small = all(Ratmogrify.TransmogRat.class).get(0);
		int[] roll = new int[1];
		room.withHero(first, () -> roll[0] = small.damageRoll());
		check.check("Ratsistance weakens the rat for everybody", roll[0] >= 64 && roll[0] <= 67, "" + roll[0]);
		talent(second, Talent.RATLOMACY, 1);
		room.withHero(second, () -> use(new Ratmogrify(), armor(second), second, small.pos));
		check.check("and an allied rat belongs to who won it over", small.alignment == Char.Alignment.ALLY && Owners.id(small) == second.id(), small.alignment + " of " + Owners.id(small));

		calm();
		talent(second, Talent.INVIGORATING_VICTORY, 4);
		second.HP = 100;
		Gnoll foe = bully(spot - 1);
		room.withHero(second, () -> use(new Challenge(), armor(second), second, foe.pos));
		room.withHero(first, () -> foe.damage(1_000_000, first));
		check.check("a duel is won for the duelist, also by a friend's blow", second.HP >= 120 && first.HP == 1000, second.HP + "");

		calm();
		talent(second, Talent.NATURES_AID, 2);
		room.withHero(second, Dungeon::observe);
		room.withHero(first, () -> {
			Sungrass p = new Sungrass();
			p.pos = first.pos;
			room.level().plants.put(p.pos, p);
			p.trigger();
		});
		check.check("Nature's Aid works when a friend steps on the plant", second.buff(Barkskin.class) != null && first.buff(Barkskin.class) == null, second.buffs().toString());
	}

	/** A foe goes after the nearest hero. One it cannot see is no cover for the other. */
	private void sight() {
		calm();
		first.pos = spot - 1;
		second.pos = spot + 1;
		room.withHero(first, () -> Buff.affect(first, Invisibility.class, 500f));
		int saw = 0;
		for (int i = 0; i < 6; i++) {
			Rat r = new Rat() { @Override public float speed() { return 0.01f; } };
			r.HP = r.HT = 100_000;
			r.pos = spot - 2;
			r.state = r.WANDERING;
			room.withGlobals(() -> GameScene.add(r));
			for (int n = 0; n < 10 / RealTime.DT && r.state != r.HUNTING; n++) server.step();
			if (r.state == r.HUNTING) saw++;
			room.withGlobals(() -> Actor.remove(r));
			room.level().mobs.remove(r);
		}
		check.check("an invisible hero does not hide the friend behind them", saw > 0, saw + " of 6 saw the friend");
	}

	/** The mage goes back to a beacon that a friend stands on. */
	private void beacon() {
		calm();
		second.pos = spot + 3;
		talent(second, Talent.TELEFRAG, 4);
		int at = first.pos;
		List<Window> asked = new ArrayList<>();
		Stage.Asker was = Stage.asker;
		Stage.asker = new Stage.Asker() {
			@Override public void cell(CellSelector.Listener l) {}
			@Override public void item(WndBag.ItemSelector s) {}
			@Override public void window(Window w) { asked.add(w); }
		};
		String broke = "";
		try {
			talent(second, Talent.REMOTE_BEACON, 4);
			room.withHero(second, () -> {
				Dungeon.observe();
				use(new WarpBeacon(), armor(second), second, at);
				use(new WarpBeacon(), armor(second), second, at);
				press(asked.get(0));
			});
		} catch (RuntimeException e) {
			broke = " " + e;
		} finally {
			Stage.asker = was;
		}
		check.check("Warp Beacon brings the mage back, and pushes a friend aside unhurt", second.pos == at && first.pos != at && first.HP == 1000, second.pos + " for " + at + ", friend " + first.HP + broke);
	}

	/** Whatever walks unseen in the imp's vault leaves a shadow in the game, which no host can draw. */
	private void shadows() {
		calm();
		String broke = "";
		int walked = 0;
		try {
			for (Class<? extends com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite> look : List.of(com.shatteredpixel.shatteredpixeldungeon.sprites.SkeletonSprite.Vault.class,
					com.shatteredpixel.shatteredpixeldungeon.sprites.SkeletonSprite.class, com.shatteredpixel.shatteredpixeldungeon.sprites.GhoulSprite.class)) {
				Rat r = rat(spot - 2);
				r.spriteClass = look;
				room.withHero(first, () -> {
					r.activateSteathGameplayBehaviour();
					boolean[] sees = Dungeon.level.heroFOV;
					Dungeon.level.heroFOV = new boolean[sees.length]; // out of sight
					try {
						for (int i = 0; i < 4; i++) r.move(r.pos == spot - 2 ? spot - 3 : spot - 2, true);
					} finally {
						Dungeon.level.heroFOV = sees;
					}
				});
				if (!r.sprite.visible) walked++;
			}
		} catch (RuntimeException e) {
			broke = e.toString();
		}
		calm();
		check.check("a vault's enemies walk out of sight without a picture of them", broke.isEmpty() && walked == 3, walked + " " + broke);
	}

	/** The abilities that work differently here are described as they are, and every changed text is one the game has. */
	private void words() {
		List<String> wrong = new ArrayList<>();
		for (String name : Words.names()) {
			if (name.startsWith("{")) continue;
			String said = com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(name.replace("@together", ""));
			if (said.equals(com.shatteredpixel.shatteredpixeldungeon.messages.Messages.NO_TEXT_FOUND) || said.contains("{") || said.startsWith("+")) wrong.add(name);
		}
		String[] said = new String[2];
		room.withHero(first, () -> {
			said[0] = new com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge().desc();
			said[1] = new SmokeBomb().desc() + new Dagger().abilityInfo() + Flash.INSTANCE.desc();
		});
		check.check("changed abilities say how they work", wrong.isEmpty() && said[0].contains("one on one") && !said[0].contains("frozen in time") && said[1].split("Use it again to unfreeze time", -1).length == 4, wrong + " " + said[0] + said[1]);
	}

	/** Smoke Bomb and Sneak stop time until a place is picked, the one anywhere in sight and the other as far as the weapon goes. Feint takes the next tile. */
	private void places() {
		calm();
		var was = StepAim.host;
		Stage.Asker before = Stage.asker;
		CellSelector.Listener[] asked = new CellSelector.Listener[1];
		boolean[] stops = new boolean[1];
		Stage.asker = new Stage.Asker() {
			@Override public void cell(CellSelector.Listener l) {
				asked[0] = l;
				stops[0] = StepAim.stops(l);
			}
			@Override public void item(WndBag.ItemSelector s) {}
			@Override public void window(Window w) {}
		};
		StepAim.host = h -> h == first && stops[0];
		try {
			Buff.affect(second, Barrier.class).setShield(50);
			int[] to = {-1};
			room.withHero(first, () -> {
				boolean[] way = new boolean[room.level().length()];
				for (int c = 0; c < way.length; c++) way[c] = room.level().passable[c] || room.level().avoid[c];
				Dungeon.observe();
				PathFinder.buildDistanceMap(first.pos, way);
				int most = 1;
				for (int c = 0; c < way.length; c++) if (room.level().heroFOV[c] && clear(c) && c != second.pos && PathFinder.distance[c] <= 6 && PathFinder.distance[c] > most) {
					most = PathFinder.distance[c];
					to[0] = c;
				}
				ClassArmor armor = armor(first);
				armor.charge = 100;
				new SmokeBomb().use(armor, first);
			});
			int at = first.pos;
			boolean stopped = stops[0];
			int steps = StepAim.code(); // 6 steps, and the place where the hero stands will do
			// With no enemy about the friend's time goes on. With one in sight of both it stands still for all three, and not for a friend who sees none.
			Buff.affect(first, Barrier.class).setShield(50);
			float shield = second.shielding(), mine = first.shielding();
			for (int i = 0; i < 200; i++) server.step();
			boolean free = second.shielding() < shield && first.shielding() == mine;
			shield = second.shielding();
			Rat seen = rat(spot - 2);
			Buff.affect(seen, Barrier.class).setShield(50);
			for (int i = 0; i < 5; i++) server.step(); // until both have looked
			shield = second.shielding();
			int its = seen.shielding();
			for (int i = 0; i < 200; i++) server.step();
			boolean still = free && second.shielding() == shield && seen.shielding() == its && first.shielding() == mine;
			int apart = -1;
			for (int c = 0; c < room.level().length(); c++) if (clear(c) && !first.fieldOfView[c] && (apart < 0 || room.level().distance(c, seen.pos) > room.level().distance(apart, seen.pos))) apart = c;
			second.pos = apart;
			room.withHero(second, Dungeon::observe);
			server.step();
			shield = second.shielding();
			for (int i = 0; i < 200; i++) server.step();
			boolean other = second.shielding() < shield && seen.shielding() == its;
			check.check("only enemies in sight, and friends who see them, wait while a place is picked", still && other, free + " " + still + " " + other + ", friend at " + apart + " from " + first.pos);
			room.withGlobals(() -> {
				Actor.remove(seen);
				room.level().mobs.remove(seen);
			});
			second.pos = spot + 1;
			shield = second.shielding();
			stops[0] = false;
			for (int i = 0; i < 200; i++) server.step();
			boolean on = second.shielding() < shield;
			room.withHero(first, () -> {
				Dungeon.observe();
				asked[0].onSelect(to[0]);
			});
			check.check("a Smoke Bomb stops time until a place up to 6 steps away is picked", steps == 113 && stopped && still && on && to[0] >= 0 && first.pos == to[0],
					stopped + " " + still + " " + on + ", from " + at + " to " + to[0] + ": " + first.pos);

			calm();
			first.heroClass = HeroClass.DUELIST;
			AssassinsBlade blade = new AssassinsBlade();
			first.STR = 30;
			first.belongings.weapon = blade;
			blade.activate(first);
			asked[0] = null;
			room.withHero(first, () -> {
				Buff.affect(first, MeleeWeapon.Charger.class).charges = 5;
				blade.execute(first, "ABILITY");
			});
			boolean sneaks = stops[0];
			stops[0] = false;
			int three = spot - 3, from = first.pos;
			room.withHero(first, () -> {
				Dungeon.observe();
				asked[0].onSelect(three);
			});
			check.check("a Sneak stops time as well, and goes as far as the weapon says", sneaks && StepAim.steps(blade) == 3 && StepAim.steps(new Dirk()) == 4 && StepAim.steps(new Dagger()) == 5 && first.pos == three,
					sneaks + ", from " + from + " to " + three + ": " + first.pos);

			calm();
			asked[0] = null;
			room.withHero(first, () -> new Feint().use(armor(first), first));
			check.check("a Feint waits for the next step and does not stop time", asked[0] != null && StepAim.wants(asked[0]) && !stops[0] && StepAim.code() == StepAim.BESIDE, asked[0] + " " + stops[0]);

			calm();
			asked[0] = null;
			second.talents.get(3).put(Talent.FLASH, 2);
			Buff.affect(second, AscendedForm.AscendBuff.class).reset();
			int[] code = {0};
			room.withHero(second, () -> {
				Flash.INSTANCE.onCast(second.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome.class), second);
				code[0] = StepAim.code();
			});
			check.check("a Flash stops time and goes 4 tiles with two points", asked[0] != null && stops[0] && code[0] == 1004, stops[0] + " " + code[0]);
			second.talents.get(3).remove(Talent.FLASH);

			calm();
			asked[0] = null;
			first.subClass = HeroSubClass.MONK;
			room.withHero(first, () -> {
				Buff.affect(first, MonkEnergy.class).energy = 5;
				StepAim.ask(null, 1, false); // anything else before
				Window w = new WndMonkAbilities(first.buff(MonkEnergy.class));
				press(w, "Dash");
				code[0] = StepAim.code();
			});
			check.check("a Dash stops time as well, for a straight way of 4 tiles", asked[0] != null && stops[0] && code[0] == 2004, asked[0] + " " + code[0]);

			List<String> got = new ArrayList<>();
			SlotPick pick = new SlotPick() {
				@Override public String textPrompt() { return "Pick"; }
				@Override public void onSelect(com.shatteredpixel.shatteredpixeldungeon.items.Item item) {}
				@Override public void ability(AbilitySlot what) { got.add(what.whole() ? "all" : what.name()); }
			};
			room.withHero(first, () -> {
				first.buff(MonkEnergy.class).energy = 0; // whatever there is energy for
				press(new WndAbilityPick(pick, AbilitySlot.parts(first)), "Flurry");
				press(new WndAbilityPick(pick, AbilitySlot.parts(first)), "The Whole List");
				first.subClass = HeroSubClass.GLADIATOR;
				press(new WndAbilityPick(pick, AbilitySlot.parts(first)), "Slam");
			});
			check.check("the lists of abilities are there to pick one for a slot", got.size() == 3 && got.get(0).startsWith("Flurry") && got.get(1).equals("all") && got.get(2).startsWith("Slam"), got.toString());
			first.subClass = HeroSubClass.NONE;
		} finally {
			first.heroClass = HeroClass.WARRIOR;
			first.belongings.weapon = null;
			Stage.asker = before;
			StepAim.host = was;
		}
	}
}
