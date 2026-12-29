package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.server.Loot;

/** Every hero on the floor finds something of their own on a slain enemy, or nothing. */
@Mixin(Mob.class)
abstract class SearchMixin {
	@Redirect(method = "die", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/mobs/Mob;rollToDropLoot()V"))
	private void spdcoop$search(Mob self) { Loot.search(self); }
}
