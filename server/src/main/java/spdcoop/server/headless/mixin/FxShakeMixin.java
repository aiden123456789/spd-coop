package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import spdcoop.server.Fx;
import spdcoop.server.headless.Stage;

/** The players' windows show it. See {@link spdcoop.server.Fx}. */
@Mixin(PixelScene.class)
abstract class FxShakeMixin {
	/** @author spd-coop @reason the players' windows shake */
	@Overwrite public static void shake(float strength, float seconds) { Stage.fx(Fx.SHAKE, Float.floatToIntBits(strength), Float.floatToIntBits(seconds), Stage.forAll()); }
}
