package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import spdcoop.realtime.Marks;

/** Shopkeeper$3 is the callback in interact() that opens the sell / talk / buy back menu. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper$3")
abstract class ShopMenuMixin {
	@Shadow @Final Shopkeeper this$0;

	@ModifyArg(method = "call", at = @At(value = "INVOKE",
			target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/GameScene;show(Lcom/shatteredpixel/shatteredpixeldungeon/ui/Window;)V"))
	private Window spdcoop$junk(Window menu) { return Marks.addButton(menu, this$0); }
}
