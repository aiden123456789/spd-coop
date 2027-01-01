package spdcoop.realtime.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import java.util.ArrayList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.realtime.QuestLog;

/**
 * The game takes whoever had a quest out of the notes when it is done. They stay there, with the quest. And it only lists the floors down
 * to the deepest one of this player, but friends may have been further down.
 */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndJournal$NotesTab")
abstract class NotesListMixin {
	@ModifyExpressionValue(method = "updateList", at = @At(value = "FIELD", target = "Lcom/shatteredpixel/shatteredpixeldungeon/Statistics;deepestFloor:I"))
	private int spdcoop$all(int own) { return QuestLog.deepest(own); }

	@Redirect(method = "updateList", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/journal/Notes;getRecords(I)Ljava/util/ArrayList;"))
	private ArrayList<Notes.Record> spdcoop$done(int floor) { return QuestLog.withDone(Notes.getRecords(floor), floor); }
}
