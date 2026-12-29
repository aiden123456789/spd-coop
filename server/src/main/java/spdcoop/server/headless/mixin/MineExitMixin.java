package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.server.headless.Stage;

/** Without a pickaxe there is no way out of the mine. In a run a friend may have taken it, or one joined after they were handed out. */
@Mixin(MiningLevel.class)
abstract class MineExitMixin {
	@Inject(method = "activateTransition", at = @At("HEAD"))
	private void spdcoop$wayOut(Hero hero, LevelTransition transition, CallbackInfoReturnable<Boolean> cir) {
		if (Stage.rewards != null && transition.type == LevelTransition.Type.BRANCH_ENTRANCE) Stage.rewards.wayOut(hero);
	}
}
