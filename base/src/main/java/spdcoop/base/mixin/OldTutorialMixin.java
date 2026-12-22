package spdcoop.base.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.GameSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A game saved in the middle of the tutorial already has its doors hidden. End it the way reading the guidebook would. */
@Mixin(GameScene.class)
abstract class OldTutorialMixin {
	@Inject(method = "create", at = @At("TAIL"))
	private void spdcoop$finish(CallbackInfo ci) {
		if (!GameSettings.getBoolean(SPDSettings.KEY_INTRO, true)) return;
		if (Dungeon.depth == 1) GameScene.endIntro();
		else SPDSettings.intro(false);
	}
}
