package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.PowerOfMany;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import spdcoop.api.Friends;

/** The Power of Many locks on to a friend, or else to a free place, where it makes an ally of light. That one is sent at enemies, or back to the hero. */
@Mixin(ArmorAbility.class)
abstract class PowerAimMixin {
	@ModifyArg(method = "use", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/GameScene;selectCell(Lcom/shatteredpixel/shatteredpixeldungeon/scenes/CellSelector$Listener;)V"))
	private CellSelector.Listener spdcoop$friend(CellSelector.Listener l) {
		if (!((Object) this instanceof PowerOfMany)) return l;
		return Friends.ask(l, PowerOfMany.getPoweredAlly() instanceof PowerOfMany.LightAlly ? Friends.Aim.SEND : Friends.Aim.OTHERS_OR_PLACE);
	}
}
