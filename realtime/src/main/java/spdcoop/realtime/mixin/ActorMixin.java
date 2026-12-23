package spdcoop.realtime.mixin;

import spdcoop.realtime.RtHero;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import org.spongepowered.asm.mixin.Final;
import java.util.HashSet;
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

	@Shadow @Final private static HashSet<Char> chars;

	/** Who is away from the keyboard is in nobody's way, and nobody's target. */
	@Inject(method = "findChar", at = @At("RETURN"), cancellable = true)
	private static void spdcoop$overlook(int pos, CallbackInfoReturnable<Char> cir) {
		if (!spdcoop$away(cir.getReturnValue())) return;
		for (Char c : chars) {
			if (c.pos != pos || spdcoop$away(c)) continue;
			cir.setReturnValue(c);
			return;
		}
		cir.setReturnValue(null);
	}

	/** The game hands out a copy, so taking somebody out of it does no harm. */
	@Inject(method = "chars", at = @At("RETURN"))
	private static void spdcoop$leaveOut(CallbackInfoReturnable<HashSet<Char>> cir) { cir.getReturnValue().removeIf(ActorMixin::spdcoop$away); }

	@Unique
	private static boolean spdcoop$away(Char c) { return c instanceof RtHero h && h.spdcoop$afk(); }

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
