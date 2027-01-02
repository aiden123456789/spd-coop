package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.RealTime;

/** Names a duelist's weapon ability above her once it has been done. One that is held ready is named with the blow, and not before. */
@Mixin(MeleeWeapon.class)
abstract class AbilityNameMixin {
	@Inject(method = "afterAbilityUsed", at = @At("TAIL"))
	private void spdcoop$name(Hero hero, CallbackInfo ci) {
		if (RealTime.active() && hero.sprite != null) hero.sprite.showStatus(CharSprite.NEUTRAL, Messages.titleCase(Messages.get(this, "ability_name")));
	}
}
