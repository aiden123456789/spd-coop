package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * The electricity of DM-300's floor shows the way to the coil that is on. The game remembers which that is until the
 * electricity ends, which only the host's rules know. With null here, it looks again.
 */
@Mixin(CavesBossLevel.PylonEnergy.class)
public interface CoilSparks {
	@Accessor("energySourceSprite")
	static void spdcoop$source(CharSprite s) { throw new AssertionError(); }
}
