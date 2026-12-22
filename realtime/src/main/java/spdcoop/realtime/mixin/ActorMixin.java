package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.RtActor;

@Mixin(Actor.class)
public abstract class ActorMixin implements RtActor {
	@Shadow private float time;
	@Shadow protected abstract boolean act();

	@Unique private boolean spdcoop$parked;
	@Unique private boolean spdcoop$nextCalled;
	@Unique private float spdcoop$parkedAt;

	@Override public float spdcoop$rtTime() { return time; }
	@Override public void spdcoop$rtTime(float t) { time = t; }
	@Override public boolean spdcoop$rtAct() { return act(); }
	@Override public boolean spdcoop$parked() { return spdcoop$parked; }
	@Override public void spdcoop$parked(boolean p) { spdcoop$parked = p; }
	@Override public float spdcoop$parkedAt() { return spdcoop$parkedAt; }
	@Override public void spdcoop$parkedAt(float real) { spdcoop$parkedAt = real; }
	@Override public boolean spdcoop$nextCalled() { return spdcoop$nextCalled; }
	@Override public void spdcoop$nextCalled(boolean c) { spdcoop$nextCalled = c; }

	/**
	 * A dying hero moves every creature's clock back to zero, which is harmless once the game is
	 * over. In a room it is not: the others would owe all the time since the floor began at once.
	 */
	@Inject(method = "fixTime()V", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$keepTime(CallbackInfo ci) {
		if (RealTime.inRoom()) ci.cancel();
	}

	/** The turn (or animation) has ended. */
	@Inject(method = "next", at = @At("HEAD"))
	private void spdcoop$onNext(CallbackInfo ci) {
		spdcoop$nextCalled = true;
		spdcoop$parked = false;
	}

	/**
	 * Some rules (Sentry rooms) wait until the hero's cooldown is at least a turn. An idle hero in
	 * real time is always ready, so report one turn to keep those loops finite.
	 */
	@Inject(method = "cooldown", at = @At("RETURN"), cancellable = true)
	private void spdcoop$heroCooldown(CallbackInfoReturnable<Float> cir) {
		if (RealTime.active() && (Object) this instanceof Hero && cir.getReturnValueF() < 1f) cir.setReturnValue(1f);
	}
}
