package spdcoop.realtime.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import spdcoop.realtime.QuestLog;

/** A note can be about any floor that somebody has been on. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.ui.CustomNoteButton$WndDepthSelect")
abstract class NoteFloorMixin {
	@ModifyExpressionValue(method = "<init>", at = @At(value = "FIELD", target = "Lcom/shatteredpixel/shatteredpixeldungeon/Statistics;deepestFloor:I"))
	private int spdcoop$all(int own) { return QuestLog.deepest(own); }
}
