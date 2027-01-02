package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.watabou.utils.Bundle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.Readied;
import spdcoop.realtime.RealTime;

/** What is held ready is gone after loading a save, so the charge that it cost comes back. */
@Mixin(MeleeWeapon.Charger.class)
abstract class ChargeOwedMixin extends Buff {
	@Unique private static final String OWED = "spdcoop_owed";
	@Shadow public int charges;
	@Shadow public float partialCharge;
	@Shadow public abstract int chargeCap();

	@Inject(method = "storeInBundle", at = @At("TAIL"))
	private void spdcoop$store(Bundle bundle, CallbackInfo ci) {
		float owed = target instanceof Hero h ? Readied.owed(h) : 0;
		if (owed > 0 && charges < chargeCap()) bundle.put(OWED, owed);
	}

	@Inject(method = "restoreFromBundle", at = @At("TAIL"))
	private void spdcoop$restore(Bundle bundle, CallbackInfo ci) {
		if (RealTime.replica != null || !bundle.contains(OWED)) return; // a window is only told how things are
		partialCharge += bundle.getFloat(OWED);
		for (; partialCharge >= 1; partialCharge--) charges++;
	}
}
