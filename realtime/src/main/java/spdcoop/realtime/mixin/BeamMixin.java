package spdcoop.realtime.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfDisintegration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The beam of disintegration hits everyone on its way, but not the other players. It starts next to the hero who fires it. */
@Mixin(WandOfDisintegration.class)
abstract class BeamMixin {
	@ModifyExpressionValue(method = "onZap", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/Actor;findChar(I)Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;"))
	private Char spdcoop$pass(Char met) { return met instanceof Hero ? null : met; }
}
