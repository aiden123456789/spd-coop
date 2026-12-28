package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.server.QuestRewards;
import spdcoop.server.headless.Stage;

/** The Imp's vault shuts once somebody has brought something out of it. In a run it shuts only for a hero who has. */
@Mixin(CityLevel.class)
abstract class VaultOpenMixin {
	@Redirect(method = "activateTransition", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/mobs/npcs/Imp$Quest;isCompleted()Z"))
	private boolean spdcoop$done() { return Imp.Quest.isCompleted() && (Stage.rewards == null || QuestRewards.vaultDone(Dungeon.hero)); }
}
