package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.tweeners.Tweener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.RealTime;

/** The walking animation ends with the step, not with the turn it takes. */
@Mixin(CharSprite.class)
abstract class CharSpriteMixin {
	@Shadow public Char ch;
	@Shadow public volatile boolean isMoving;
	@Shadow public abstract void idle();

	@Inject(method = "onComplete(Lcom/watabou/noosa/tweeners/Tweener;)V", at = @At("TAIL"))
	private void spdcoop$stand(Tweener done, CallbackInfo ci) {
		if (!isMoving && ch != null && ch.isAlive() && !ch.flying && ((CharSprite) (Object) this).looping() && RealTime.standsStill(ch)) idle();
	}
}
