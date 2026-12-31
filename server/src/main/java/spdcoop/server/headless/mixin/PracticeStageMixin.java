package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.server.DebugLevel;
import spdcoop.server.DebugRoom;
import spdcoop.server.practice.StageLevel;

/** The bots of the tutorial play in a room of their own, and the debug room is a floor of its own. */
@Mixin(Dungeon.class)
abstract class PracticeStageMixin {
	@Inject(method = "newLevel", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$stage(CallbackInfoReturnable<Level> cir) {
		boolean debug = DebugRoom.on && Dungeon.depth == 1 && Dungeon.branch == 0;
		if (!StageLevel.only && !debug) return;
		Dungeon.level = null;
		Actor.clear();
		Level stage = debug ? new DebugLevel() : new StageLevel();
		stage.create();
		cir.setReturnValue(stage);
	}
}
