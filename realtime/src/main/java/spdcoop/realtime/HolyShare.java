package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.GuidingLight;

/** What a cleric's guiding light does for the heroes around them: an enemy that is lit can be used by everybody. */
public final class HolyShare {
	private HolyShare() {}

	/** What {@code IlluminatedMixin} adds: who lit this enemy, as they were then. */
	public interface Lit {
		boolean spdcoop$byCleric();
		boolean spdcoop$byPriest();
		int spdcoop$by();
		int spdcoop$level();
		/** Points in the talent Searing Light. */
		int spdcoop$searing();
	}

	// ---- guiding light

	/** The light that the attack under way has used up. */
	private static Lit used;

	/** A blow lands on an enemy that is lit, which puts the light out. */
	public static void struck(Char by, GuidingLight.Illuminated light) {
		Char enemy = light.target;
		used = (Lit) light;
		light.detach();
		boolean itself = by != Dungeon.hero && Dungeon.hero.subClass == HeroSubClass.PRIEST; // the rules see to that
		if (used.spdcoop$byPriest() && by.id() != used.spdcoop$by() && !itself) flare(enemy, used);
	}

	/** Points in Searing Light that count for this blow: the attacker's own, or those of the cleric who lit the enemy. */
	public static int searing(int own) { return used == null || !used.spdcoop$byCleric() ? own : Math.max(own, used.spdcoop$searing()); }

	/** Somebody's wand or artifact works on this creature. A priest's own is in the rules already. */
	public static void touched(Char target) {
		if (Dungeon.hero == null || Dungeon.hero.subClass == HeroSubClass.PRIEST) return;
		GuidingLight.Illuminated light = target.buff(GuidingLight.Illuminated.class);
		if (light == null || !((Lit) light).spdcoop$byPriest()) return;
		light.detach();
		flare(target, (Lit) light);
	}

	private static void flare(Char enemy, Lit light) { enemy.damage(5 + light.spdcoop$level(), GuidingLight.INSTANCE); }

	/** Whether several may play here, in the window or on the host. */
	public static boolean together() { return RealTime.replica != null || RealTime.inRoom(); }
}
