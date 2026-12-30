package spdcoop.shopkeeper;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.Chains;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import java.util.List;
import spdcoop.api.Players;

/**
 * The prison guard's chain in a shopkeeper's hands: it pulls a hero right beside him and cripples them for as long as the guard's
 * does. By the rules the hero is there at once, so nothing can come in between. It is seen as with a guard: the chain flies out,
 * and once it has them they are dragged over the floor.
 */
final class Hook {
	/** As long as a guard's. */
	private static final float CRIPPLED = 4f;

	private Hook() {}

	/** Pulls everyone he could hit with a spell and who is not beside him, the nearest first. */
	static void pullAll(Char by) {
		boolean[] sees = new boolean[Dungeon.level.length()];
		Dungeon.level.updateFieldOfView(by, sees);
		List<Hero> caught = Players.here.get().stream().filter(h -> h.isAlive() && h.invisible <= 0 && sees[h.pos] && inReach(by, h))
				.sorted((a, b) -> Float.compare(Dungeon.level.trueDistance(by.pos, a.pos), Dungeon.level.trueDistance(by.pos, b.pos))).toList();
		for (Hero h : caught) pull(by, h);
	}

	/** A friend in between is no cover: they are pulled away first. */
	private static boolean inReach(Char by, Hero h) {
		return new Ballistica(by.pos, h.pos, Ballistica.STOP_TARGET | Ballistica.STOP_SOLID).collisionPos == h.pos;
	}

	static void pull(Char by, Hero h) {
		if (Dungeon.level.adjacent(by.pos, h.pos)) return;
		int to = -1, from = h.pos;
		for (int o : PathFinder.NEIGHBOURS8) {
			int cell = by.pos + o;
			if (!Dungeon.level.insideMap(cell) || !Dungeon.level.passable[cell] || Dungeon.level.avoid[cell] || Actor.findChar(cell) != null) continue;
			if (to == -1 || Dungeon.level.trueDistance(cell, from) < Dungeon.level.trueDistance(to, from)) to = cell;
		}
		if (to == -1) return;
		int cell = to;
		Players.as.accept(h, () -> {
			Sample.INSTANCE.play(Assets.Sounds.CHAINS);
			boolean seen = by.sprite != null && by.sprite.parent != null && h.sprite != null;
			PointF hand = seen ? by.sprite.center() : null, end = seen ? h.sprite.destinationCenter() : null;
			if (seen) h.sprite.interruptMotion();
			h.curAction = null; // or they would walk back to where they were going
			h.interrupt();
			h.pos = cell;
			if (seen) by.sprite.parent.add(new Chains(hand, end, Effects.Type.CHAIN, () -> {
				if (h.pos == cell) Actor.add(new Pushing(h, from, cell)); // else they are on their way already
			}));
			if (Dungeon.level.map[from] == Terrain.OPEN_DOOR) Door.leave(from);
			Dungeon.level.occupyCell(h);
			Buff.prolong(h, Cripple.class, CRIPPLED);
			Dungeon.observe();
		});
	}
}
