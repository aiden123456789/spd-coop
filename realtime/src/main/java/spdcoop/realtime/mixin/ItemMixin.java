package spdcoop.realtime.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.watabou.utils.Bundle;
import java.util.ArrayList;
import java.util.Comparator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.api.Junk;
import spdcoop.realtime.Acts;
import spdcoop.realtime.DropSound;
import spdcoop.realtime.Marks;
import spdcoop.realtime.RealTime;

/** Picking something up takes no time, using something is a move in a fight, and any item can be marked as junk. */
@Mixin(Item.class)
abstract class ItemMixin implements Junk {
	@Unique private static final String spdcoop$JUNK = "spdcoop_junk";
	@Unique private boolean spdcoop$junk;

	@Override public boolean spdcoop$junk() { return spdcoop$junk; }
	@Override public void spdcoop$junk(boolean is) { spdcoop$junk = is; }

	@Inject(method = "execute(Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;Ljava/lang/String;)V", at = @At("HEAD"), cancellable = true)
	private void spdcoop$used(Hero hero, String action, CallbackInfo ci) {
		if (Marks.ACTION.equals(action)) {
			Marks.toggle(hero, (Item) (Object) this);
			ci.cancel();
			return;
		}
		Acts.begins(hero, (Item) (Object) this, action);
	}

	@Inject(method = "doDrop", at = @At("HEAD"))
	private void spdcoop$dropped(Hero hero, CallbackInfo ci) { DropSound.dropped((Item) (Object) this); }

	/** Only what lands as it is. Potions, honeypots, seeds and most stones never get here. */
	@Inject(method = "onThrow", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/sprites/ItemSprite;drop(I)V"))
	private void spdcoop$landed(int cell, CallbackInfo ci) { DropSound.dropped((Item) (Object) this); }

	@Inject(method = "pickupDelay", at = @At("HEAD"), cancellable = true)
	private void spdcoop$instant(CallbackInfoReturnable<Float> cir) {
		if (RealTime.active()) cir.setReturnValue(0f);
	}

	@ModifyReturnValue(method = "actions", at = @At("RETURN"))
	private ArrayList<String> spdcoop$mark(ArrayList<String> actions, Hero hero) {
		if (spdcoop$junk || Marks.can(hero, (Item) (Object) this)) actions.add(Marks.ACTION);
		return actions;
	}

	@Inject(method = "actionName", at = @At("HEAD"), cancellable = true)
	private void spdcoop$markName(String action, Hero hero, CallbackInfoReturnable<String> cir) {
		if (Marks.ACTION.equals(action)) cir.setReturnValue(spdcoop$junk ? "NOT JUNK" : "JUNK");
	}

	@ModifyArg(method = "collect(Lcom/shatteredpixel/shatteredpixeldungeon/items/bags/Bag;)Z", index = 1,
			at = @At(value = "INVOKE", target = "Ljava/util/Collections;sort(Ljava/util/List;Ljava/util/Comparator;)V"))
	private Comparator<Item> spdcoop$order(Comparator<Item> usual) { return Marks.ORDER; }

	@Inject(method = "storeInBundle", at = @At("TAIL"))
	private void spdcoop$store(Bundle bundle, CallbackInfo ci) { if (spdcoop$junk) bundle.put(spdcoop$JUNK, true); }

	@Inject(method = "restoreFromBundle", at = @At("TAIL"))
	private void spdcoop$restore(Bundle bundle, CallbackInfo ci) { spdcoop$junk = bundle.getBoolean(spdcoop$JUNK); }
}
