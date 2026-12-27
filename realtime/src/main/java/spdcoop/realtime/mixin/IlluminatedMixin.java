package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.GuidingLight;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Bundle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.realtime.HolyShare;

/** Remembers which cleric lit this enemy, and how good they were at it. */
@Mixin(GuidingLight.Illuminated.class)
abstract class IlluminatedMixin extends Buff implements HolyShare.Lit {
	@Unique private static final String LIT = "spdcoop_lit";
	/** Who, their level, their points in Searing Light, and 1 for a priest. Null while nobody has lit it, zeroes if that was no cleric. */
	@Unique private int[] spdcoop$lit;

	@Unique private int spdcoop$at(int i) { return spdcoop$lit == null ? 0 : spdcoop$lit[i]; }
	@Override public boolean spdcoop$byCleric() { return spdcoop$at(0) != 0; }
	@Override public boolean spdcoop$byPriest() { return spdcoop$at(3) != 0; }
	@Override public int spdcoop$by() { return spdcoop$at(0); }
	@Override public int spdcoop$level() { return spdcoop$at(1); }
	@Override public int spdcoop$searing() { return spdcoop$at(2); }

	@Override
	public boolean attachTo(Char target) {
		Hero h = Dungeon.hero; // whoever casts
		if (spdcoop$lit == null) spdcoop$lit = h == null || h.heroClass != HeroClass.CLERIC ? new int[4]
				: new int[] {h.id(), h.lvl, h.pointsInTalent(Talent.SEARING_LIGHT), h.subClass == HeroSubClass.PRIEST ? 1 : 0};
		return super.attachTo(target);
	}

	@Override
	public void storeInBundle(Bundle b) {
		super.storeInBundle(b);
		if (spdcoop$lit != null) b.put(LIT, spdcoop$lit);
	}

	@Override
	public void restoreFromBundle(Bundle b) {
		super.restoreFromBundle(b);
		int[] lit = b.contains(LIT) ? b.getIntArray(LIT) : null;
		if (lit != null && lit.length == 4) spdcoop$lit = lit;
	}

	@Inject(method = "desc", at = @At("RETURN"), cancellable = true)
	private void spdcoop$forAll(CallbackInfoReturnable<String> cir) {
		if (!HolyShare.together() || !spdcoop$byCleric() || Dungeon.hero.heroClass == HeroClass.CLERIC) return;
		String more = "The next hero to strike it is sure to hit, unless their weapon is too heavy for them.";
		if (spdcoop$searing() > 0) more += " That blow deals " + (1 + 2 * spdcoop$searing()) + " extra damage.";
		if (spdcoop$byPriest()) more += " Any hero's attack, wand or artifact that uses up the light also deals " + (5 + spdcoop$level()) + " magic damage.";
		cir.setReturnValue(cir.getReturnValue().replace(Messages.get(this, "desc_generic"), more));
	}
}
