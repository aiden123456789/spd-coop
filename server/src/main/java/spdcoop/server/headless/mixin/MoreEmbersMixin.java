package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Embers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.headless.Stage;

/** When an offering elemental falls, the party gets a single ember and the quest is done with it.
 *  In a run, every hero gets an ember of their own, so no reward disappears. Solo play stays as
 *  the game had it. */
@Mixin(Elemental.NewbornFireElemental.class)
abstract class MoreEmbersMixin {

	/** Drops one more ember for every hero past the first. The game's own ember still falls, and
	 *  friendly elementals (which share this class) are left alone. */
	@Inject(method = "die", at = @At("TAIL"))
	private void spdcoop$moreEmbers(Object cause, CallbackInfo ci) {
		if (Stage.rewards == null) return;
		Char self = (Char) (Object) this;
		if (self.alignment != Char.Alignment.ENEMY) return;
		int extra = Stage.rewards.party() - 1;
		for (int i = 0; i < extra; i++) {
			Dungeon.level.drop(new Embers(), self.pos).sprite.drop();
		}
	}
}