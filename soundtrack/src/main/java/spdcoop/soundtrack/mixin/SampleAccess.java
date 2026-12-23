package spdcoop.soundtrack.mixin;

import com.watabou.noosa.audio.Sample;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Sample.class)
public interface SampleAccess {
	/** How loud the game plays its sounds, with everything that other mods have to say about it. */
	@Accessor("globalVolume") float spdcoop$volume();
}
