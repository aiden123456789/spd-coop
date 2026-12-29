package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.realtime.Acts;
import spdcoop.realtime.Combat;
import spdcoop.realtime.Hits;
import spdcoop.realtime.Pace;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.RtActor;
import spdcoop.realtime.RtChar;
import spdcoop.realtime.RtMob;
import spdcoop.realtime.SoundCue;

@Mixin(Char.class)
public abstract class CharMixin implements RtChar {
	@Shadow protected abstract void spend(float time);
	@Shadow public abstract float speed();

	@Override public void spdcoop$spend(float t) { spend(t); }

	/**
	 * Joining the queue adds the clock to an effect's own time, so one that is put back must not keep
	 * its old time: it would sleep for as long again as the floor has run. Solo play resets the clock
	 * when a hero dies, which hides this; see {@link ActorMixin#spdcoop$keepTime}.
	 */
	@Inject(method = "remove(Lcom/shatteredpixel/shatteredpixeldungeon/actors/buffs/Buff;)Z", at = @At("RETURN"))
	private void spdcoop$offTheClock(Buff buff, CallbackInfoReturnable<Boolean> cir) {
		if (buff != null && RealTime.inRoom()) ((RtActor) buff).spdcoop$rtTime(0); // the game also removes effects that are not there
	}

	/** The number that rises from whoever is hurt also goes to the turn it was dealt in. */
	@Redirect(method = "damage", at = @At(value = "INVOKE", ordinal = 1, target = "Lcom/shatteredpixel/shatteredpixeldungeon/sprites/CharSprite;showStatusWithIcon(ILjava/lang/String;I[Ljava/lang/Object;)V"))
	private void spdcoop$dealt(CharSprite sprite, int color, String damage, int icon, Object[] args, int dmg, Object src) {
		sprite.showStatusWithIcon(color, damage, icon, args);
		Hits.dealt((Char) (Object) this, src, Integer.parseInt(damage), icon);
	}

	@Inject(method = "attack(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;FFF)Z", at = @At("HEAD"))
	private void spdcoop$strikes(Char enemy, float multiplier, float bonus, float accuracy, CallbackInfoReturnable<Boolean> cir) {
		if (enemy == null) return;
		Acts.strikes((Char) (Object) this);
		SoundCue.strikes((Char) (Object) this);
	}

	/** One strike uses up the chance to surprise. */
	@Inject(method = "attack(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;FFF)Z", at = @At("RETURN"))
	private void spdcoop$struck(Char enemy, float multiplier, float bonus, float accuracy, CallbackInfoReturnable<Boolean> cir) {
		if (enemy != null) Acts.struck((Char) (Object) this, enemy, cir.getReturnValueZ());
		if (RealTime.active() && (Object) this instanceof Hero h && enemy instanceof RtMob m) {
			m.spdcoop$ambush(h.id()).strike();
			Combat.provoked((Mob) enemy);
		}
	}

	/**
	 * Every enemy step spends one turn just before its sprite moves. Give back all but the
	 * creature's step time (see {@link Pace}), and treat the step as breaking contact.
	 */
	@Inject(method = "moveSprite", at = @At("HEAD"))
	private void spdcoop$enemyStep(int from, int to, CallbackInfoReturnable<Boolean> cir) {
		if (!RealTime.active() || from == to || !((Object) this instanceof Mob) || RealTime.acting() != (Object) this) return;
		spend(-(1f - Pace.mobStep((Mob) (Object) this)) / speed());
		((RtMob) (Object) this).spdcoop$gate().disengage();
		Acts.stepped((Char) (Object) this);
		((RtMob) (Object) this).spdcoop$stepped(from, RealTime.real());
	}
}
