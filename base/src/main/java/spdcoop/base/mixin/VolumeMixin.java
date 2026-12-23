package spdcoop.base.mixin;

import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import spdcoop.base.ui.Volume;

/** Everything is as loud as its own slider says, times the one for all. */
@Mixin({Music.class, Sample.class})
abstract class VolumeMixin {
	@ModifyVariable(method = "volume", at = @At("HEAD"), argsOnly = true)
	private float spdcoop$master(float value) { return value * Volume.factor(); }
}
