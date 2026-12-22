package spdcoop.controller.mixin;

import com.badlogic.gdx.Input;
import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.watabou.input.GameAction;
import java.util.LinkedHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The original has wheels for the quickslots and the bags, but gives them no key: T and G open them. */
@Mixin(SPDAction.class)
abstract class WheelKeysMixin {
	@Inject(method = "getDefaults", at = @At("RETURN"))
	private static void spdcoop$wheels(CallbackInfoReturnable<LinkedHashMap<Integer, GameAction>> cir) {
		cir.getReturnValue().putIfAbsent(Input.Keys.T, SPDAction.QUICKSLOT_SELECTOR);
		cir.getReturnValue().putIfAbsent(Input.Keys.G, SPDAction.INVENTORY_SELECTOR);
	}
}
