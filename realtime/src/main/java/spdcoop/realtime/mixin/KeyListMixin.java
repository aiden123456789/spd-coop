package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.realtime.Heal;
import spdcoop.realtime.Ranged;

/** The name of our actions in the game's list of keys, which looks it up in the game's own texts. */
@Mixin(Messages.class)
abstract class KeyListMixin {
	@Inject(method = "get(Ljava/lang/Class;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$name(Class<?> c, String key, Object[] args, CallbackInfoReturnable<String> cir) {
		if (Heal.ACTION.name().equals(key)) cir.setReturnValue("Use a healing item");
		if (Ranged.ACTION.name().equals(key)) cir.setReturnValue("Throw or shoot");
	}
}
