package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Smite;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.SoundCue;

@Mixin(Smite.class)
abstract class SmiteCueMixin {
	@Inject(method = "onTargetSelected", at = @At("HEAD"))
	private void spdcoop$cue(HolyTome tome, Hero hero, Integer target, CallbackInfo ci) { if (target != null) SoundCue.play(SoundCue.SPELL); }
}
