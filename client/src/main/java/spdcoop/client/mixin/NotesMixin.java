package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.client.NetGame;
import spdcoop.net.Messages;
import spdcoop.server.CustomNotes;

/** One journal for everybody, so there is room for more notes in it, and one that is thrown away is gone for all. */
@Mixin(Notes.class)
abstract class NotesMixin {
	@Inject(method = "remove(Lcom/shatteredpixel/shatteredpixeldungeon/journal/Notes$CustomRecord;)Z", at = @At("HEAD"))
	private static void spdcoop$gone(Notes.CustomRecord r, CallbackInfoReturnable<Boolean> cir) {
		if (NetGame.active()) NetGame.order(Messages.Order.NOTE, CustomNotes.gone(r));
	}

	@Inject(method = "customRecordLimit", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$room(CallbackInfoReturnable<Integer> cir) { if (NetGame.active()) cir.setReturnValue(CustomNotes.MOST); }
}
