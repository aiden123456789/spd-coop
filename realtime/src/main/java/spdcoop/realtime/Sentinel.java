package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VaultLaser;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VaultSentry;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SentryRoom;

/** A sentry that guards a room with a chest. */
public interface Sentinel {
	/** Whether this hero is in its room, wherever they stand there. */
	boolean spdcoop$guards(Hero h);

	/** Nothing can hurt these, so they have no health to show. */
	static boolean unbreakable(Char c) { return c instanceof SentryRoom.Sentry || c instanceof VaultSentry || c instanceof VaultLaser; }
}
