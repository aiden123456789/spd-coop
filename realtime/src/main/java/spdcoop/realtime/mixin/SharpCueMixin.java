package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.SoundCue;

/** The game gives sharp weapons the sound of a cut, a stab or an arrow, all but the pickaxe. */
@Mixin(KindOfWeapon.class)
abstract class SharpCueMixin {
	@Inject(method = "hitSound", at = @At("HEAD"))
	private void spdcoop$cue(float pitch, CallbackInfo ci) { if ((Object) this instanceof Pickaxe) SoundCue.play(SoundCue.SHARP); }
}
