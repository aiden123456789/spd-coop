package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.PowerOfMany;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import spdcoop.api.Friends;

/** The Power of Many locks on to a friend. With nobody about it is aimed by hand as ever, and so is the ally of light it can make. */
@Mixin(ArmorAbility.class)
abstract class PowerAimMixin {
	@ModifyArg(method = "use", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/GameScene;selectCell(Lcom/shatteredpixel/shatteredpixeldungeon/scenes/CellSelector$Listener;)V"))
	private CellSelector.Listener spdcoop$friend(CellSelector.Listener l) {
		if (!((Object) this instanceof PowerOfMany) || PowerOfMany.getPoweredAlly() instanceof PowerOfMany.LightAlly) return l;
		return Friends.ask(l, Friends.Aim.OTHERS);
	}
}
