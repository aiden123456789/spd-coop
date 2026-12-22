package spdcoop.server.headless.mixin;

import com.watabou.noosa.Game;
import com.watabou.noosa.Scene;
import com.watabou.utils.Callback;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import spdcoop.server.headless.Stage;

/** Rule code asks the current scene for effect objects; the test kit has a stand-in scene. */
@Mixin(Game.class)
abstract class GameStageMixin {
	/** @author spd-coop test kit */
	@Overwrite
	public static Scene scene() { return Stage.scene(); }

	/** @author spd-coop @reason a hero who takes the stairs opens another screen; here that moves them to another floor */
	@Overwrite
	public static void switchScene(Class<? extends Scene> c, Game.SceneChangeCallback callback) { Stage.leave(c); }

	/** @author spd-coop @reason there is no drawing thread to hand it to */
	@Overwrite
	public static void runOnRenderThread(Callback c) { Stage.later(c); }
}
