package spdcoop.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** No count of unread news on the button, as those would be Shattered's and its page does not have them here. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene$NewsButton")
abstract class NewsButtonMixin {
	@ModifyExpressionValue(method = "update", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/services/news/News;articlesAvailable()Z"))
	private boolean spdcoop$none(boolean theirs) { return false; }
}
