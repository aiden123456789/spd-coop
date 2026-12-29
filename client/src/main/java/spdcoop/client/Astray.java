package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.utils.PointF;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * Finds creatures that stand still on the screen in another cell than the one they are in, and puts them where they
 * belong. Several animations can move a creature at once, a push and a teleport for example, and the one that ends last
 * decides where it stays. A creature that is on its way somewhere is left alone.
 */
final class Astray {
	/** Seconds a creature has to stand in the wrong place. */
	static final float PATIENCE = 0.4f;
	/** How far off, in pixels, is another cell, and how far is not standing still. */
	private static final float OFF = DungeonTilemap.SIZE / 2f, STILL = 1;

	private record Spot(float x, float y, float since) {}

	private final Map<Char, Spot> spots = new HashMap<>();

	void clear() { spots.clear(); }

	void check(Collection<Char> all, float now) {
		spots.keySet().retainAll(all);
		for (Char c : all) {
			if (c.sprite == null || c.sprite.parent == null || !c.isAlive()) {
				spots.remove(c);
				continue;
			}
			PointF home = c.sprite.worldToCamera(c.pos);
			float x = c.sprite.x, y = c.sprite.y;
			if (Math.abs(x - home.x) < OFF && Math.abs(y - home.y) < OFF) {
				spots.remove(c);
				continue;
			}
			Spot was = spots.get(c);
			if (was == null || Math.abs(x - was.x) > STILL || Math.abs(y - was.y) > STILL) {
				spots.put(c, new Spot(x, y, now));
			} else if (now - was.since >= PATIENCE) {
				c.sprite.interruptMotion();
				c.sprite.place(c.pos);
				spots.remove(c);
			}
		}
	}
}
