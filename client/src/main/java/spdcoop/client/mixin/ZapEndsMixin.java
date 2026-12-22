package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalWisp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM200;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM201;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Golem;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Shaman;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogFist;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultBossElemental;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SentryRoom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.NetGame;

/** The same for every creature that acts when its bolt lands. See {@link AttackEndsMixin}. */
@Mixin({CrystalWisp.class, DM200.class, DM201.class, DM300.class, Elemental.class, Elemental.ChaosElemental.class, Golem.class,
		Necromancer.class, Shaman.class, Warlock.class, YogFist.class, VaultBossElemental.class, WandOfWarding.Ward.class, SentryRoom.Sentry.class})
abstract class ZapEndsMixin {
	@Inject(method = "onZapComplete", at = @At("HEAD"), cancellable = true)
	private void spdcoop$onlyShow(CallbackInfo ci) {
		if (NetGame.active()) ci.cancel();
	}
}
