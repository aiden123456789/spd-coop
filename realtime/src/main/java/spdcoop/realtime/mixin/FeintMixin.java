package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The image is left where the duelist was. On a host her leap is over at once, and the game asked where she is only after it. */
@Mixin(Feint.class)
abstract class FeintMixin {
	@Unique private int spdcoop$from;

	@Inject(method = "activate", at = @At("HEAD"))
	private void spdcoop$leaves(ClassArmor armor, Hero hero, Integer target, CallbackInfo ci) { spdcoop$from = hero.pos; }

	@Redirect(method = "activate", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD, target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/abilities/duelist/Feint$AfterImage;pos:I"))
	private void spdcoop$behind(Feint.AfterImage image, int now) { image.pos = spdcoop$from; }
}
