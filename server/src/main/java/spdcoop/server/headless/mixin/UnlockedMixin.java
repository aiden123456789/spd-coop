package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.Loot;

/** The party has one key to a chest that every hero has a version of, so it unlocks them all. */
@Mixin(Heap.class)
abstract class UnlockedMixin {
	@Inject(method = "open", at = @At("HEAD"))
	private void spdcoop$forAll(Hero hero, CallbackInfo ci) { Loot.unlocked((Heap) (Object) this); }
}
