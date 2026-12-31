package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.windows.WndHero;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTabbed;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.ui.QuestPage;

/** The hero window has a page for quests, after its own. */
@Mixin(WndHero.class)
abstract class WndHeroMixin extends WndTabbed {
	@Unique private QuestPage spdcoop$page;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void spdcoop$quests(CallbackInfo ci) {
		boolean open = QuestPage.opens(); // adding it says that it is not
		QuestPage page = spdcoop$page = new QuestPage();
		add(page);
		page.setRect(0, 0, width, height);
		add(QuestPage.Tabs.of(this, page));
		layoutTabs();
		if (open) select(tabs.size() - 1);
	}

	@Inject(method = "offset", at = @At("TAIL"))
	private void spdcoop$moved(int x, int y, CallbackInfo ci) { if (spdcoop$page != null) spdcoop$page.place(); }
}
