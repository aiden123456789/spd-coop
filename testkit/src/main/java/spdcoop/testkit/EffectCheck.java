package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Levitation;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import spdcoop.realtime.RealTime;

/** The turns an effect says it has left: whole ones, one less each turn, and gone when there are none. */
final class EffectCheck {
	interface Report { void check(String name, boolean ok, String detail); }
	/** A fresh floor with one hero on it. */
	interface Floors { Hero open(int depth); }

	private static final int TURNS = 8;
	private static final List<Class<? extends FlavourBuff>> KINDS = List.of(Paralysis.class, Frost.class, Bless.class, Blindness.class, Cripple.class,
			Haste.class, Invisibility.class, Levitation.class, MindVision.class, Recharging.class, Roots.class, Slow.class, Vertigo.class, Vulnerable.class, Weakness.class);

	private EffectCheck() {}

	static void run(Report r, Floors floors) {
		List<String> wrong = new ArrayList<>();
		for (Class<? extends FlavourBuff> kind : KINDS) {
			Hero h = open(floors);
			// Effects begin at any moment, not on the turn.
			for (int i = 0; i < 17; i++) RealTime.tick();
			count(h, Buff.affect(h, kind, TURNS), wrong);
		}
		Hero h = open(floors);
		Poison p = Buff.affect(h, Poison.class);
		p.set(TURNS - 0.4f);
		if (!p.iconTextDisplay().equals("" + TURNS)) wrong.add("Poison begins with " + p.iconTextDisplay());
		if (p.desc().matches("(?s).*\\d[.,]\\d.*")) wrong.add("Poison: " + p.desc());
		RealTime.start(false);
		r.check("effects count whole turns down to one, and then they are gone", wrong.isEmpty(), wrong.isEmpty() ? KINDS.size() + 1 + " kinds" : wrong.toString());
	}

	private static Hero open(Floors floors) {
		Hero h = floors.open(3);
		h.HP = h.HT = 100_000;
		for (Mob m : new ArrayList<>(Dungeon.level.mobs)) Actor.remove(m);
		Dungeon.level.mobs.clear();
		RealTime.start(true);
		return h;
	}

	private static void count(Hero h, FlavourBuff b, List<String> wrong) {
		List<Integer> said = new ArrayList<>();
		float from = RealTime.world();
		for (int i = 0; i < 40 * 2 * TURNS && h.buffs().contains(b); i++) {
			int now = Integer.parseInt(b.iconTextDisplay());
			if (said.isEmpty() || said.get(said.size() - 1) != now) said.add(now);
			if (b.desc().matches("(?s).*\\d[.,]\\d.*")) {
				wrong.add(b.getClass().getSimpleName() + ": " + b.desc());
				return;
			}
			RealTime.tick();
		}
		float took = RealTime.world() - from;
		List<Integer> right = IntStream.rangeClosed(1, TURNS).map(i -> TURNS + 1 - i).boxed().toList();
		if (!said.equals(right) || Math.abs(took - TURNS) > 0.3f) wrong.add(b.getClass().getSimpleName() + " " + said + " in " + took + " turns");
	}
}
