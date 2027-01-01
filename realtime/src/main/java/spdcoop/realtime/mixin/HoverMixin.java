package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import spdcoop.api.Hovers;

/** The soul of a hero who picks a place in stopped time hovers over the ground. */
@Mixin(CharSprite.class)
abstract class HoverMixin implements Hovers {
	@Shadow protected float shadowOffset;

	@Override public void spdcoop$hover(float pixels) { shadowOffset = 0.25f + pixels; }
}
