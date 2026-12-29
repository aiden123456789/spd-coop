package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndClericSpells;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Gizmo;
import java.util.ArrayList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.ui.SpellPages;

/** The cleric's spells are sorted by what they are for: first the book asks which kind, and then which spell. The original has them all at once, by talent tier. */
@Mixin(WndClericSpells.class)
abstract class SpellbookMixin extends Window {
	@Unique private SpellPages spdcoop$pages;
	/** The book that was opened last. Its other side is a window of its own, and opens at the same page. */
	@Unique private static Window spdcoop$last;
	@Unique private static SpellPages spdcoop$lastPages;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void spdcoop$sort(HolyTome tome, Hero cleric, boolean info, CallbackInfo ci) {
		if (RealTime.inRoom()) return; // a host only reads the buttons
		SpellPages pages = new SpellPages(this, true);
		RenderedTextBlock words = null;
		IconButton corner = null;
		IconTitle title = null;
		for (Gizmo g : new ArrayList<>(members)) {
			if (g instanceof WndClericSpells.SpellButton b) pages.add(((SpellAccess) b).spdcoop$spell(), b);
			else if (g instanceof IconButton b) corner = b;
			else if (g instanceof IconTitle t) title = t;
			else if (g instanceof ColorBlock line) line.killAndErase(); // between the tiers
			else if (g instanceof RenderedTextBlock t) words = t;
		}
		if (words == null || corner == null || title == null) return;
		corner.setRect(pages.width() - 16, 0, 16, 16);
		pages.open(title.bottom() + 4, words, null, spdcoop$last != null && spdcoop$last.parent != null ? spdcoop$lastPages.now() : null);
		spdcoop$pages = pages;
		spdcoop$last = this;
		spdcoop$lastPages = pages;
	}

	/** From the spells of a kind this goes back to the kinds, and from there it closes the book. */
	@Override public void onBackPressed() { if (spdcoop$pages == null || !spdcoop$pages.back()) super.onBackPressed(); }
}
