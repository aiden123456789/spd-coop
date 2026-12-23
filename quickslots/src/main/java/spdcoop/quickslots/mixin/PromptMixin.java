package spdcoop.quickslots.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.InventoryPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toast;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.base.ui.SlotBar;

/** "Choose a direction" and the like lie where the game's own toolbar ends. A bigger one pushes them up. */
@Mixin(GameScene.class)
abstract class PromptMixin {
	@Shadow private Toast prompt;
	@Shadow private Toolbar toolbar;
	@Shadow private InventoryPane inventory;

	@Inject(method = "prompt", at = @At("TAIL"))
	private void spdcoop$above(String text, CallbackInfo ci) {
		if (prompt == null || toolbar == null || SlotBar.extra() == 0 || inventory != null && inventory.visible) return;
		float top = toolbar.top() - prompt.height() - 2;
		if (prompt.top() > top) prompt.setPos(prompt.left(), top);
	}
}
