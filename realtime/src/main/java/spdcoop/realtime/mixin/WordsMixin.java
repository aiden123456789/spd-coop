package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.realtime.Words;

/** Abilities that work differently here are described as they are. Other languages keep the game's words. */
@Mixin(Messages.class)
abstract class WordsMixin {
	@Inject(method = "getFromBundle", at = @At("RETURN"), cancellable = true)
	private static void spdcoop$words(String key, CallbackInfoReturnable<String> cir) {
		String text = cir.getReturnValue();
		if (text == null || Messages.lang() != Languages.ENGLISH) return;
		String ours = Words.of(key, text);
		if (ours != text) cir.setReturnValue(ours);
	}
}
