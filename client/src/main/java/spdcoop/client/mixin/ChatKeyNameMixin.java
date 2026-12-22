package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.client.ChatKey;

/** The name of our action in the game's list of keys, which looks it up in the game's own texts. */
@Mixin(Messages.class)
abstract class ChatKeyNameMixin {
	@Inject(method = "get(Ljava/lang/Class;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$chatName(Class<?> c, String key, Object[] args, CallbackInfoReturnable<String> cir) {
		if (ChatKey.ACTION.name().equals(key)) cir.setReturnValue("Write to the others");
	}
}
