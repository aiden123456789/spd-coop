package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.server.Loot;

/** The same for one that is won over instead. */
@Mixin(AllyBuff.class)
abstract class SearchAllyMixin {
	@Redirect(method = "affectAndLoot", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/mobs/Mob;rollToDropLoot()V"))
	private static void spdcoop$search(Mob enemy) { Loot.search(enemy); }
}
