package spdcoop.soundtrack.mixin;

import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.soundtrack.Soundtrack;

/** Only scrolls are read, so this is how one is heard. */
@Mixin(HeroSprite.class)
abstract class HeroSpriteMixin {
	@Inject(method = "read", at = @At("HEAD"))
	private void spdcoop$reads(CallbackInfo ci) { if (((HeroSprite) (Object) this).visible) Soundtrack.reads(); }
}
