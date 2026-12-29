package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfTransfusion;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import spdcoop.api.Friends;

/** Transfusion heals friends and charms enemies: it locks on to a friend who is hurt, or else to an enemy. */
@Mixin(Wand.class)
abstract class WandAimMixin {
	@ModifyArg(method = "execute", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/GameScene;selectCell(Lcom/shatteredpixel/shatteredpixeldungeon/scenes/CellSelector$Listener;)V"))
	private CellSelector.Listener spdcoop$friend(CellSelector.Listener l) {
		return (Object) this instanceof WandOfTransfusion ? Friends.ask(l, Friends.Aim.HURT_OR_FOE) : Friends.plain(l);
	}
}
