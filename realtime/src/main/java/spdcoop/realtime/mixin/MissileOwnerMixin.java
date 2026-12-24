package spdcoop.realtime.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.api.Thrown;
import spdcoop.realtime.DropSound;

/** A thrown weapon belongs to whoever threw it until they have it back. Its save says so, and so does what a host sends. */
@Mixin(MissileWeapon.class)
abstract class MissileOwnerMixin extends Weapon implements Thrown {
	@Unique private static final String spdcoop$BY = "spdcoop_thrown_by";
	@Unique private int spdcoop$by, spdcoop$before;

	@Override public int spdcoop$by() { return spdcoop$by; }
	@Override public void spdcoop$by(int hero) { spdcoop$by = hero; }

	@Inject(method = {"rangedHit", "rangedMiss"}, at = @At("HEAD"))
	private void spdcoop$landed(CallbackInfo ci) { if (curUser != null) spdcoop$by = curUser.id(); }

	/** After a hit it falls to the floor, if it does not stick or break. */
	@Inject(method = "rangedHit", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/sprites/ItemSprite;drop()V"))
	private void spdcoop$falls(CallbackInfo ci) { DropSound.dropped(this); }

	@Inject(method = "onThrow", at = @At("HEAD"))
	private void spdcoop$thrown(int cell, CallbackInfo ci) { if (curUser != null) spdcoop$by = curUser.id(); }

	@Inject(method = "doPickUp", at = @At("HEAD"), cancellable = true)
	private void spdcoop$notYours(Hero hero, int pos, CallbackInfoReturnable<Boolean> cir) {
		String keeper = Thrown.Party.keeper(hero.id(), this);
		if (keeper == null) return;
		GLog.w("Only %s can take this.", keeper);
		cir.setReturnValue(false);
	}

	/** In a bag it is like any other, or it would not go back on its stack. */
	@Inject(method = "collect", at = @At("HEAD"))
	private void spdcoop$back(Bag container, CallbackInfoReturnable<Boolean> cir) {
		if (spdcoop$by == 0) return; // also when a bag in the bag is tried
		spdcoop$before = spdcoop$by;
		spdcoop$by = 0;
	}

	@Inject(method = "collect", at = @At("RETURN"))
	private void spdcoop$noRoom(Bag container, CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && spdcoop$before != 0) spdcoop$by = spdcoop$before;
		spdcoop$before = 0;
	}

	/** Two players' weapons do not become one stack on the floor. */
	@ModifyReturnValue(method = "isSimilar", at = @At("RETURN"))
	private boolean spdcoop$apart(boolean similar, Item other) { return similar && spdcoop$by == ((Thrown) other).spdcoop$by(); }

	@Inject(method = "storeInBundle", at = @At("TAIL"))
	private void spdcoop$store(Bundle bundle, CallbackInfo ci) { if (spdcoop$by != 0) bundle.put(spdcoop$BY, spdcoop$by); }

	@Inject(method = "restoreFromBundle", at = @At("TAIL"))
	private void spdcoop$restore(Bundle bundle, CallbackInfo ci) { spdcoop$by = bundle.getInt(spdcoop$BY); }
}
