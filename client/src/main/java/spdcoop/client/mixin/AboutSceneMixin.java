package spdcoop.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.shatteredpixel.shatteredpixeldungeon.scenes.AboutScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.RectF;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import spdcoop.client.Pages;

/** Who made Pixel Dungeon Together comes first on the page, and all credits of the game follow below. */
@Mixin(AboutScene.class)
abstract class AboutSceneMixin extends PixelScene {
	@Unique private Pages.About spdcoop$about;

	/** Everything else there is placed from the upper edge, so that is lower now. */
	@ModifyExpressionValue(method = "create", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/AboutScene;getCommonInsets()Lcom/watabou/utils/RectF;"))
	private RectF spdcoop$below(RectF insets) {
		float width = landscape() ? 200 : 120;
		spdcoop$about = new Pages.About();
		spdcoop$about.setRect((Camera.main.width - width) / 2f, insets.top + (landscape() ? 8 : 20), width, 0);
		return new RectF(insets.left, spdcoop$about.bottom(), insets.right, insets.bottom);
	}

	@WrapOperation(method = "create", at = @At(value = "INVOKE", target = "Lcom/watabou/noosa/ui/Component;clear()V"))
	private void spdcoop$first(Component content, Operation<Void> rules) {
		rules.call(content);
		content.add(spdcoop$about);
	}
}
