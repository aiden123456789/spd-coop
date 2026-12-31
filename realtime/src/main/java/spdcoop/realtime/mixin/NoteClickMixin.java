package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.ui.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.realtime.QuestLog;
import spdcoop.realtime.ui.WndQuestNote;

/** A click on somebody in the adventuring notes also tells how far their quest is. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndJournal$NotesTab$2")
abstract class NoteClickMixin extends Component {
	@Shadow @Final Notes.Record val$rec;

	@Inject(method = "onClick", at = @At("HEAD"), cancellable = true)
	private void spdcoop$quest(float x, float y, CallbackInfoReturnable<Boolean> cir) {
		QuestLog.Quest quest = inside(x, y) ? QuestLog.about(val$rec) : null;
		if (quest == null) return;
		GameScene.show(new WndQuestNote(val$rec, quest));
		cir.setReturnValue(true);
	}
}
