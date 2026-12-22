package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.watabou.utils.Callback;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import spdcoop.realtime.Shots;

/** Arrows and anything thrown. */
@Mixin(MissileSprite.class)
abstract class MissileSpriteMixin {
	@ModifyVariable(method = "reset(Lcom/watabou/utils/PointF;Lcom/watabou/utils/PointF;Lcom/shatteredpixel/shatteredpixeldungeon/items/Item;Lcom/watabou/utils/Callback;)V", at = @At("HEAD"), argsOnly = true)
	private Callback spdcoop$launch(Callback landed) { return Shots.launched(landed); }
}
