package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.server.QuestRewards;
import spdcoop.server.headless.Stage;

/** The Imp's vault throws out whoever is in it once somebody has brought something out. In a run a friend in there stays: they would lose what they left behind to go in. */
@Mixin(VaultLevel.class)
abstract class VaultStayMixin {
	@Redirect(method = "occupyCell", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/mobs/npcs/Imp$Quest;isCompleted()Z"))
	private boolean spdcoop$done() { return Imp.Quest.isCompleted() && (Stage.rewards == null || QuestRewards.vaultDone(Dungeon.hero)); }
}
