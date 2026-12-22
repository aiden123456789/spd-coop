package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.watabou.utils.Callback;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import spdcoop.realtime.Shots;

/** Wands and spells. */
@Mixin(MagicMissile.class)
abstract class MagicMissileMixin {
	@ModifyVariable(method = "reset(ILcom/watabou/utils/PointF;Lcom/watabou/utils/PointF;Lcom/watabou/utils/Callback;)V", at = @At("HEAD"), argsOnly = true)
	private Callback spdcoop$launch(Callback landed) { return Shots.launched(landed); }
}
