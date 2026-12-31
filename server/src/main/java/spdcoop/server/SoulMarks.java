package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import spdcoop.api.Players;
import spdcoop.realtime.Owners;

/** What a warlock's soul mark does when somebody else strikes the enemy. */
public final class SoulMarks {
	private SoulMarks() {}

	/** What a blow against a soul mark gives the warlock. False if the rules see to it: there is no mark, or it is this hero's own. */
	public static boolean struck(Mob marked, Buff mark, Char by, int damage) {
		int id = Owners.id(mark);
		if (id == 0 || id == Dungeon.hero.id()) return false;
		Hero warlock = Owners.of(mark);
		if (warlock == null || !warlock.isAlive()) return true; // they have left, and it is still not somebody else's
		// Nobody but the warlock strikes here, so it is what Soul Siphon gives for an ally's blow.
		int taken = Math.round(Math.min(damage, marked.HP + marked.shielding()) * 0.4f * warlock.pointsInTalent(Talent.SOUL_SIPHON) / 3f);
		if (taken > 0) Players.as.accept(warlock, () -> {
			Buff.affect(warlock, Hunger.class).affectHunger(taken * warlock.pointsInTalent(Talent.SOUL_EATER) / 3f);
			if (warlock.HP >= warlock.HT) return;
			int heal = (int) Math.ceil(taken * 0.4f);
			warlock.HP = Math.min(warlock.HT, warlock.HP + heal);
			warlock.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(heal), FloatingText.HEALING);
		});
		return true;
	}
}
