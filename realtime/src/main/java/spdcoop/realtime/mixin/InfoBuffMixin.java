package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoBuff;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.TurnsLeft;

/** The window about an effect goes on counting while it is open, as the floor may go on too. It closes when the effect is over. */
@Mixin(WndInfoBuff.class)
abstract class InfoBuffMixin extends Window {
	@Unique private Buff spdcoop$about;
	@Unique private RenderedTextBlock spdcoop$words;
	@Unique private String spdcoop$said;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void spdcoop$about(Buff buff, CallbackInfo ci) { spdcoop$about = buff; }

	@Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/PixelScene;renderTextBlock(Ljava/lang/String;I)Lcom/shatteredpixel/shatteredpixeldungeon/ui/RenderedTextBlock;"))
	private RenderedTextBlock spdcoop$words(String text, int size) {
		spdcoop$said = text;
		return spdcoop$words = PixelScene.renderTextBlock(text, size);
	}

	@Override
	public synchronized void update() {
		super.update();
		if (!TurnsLeft.counts() || spdcoop$about == null || spdcoop$words == null) return;
		if (spdcoop$about.target == null || !spdcoop$about.target.buffs().contains(spdcoop$about)) {
			hide();
			return;
		}
		String now = spdcoop$about.desc();
		if (now.equals(spdcoop$said)) return;
		spdcoop$said = now;
		spdcoop$words.text(now);
		resize(width, (int) spdcoop$words.bottom() + 2);
	}
}
