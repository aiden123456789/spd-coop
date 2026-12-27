package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.Transmuting;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.Fx;
import spdcoop.server.headless.Stage;

/** The players' windows show it. See {@link spdcoop.server.Fx}. */
@Mixin(Transmuting.class)
abstract class FxTransmuteMixin {
	@Inject(method = "show(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;Lcom/shatteredpixel/shatteredpixeldungeon/items/Item;Lcom/shatteredpixel/shatteredpixeldungeon/items/Item;)V", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$tell(Char c, Item before, Item after, CallbackInfo ci) {
		Stage.fx(Fx.TRANSMUTE, c.id(), before.image(), after.image());
		ci.cancel();
	}

	@Inject(method = "show(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Talent;Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Talent;)V", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$tell(Char c, Talent before, Talent after, CallbackInfo ci) {
		Stage.fx(Fx.TALENTS, c.id(), before.ordinal(), after.ordinal());
		ci.cancel();
	}
}
