package spdcoop.server.headless.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** A mage who warps to a beacon with a friend on it pushes them aside, and does not hurt them. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.mage.WarpBeacon$1")
abstract class TelefragMixin {
	@Unique private Char spdcoop$there;

	@WrapOperation(method = "onSelect", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/Actor;findChar(I)Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;"))
	private Char spdcoop$look(int cell, Operation<Char> find) { return spdcoop$there = find.call(cell); }

	@WrapOperation(method = "onSelect", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;hasTalent(Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Talent;)Z"))
	private boolean spdcoop$spare(Hero mage, Talent t, Operation<Boolean> has) { return !(t == Talent.TELEFRAG && spdcoop$there instanceof Hero) && has.call(mage, t); }
}
