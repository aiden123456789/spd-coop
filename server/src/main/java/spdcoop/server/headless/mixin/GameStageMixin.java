package spdcoop.testkit.mixin;

import com.watabou.noosa.Game;
import com.watabou.noosa.Scene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import spdcoop.testkit.Stage;

/** Rule code asks the current scene for effect objects; the test kit has a stand-in scene. */
@Mixin(Game.class)
abstract class GameStageMixin {
	/** @author spd-coop test kit */
	@Overwrite
	public static Scene scene() { return Stage.scene(); }
}
