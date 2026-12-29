package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndClericSpells;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Gizmo;
import java.util.ArrayList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.ui.SpellPages;

/** The cleric's spells are sorted by what they are for. The original has them by talent tier, without a word. */
@Mixin(WndClericSpells.class)
abstract class SpellbookMixin extends Window {
	@Inject(method = "<init>", at = @At("TAIL"))
	private void spdcoop$sort(HolyTome tome, Hero cleric, boolean info, CallbackInfo ci) {
		if (RealTime.inRoom()) return; // a host only reads the buttons
		SpellPages pages = new SpellPages();
		RenderedTextBlock words = null;
		IconButton corner = null;
		for (Gizmo g : new ArrayList<>(members)) {
			if (g instanceof WndClericSpells.SpellButton b) pages.add(((SpellAccess) b).spdcoop$spell(), b);
			else if (g instanceof IconButton b) corner = b;
			else if (g instanceof ColorBlock line) line.killAndErase(); // between the tiers
			else if (g instanceof RenderedTextBlock t) words = t;
		}
		if (words == null || corner == null) return;
		int w = pages.width();
		corner.setRect(w - 16, 0, 16, 16);
		words.maxWidth(w);
		resize(w, (int) Math.ceil(pages.place(this, words.bottom() + 4)));
		// As the original does: on a small screen it lies just above the toolbar.
		if (SPDSettings.interfaceSize() != 2 && GameScene.uiCamera != null) offset(0, Math.max(0, (int) (GameScene.uiCamera.height / 2 - 30 - height / 2)));
	}
}
