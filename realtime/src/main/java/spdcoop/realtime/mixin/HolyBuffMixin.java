package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWard;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWeapon;
import com.watabou.utils.Bundle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.realtime.HolyShare;

/** A cleric's holy weapon and holy ward can be on others too. */
@Mixin({HolyWeapon.HolyWepBuff.class, HolyWard.HolyArmBuff.class})
abstract class HolyBuffMixin extends FlavourBuff implements HolyShare.Lent {
	@Unique private boolean spdcoop$lent, spdcoop$strong;

	@Override public boolean spdcoop$lent() { return spdcoop$lent; }
	@Override public boolean spdcoop$strong() { return spdcoop$strong; }
	@Override public void spdcoop$lend(boolean lent, boolean strong) {
		spdcoop$lent = lent;
		spdcoop$strong = strong;
	}
	@Override public void spdcoop$left(float turns) { spendConstant(turns - cooldown()); }

	@Override
	public void storeInBundle(Bundle b) {
		super.storeInBundle(b);
		b.put("spdcoop_lent", spdcoop$lent);
		b.put("spdcoop_strong", spdcoop$strong);
	}

	@Override
	public void restoreFromBundle(Bundle b) {
		super.restoreFromBundle(b);
		spdcoop$lent = b.getBoolean("spdcoop_lent");
		spdcoop$strong = b.getBoolean("spdcoop_strong");
	}

	@Inject(method = "desc", at = @At("HEAD"), cancellable = true)
	private void spdcoop$lentWords(CallbackInfoReturnable<String> cir) {
		if (!spdcoop$lent) return;
		String what = (Object) this instanceof HolyWeapon.HolyWepBuff
				? "A cleric nearby shares their holy weapon with you: your weapon deals an extra " + (spdcoop$strong ? 6 : 2) + " magical damage on each attack, and keeps its own enchantment."
				: "A cleric nearby shares their holy ward with you: your armor blocks an extra " + (spdcoop$strong ? "3 points" : "1 point") + " of damage, and keeps its own glyph.";
		cir.setReturnValue(what + "\n\nIt lasts as long as theirs does, while you are within " + HolyShare.REACH + " tiles of them.\n\nTurns Remaining: " + dispTurns() + ".");
	}
}
