package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.api.Players;

/** Nature's Aid is for every huntress who sees the plant, also if a friend steps on it. The game asks the one hero. */
@Mixin(Plant.class)
abstract class NaturesAidMixin {
	@Inject(method = "trigger", at = @At("HEAD"))
	private void spdcoop$seen(CallbackInfo ci) {
		int cell = ((Plant) (Object) this).pos;
		for (Hero h : Players.here.get()) if (h != Dungeon.hero && h.isAlive() && h.hasTalent(Talent.NATURES_AID)) Players.as.accept(h, () -> {
			if (Dungeon.level.heroFOV[cell]) Barkskin.conditionallyAppend(h, 2, 1 + 2 * h.pointsInTalent(Talent.NATURES_AID));
		});
	}
}
