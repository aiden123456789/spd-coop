package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Flail;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.audio.Sample;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A spinning flail goes faster every turn, up to three times, and stays so until she hits somebody or puts it away. Its number is how far it is. */
@Mixin(Flail.SpinAbilityTracker.class)
abstract class FlailSpinMixin extends FlavourBuff {
	@Shadow public int spins;

	@Override
	public boolean act() {
		if (!(target instanceof Hero h) || !(h.belongings.weapon instanceof Flail || h.belongings.secondWep instanceof Flail)) {
			detach();
			return true;
		}
		if (spins < 3) {
			spins++;
			Sample.INSTANCE.play(Assets.Sounds.CHAINS, 1, 1, 0.9f + 0.1f * spins);
			BuffIndicator.refreshHero();
		}
		spend(TICK);
		return true;
	}

	@Override public String iconTextDisplay() { return Integer.toString(spins); }

	@Inject(method = "iconFadePercent", at = @At("HEAD"), cancellable = true)
	private void spdcoop$far(CallbackInfoReturnable<Float> cir) { cir.setReturnValue(Math.max(0, (3 - spins) / 3f)); }

	@Inject(method = "desc", at = @At("HEAD"), cancellable = true)
	private void spdcoop$words(CallbackInfoReturnable<String> cir) {
		cir.setReturnValue("The Duelist is spinning her flail, building damage for her next regular attack with it. It gets stronger by itself each turn, up to three spins, and then stays at full power until she attacks or puts it away. The flail is also guaranteed to hit while spinning.\n\nCurrent spins: " + spins + " of 3.");
	}
}
