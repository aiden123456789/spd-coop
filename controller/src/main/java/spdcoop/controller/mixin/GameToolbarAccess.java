package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.StatusPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GameScene.class)
public interface GameToolbarAccess {
	@Accessor("toolbar") Toolbar spdcoop$toolbar();
	@Accessor("status") StatusPane spdcoop$status();
}
