package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.ui.AttackIndicator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.Combat;
import spdcoop.realtime.NextInput;

/** Holding the attack button keeps swinging in Manual mode. */
@Mixin(AttackIndicator.class)
abstract class AttackIndicatorMixin {
	@Shadow private Mob lastTarget;

	@Inject(method = "onPointerDown", at = @At("HEAD"))
	private void spdcoop$down(CallbackInfo ci) { Combat.held = true; }

	@Inject(method = "onPointerUp", at = @At("HEAD"))
	private void spdcoop$up(CallbackInfo ci) { Combat.held = false; }

	/** Pressed in the middle of a turn, it is what the hero does next. */
	@Inject(method = "onClick", at = @At("HEAD"), cancellable = true)
	private void spdcoop$next(CallbackInfo ci) {
		if (!NextInput.applies() || Dungeon.hero.ready || lastTarget == null || !lastTarget.isAlive()) return;
		NextInput.click(lastTarget.pos);
		ci.cancel();
	}
}
