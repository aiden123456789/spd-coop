package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.realtime.Acts;
import spdcoop.realtime.RealTime;

/** Picking something up takes no time, and using something is a move in a fight. */
@Mixin(Item.class)
abstract class ItemMixin {
	@Inject(method = "execute(Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;Ljava/lang/String;)V", at = @At("HEAD"))
	private void spdcoop$used(Hero hero, String action, CallbackInfo ci) { Acts.begins(hero, (Item) (Object) this, action); }

	@Inject(method = "pickupDelay", at = @At("HEAD"), cancellable = true)
	private void spdcoop$instant(CallbackInfoReturnable<Float> cir) {
		if (RealTime.active()) cir.setReturnValue(0f);
	}
}
