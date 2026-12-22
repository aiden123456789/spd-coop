package spdcoop.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.NetGame;

/** Going back to any menu leaves the network game. */
@Mixin(targets = {
		"com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene",
		"com.shatteredpixel.shatteredpixeldungeon.scenes.HeroSelectScene",
		"com.shatteredpixel.shatteredpixeldungeon.scenes.StartScene",
		"com.shatteredpixel.shatteredpixeldungeon.scenes.RankingsScene",
		"com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene" })
abstract class LeaveMixin {
	@Inject(method = "create", at = @At("HEAD"))
	private void spdcoop$leave(CallbackInfo ci) { NetGame.leave(); }
}
