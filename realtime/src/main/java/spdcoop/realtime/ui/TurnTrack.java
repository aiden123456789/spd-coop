package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.watabou.noosa.Gizmo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import spdcoop.realtime.Pace;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.RtHero;
import spdcoop.realtime.RtMob;
import spdcoop.realtime.logic.TurnLog;
import spdcoop.realtime.logic.TurnMeter;

/** Keeps track of who takes which turn in a fight, for the list of moves. It shows nothing itself. */
public final class TurnTrack extends Gizmo {
	/** The turns of everyone on the floor, on {@link RealTime#shownTime}. A host's window adds them as it is told. */
	public static final TurnLog LOG = new TurnLog();

	/** Most of them that the list tells of. */
	private static final int MOST = 6;

	public TurnTrack() { LOG.clear(); }

	@Override
	public void update() {
		if (RealTime.replica != null) return;
		RealTime.takeHits(); // only a host tells others of these
		if (RealTime.showsFight()) watch();
	}

	/** With the rules running in this window, everyone's turns can be looked up. */
	private static void watch() {
		if (RealTime.frozen()) return;
		float now = RealTime.shownTime(), second = RealTime.turnSeconds();
		TurnMeter hero = ((RtHero) Dungeon.hero).spdcoop$turn();
		LOG.add(Dungeon.hero.id(), hero.from(), hero.until());
		for (Mob m : Dungeon.level.mobs) {
			TurnMeter t = ((RtMob) m).spdcoop$turn();
			if (t.until() > RealTime.world() && Pace.byTurns(m))
				LOG.add(m.id(), now + (t.from() - RealTime.world()) * second, now + (t.until() - RealTime.world()) * second);
		}
	}

	/** The other players on this floor. The game makes a new list of everyone for whoever asks, so nobody asks when playing alone. */
	static List<Hero> friends() {
		if (RealTime.replica == null) return List.of();
		List<Hero> out = new ArrayList<>();
		for (Char c : Actor.chars()) if (c instanceof Hero h && h != Dungeon.hero) out.add(h);
		return out;
	}

	/** Only who the player can see, apart from friends: this must not tell of enemies round the corner. */
	static List<Char> fighters() {
		float now = RealTime.shownTime();
		List<Char> out = new ArrayList<>(), foes = new ArrayList<>();
		out.add(Dungeon.hero);
		for (Hero h : friends()) if (h.isAlive() && (LOG.fights(h.id(), now) || Dungeon.level.heroFOV[h.pos])) out.add(h);
		for (Mob m : Dungeon.level.mobs)
			if (m.isAlive() && m.alignment == Char.Alignment.ENEMY && m.invisible <= 0 && Dungeon.level.heroFOV[m.pos] && LOG.fights(m.id(), now)) foes.add(m);
		foes.sort(Comparator.comparingInt((Char c) -> Dungeon.level.distance(c.pos, Dungeon.hero.pos)).thenComparingInt(Actor::id));
		foes = new ArrayList<>(foes.subList(0, Math.min(foes.size(), Math.max(1, MOST - out.size()))));
		foes.sort(Comparator.comparingInt(Actor::id)); // they do not trade places as they move about
		out.addAll(foes);
		return out.subList(0, Math.min(MOST, out.size()));
	}
}
