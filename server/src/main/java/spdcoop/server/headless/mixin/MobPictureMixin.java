package spdcoop.server.headless.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import org.spongepowered.asm.mixin.Mixin;
import spdcoop.server.headless.Stage;

/**
 * The rules ask for a second picture of a creature, for the shadow of one that walks in the imp's vault out of sight. A host has no pictures to
 * make one of: a skeleton's divided by its height, which is zero here, and that ended the game on the floor each time it walked.
 */
@Mixin(Mob.class)
abstract class MobPictureMixin {
	@WrapMethod(method = "sprite")
	private CharSprite spdcoop$stub(Operation<CharSprite> rules) {
		CharSprite s = Stage.picture((Mob) (Object) this);
		s.ch = null; // nobody is told of what it does
		return s;
	}
}
