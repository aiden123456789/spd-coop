package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import spdcoop.server.Fx;
import spdcoop.server.headless.Stage;

/** The players' windows show it. See {@link spdcoop.server.Fx}. */
@Mixin(SpellSprite.class)
abstract class FxSpellMixin {
	/** @author spd-coop @reason the players' windows show it */
	@Overwrite public static void show(Char c, int index) { show(c, index, 1, 1, 1); }

	/** @author spd-coop @reason the players' windows show it */
	@Overwrite public static void show(Char c, int index, float r, float g, float b) {
		Stage.fx(Fx.SPELL, c.id(), index, Float.floatToIntBits(r), Float.floatToIntBits(g), Float.floatToIntBits(b));
	}
}
