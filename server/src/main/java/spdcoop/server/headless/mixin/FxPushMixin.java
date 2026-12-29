package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.watabou.utils.Callback;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.server.Fx;
import spdcoop.server.headless.Stage;

/**
 * A creature is thrown or pulled somewhere. The players' windows show it. See {@link spdcoop.server.Fx}. For a creature that is
 * thrown, the game only moves it when the animation has ended, and there is none here, so that happens at once.
 */
@Mixin(Pushing.class)
abstract class FxPushMixin {
	@Shadow private Char ch;
	@Shadow private Callback callback;
	/** Whose turn it was. */
	@Unique private Hero spdcoop$by;

	@Inject(method = "<init>(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;II)V", at = @At("TAIL"))
	private void spdcoop$tell(Char c, int from, int to, CallbackInfo ci) {
		spdcoop$by = Dungeon.hero;
		Stage.fx(Fx.PUSH, c.id(), from, to);
	}

	@Inject(method = "act", at = @At("HEAD"), cancellable = true)
	private void spdcoop$land(CallbackInfoReturnable<Boolean> cir) {
		Actor.remove((Actor) (Object) this);
		Callback done = callback;
		callback = null;
		if (done != null) Stage.landed(ch, spdcoop$by, done);
		cir.setReturnValue(true);
	}
}
