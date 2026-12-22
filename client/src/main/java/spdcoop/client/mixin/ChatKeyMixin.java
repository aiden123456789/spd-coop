package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.watabou.input.GameAction;
import java.util.LinkedHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.client.ChatKey;

/** The chat has a key to begin with. The player can change it with all the others. */
@Mixin(SPDAction.class)
abstract class ChatKeyMixin {
	@Inject(method = "getDefaults", at = @At("RETURN"))
	private static void spdcoop$chat(CallbackInfoReturnable<LinkedHashMap<Integer, GameAction>> cir) {
		cir.getReturnValue().putIfAbsent(ChatKey.DEFAULT, ChatKey.ACTION);
	}
}
