package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.BlessSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HallowedGround;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.LayOnHands;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.MnemonicPrayer;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.TargetedClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import spdcoop.api.Friends;

/** The cleric's spells that help somebody lock on to a friend. In the original they have to be aimed by hand each time. */
@Mixin(TargetedClericSpell.class)
abstract class BlessAimMixin {
	@ModifyArg(method = "onCast", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/GameScene;selectCell(Lcom/shatteredpixel/shatteredpixeldungeon/scenes/CellSelector$Listener;)V"))
	private CellSelector.Listener spdcoop$friend(CellSelector.Listener l) {
		Object spell = this;
		if (spell instanceof BlessSpell) return Friends.ask(l);
		if (spell instanceof LayOnHands) return Friends.ask(l, Friends.Aim.BESIDE);
		if (spell instanceof MnemonicPrayer || spell instanceof HallowedGround) return Friends.ask(l, Friends.Aim.ANYONE_OR_FOE);
		return l;
	}
}
