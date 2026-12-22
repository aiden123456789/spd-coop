package spdcoop.server.headless.mixin;

import com.watabou.noosa.audio.Sample;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import spdcoop.server.headless.Stage;

/** A headless game has nobody to hear it, but the players' windows play what the rules asked for. */
@Mixin(Sample.class)
abstract class SampleMixin {
	/** @author spd-coop @reason every other form ends up here */
	@Overwrite
	public long play(Object id, float leftVolume, float rightVolume, float pitch) {
		Stage.sound(id, Math.max(leftVolume, rightVolume), pitch);
		return -1;
	}

	/** @author spd-coop @reason the delay suits an animation that takes no time here */
	@Overwrite
	public void playDelayed(Object id, float delay, float leftVolume, float rightVolume, float pitch) {
		Stage.sound(id, Math.max(leftVolume, rightVolume), pitch);
	}
}
