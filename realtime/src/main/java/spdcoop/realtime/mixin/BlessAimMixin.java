package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.BlessSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.LayOnHands;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.TargetedClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import spdcoop.api.Friends;

/** A blessing locks on to the cleric, and from there to friends. So does laying on hands, to friends within reach. In the original it has to be aimed by hand each time. */
@Mixin(TargetedClericSpell.class)
abstract class BlessAimMixin {
	@ModifyArg(method = "onCast", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/GameScene;selectCell(Lcom/shatteredpixel/shatteredpixeldungeon/scenes/CellSelector$Listener;)V"))
	private CellSelector.Listener spdcoop$friend(CellSelector.Listener l) {
		if ((Object) this instanceof LayOnHands) return Friends.ask(l, true);
		return (Object) this instanceof BlessSpell ? Friends.ask(l) : l;
	}
}
