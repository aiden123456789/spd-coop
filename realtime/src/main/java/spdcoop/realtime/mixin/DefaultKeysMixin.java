package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.watabou.input.GameAction;
import java.util.LinkedHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.realtime.Heal;
import spdcoop.realtime.Ranged;

/** Healing and the ranged button have keys to begin with. The player can change them with all the others. */
@Mixin(SPDAction.class)
abstract class DefaultKeysMixin {
	@Inject(method = "getDefaults", at = @At("RETURN"))
	private static void spdcoop$heal(CallbackInfoReturnable<LinkedHashMap<Integer, GameAction>> cir) {
		cir.getReturnValue().putIfAbsent(Heal.DEFAULT_KEY, Heal.ACTION);
		cir.getReturnValue().putIfAbsent(Ranged.DEFAULT_KEY, Ranged.ACTION);
	}
}
