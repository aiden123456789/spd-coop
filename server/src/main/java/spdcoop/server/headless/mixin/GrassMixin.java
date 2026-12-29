package spdcoop.server.headless.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.HighGrass;
import org.spongepowered.asm.mixin.Mixin;
import spdcoop.server.Loot;

/** Every hero on the floor may find something in the grass that one of them tramples. */
@Mixin(HighGrass.class)
abstract class GrassMixin {
	@WrapMethod(method = "trample")
	private static void spdcoop$search(Level level, int pos, Operation<Void> original) { Loot.grass(level, pos, () -> original.call(level, pos)); }
}
