package spdcoop.controller.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.HeroSelectScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(HeroSelectScene.class)
public interface HeroSelectAccess {
	@Accessor("btnFade") IconButton spdcoop$hides();
}
