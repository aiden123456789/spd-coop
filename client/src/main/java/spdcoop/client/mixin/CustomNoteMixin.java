package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.NetGame;
import spdcoop.net.Messages;
import spdcoop.server.CustomNotes;

/** What a player writes into the journal goes to the host, and from there to everybody. */
@Mixin(Notes.CustomRecord.class)
abstract class CustomNoteMixin {
	@Shadow protected int ID;

	/** Two players may write at the same time, so the number is not simply the next one. It still grows, which is the order in the list. */
	@Inject(method = "assignID", at = @At("HEAD"))
	private void spdcoop$own(CallbackInfo ci) {
		if (ID == -1 && NetGame.active()) ID = (int) ((System.currentTimeMillis() / 1000 - 1_767_225_600L) * 4 + (int) (Math.random() * 4) & 0x3FFFFFFF);
	}

	/** The game writes the title of a new note in this way as well. */
	@Inject(method = "editText", at = @At("TAIL"))
	private void spdcoop$tell(String title, String body, CallbackInfo ci) {
		if (NetGame.active()) NetGame.order(Messages.Order.NOTE, CustomNotes.written((Notes.CustomRecord) (Object) this));
	}
}
