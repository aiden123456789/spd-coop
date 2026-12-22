package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.QuickKeys;
import spdcoop.realtime.Shots;

/** A click on an enemy in mid-step picks the enemy, not the cell it is leaving. */
@Mixin(CellSelector.class)
abstract class CellSelectorMixin {
	@ModifyVariable(method = "select(II)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private int spdcoop$follow(int cell) { return Shots.follow(cell); }

	/** A quickslot key goes before a movement key that is still held. */
	@Inject(method = "processKeyHold", at = @At("HEAD"), cancellable = true)
	private void spdcoop$quickslotFirst(CallbackInfo ci) { if (QuickKeys.waiting()) ci.cancel(); }
}
