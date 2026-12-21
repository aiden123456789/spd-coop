package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GameScene.class)
public interface GameSceneAccess {
	@Accessor("cellSelector") static CellSelector spdcoop$cellSelector() { throw new AssertionError(); }
}
