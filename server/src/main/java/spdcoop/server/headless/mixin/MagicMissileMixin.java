package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.watabou.noosa.Group;
import com.watabou.noosa.Visual;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.server.headless.Stage;

/** A bolt lands the moment it is fired. The rules wait for it, and it would never fly with no window. */
@Mixin(MagicMissile.class)
abstract class MagicMissileMixin {
	@Inject(method = "boltFromChar", at = @At("HEAD"))
	private static void spdcoop$bolt(Group group, int type, Visual sprite, int to, Callback callback, CallbackInfoReturnable<MagicMissile> cir) {
		Stage.bolt(type, sprite, to);
	}

	/** @author spd-coop @reason every other form ends up here */
	@Overwrite
	public void reset(int type, PointF from, PointF to, Callback callback) {
		Stage.missile(type, from, to);
		if (callback != null) callback.call();
	}
}
