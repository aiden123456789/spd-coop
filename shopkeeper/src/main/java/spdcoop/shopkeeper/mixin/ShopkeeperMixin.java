package spdcoop.shopkeeper.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.watabou.utils.Bundle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.shopkeeper.Guard;
import spdcoop.shopkeeper.GuardOwner;
import spdcoop.shopkeeper.KeeperSprites;
import spdcoop.shopkeeper.Provoke;

/** Makes a peaceful shopkeeper throw monsters out, and an ill-treated one fight. */
@Mixin(Shopkeeper.class)
abstract class ShopkeeperMixin extends NPC implements Guard.Body, GuardOwner {
	@Unique private Guard spdcoop$guard;

	@Override
	public Guard spdcoop$guard() {
		if (spdcoop$guard == null) spdcoop$guard = new Guard((Shopkeeper) (Object) this);
		return spdcoop$guard;
	}

	/** Same picture, plus a punch. The imp picks his own afterwards; see ImpShopkeeperMixin. */
	@Inject(method = "<init>", at = @At("RETURN"))
	private void spdcoop$sprite(CallbackInfo ci) {
		spriteClass = KeeperSprites.Human.class;
	}

	// ---- guarding ----

	@Inject(method = "act", at = @At("HEAD"), cancellable = true)
	private void spdcoop$guardTurn(CallbackInfoReturnable<Boolean> cir) {
		if (spdcoop$guard().act()) cir.setReturnValue(true);
	}

	@Inject(method = "act", at = @At("RETURN"))
	private void spdcoop$idleTurn(CallbackInfoReturnable<Boolean> cir) {
		spdcoop$guard().afterTurn();
	}

	@Override
	public boolean spdcoop$stepTo(int cell) {
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length())
			fieldOfView = new boolean[Dungeon.level.length()];
		Dungeon.level.updateFieldOfView(this, fieldOfView);
		int from = pos;
		if (!getCloser(cell)) return false;
		spend(1 / speed());
		moveSprite(from, pos);
		return true;
	}

	@Override public void spdcoop$wait(float turns) { spend(turns); }

	// ---- harm ----

	@Inject(method = "damage", at = @At("HEAD"), cancellable = true)
	private void spdcoop$monsterDamage(int dmg, Object src, CallbackInfo ci) {
		if (spdcoop$guard().ignoresDamage(src)) ci.cancel();
	}

	@Inject(method = "add", at = @At("HEAD"), cancellable = true)
	private void spdcoop$monsterDebuff(Buff buff, CallbackInfoReturnable<Boolean> cir) {
		if (buff.type == Buff.buffType.NEGATIVE && spdcoop$guard().ignoresDebuffs()) cir.setReturnValue(false);
	}

	/** While he is after a monster, or on his way back, nothing makes him angry at a hero. */
	@Inject(method = "processHarm", at = @At("HEAD"), cancellable = true)
	private void spdcoop$busy(CallbackInfo ci) {
		if (!spdcoop$guard().ready()) ci.cancel();
	}

	/** The first harm still only earns a warning. Where the original would then leave, he fights. */
	@Redirect(method = "processHarm", at = @At(value = "INVOKE",
			target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/mobs/npcs/Shopkeeper;flee()V"))
	private void spdcoop$fight(Shopkeeper self) {
		Provoke.start(self);
	}

	// ---- saves ----

	@Inject(method = "storeInBundle", at = @At("RETURN"))
	private void spdcoop$store(Bundle bundle, CallbackInfo ci) { spdcoop$guard().store(bundle); }

	@Inject(method = "restoreFromBundle", at = @At("RETURN"))
	private void spdcoop$restore(Bundle bundle, CallbackInfo ci) { spdcoop$guard().restore(bundle); }
}
