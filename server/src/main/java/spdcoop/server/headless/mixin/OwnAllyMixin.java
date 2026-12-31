package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.watabou.utils.Bundle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.Owners;

/** An ally is saved with whose it is. */
@Mixin(Mob.class)
abstract class OwnAllyMixin {
	@Unique private static final String OWNER = "spdcoop_owner";

	@Inject(method = "storeInBundle", at = @At("TAIL"))
	private void spdcoop$store(Bundle b, CallbackInfo ci) { if (Owners.id((Mob) (Object) this) != 0) b.put(OWNER, Owners.id((Mob) (Object) this)); }

	@Inject(method = "restoreFromBundle", at = @At("TAIL"))
	private void spdcoop$restore(Bundle b, CallbackInfo ci) { if (b.contains(OWNER)) Owners.restore((Mob) (Object) this, b.getInt(OWNER)); }
}
