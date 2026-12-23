package spdcoop.base.mixin;

import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.base.ui.Heading;
import spdcoop.base.ui.Rows;

/** What the game looks for on the internet, under one heading. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings$DataTab", priority = 900)
abstract class DataTabMixin extends Component {
	@Shadow RenderedTextBlock title;
	@Shadow ColorBlock sep1, sep2;
	@Shadow CheckBox chkNews, chkUpdates, chkBetas, chkWifi;
	@Shadow RedButton btnBackupRestore;
	@Unique private Heading spdcoop$check;

	@Inject(method = "createChildren", at = @At("TAIL"))
	private void spdcoop$names(CallbackInfo ci) {
		if (Messages.lang() == Languages.ENGLISH) {
			add(spdcoop$check = new Heading("Check For"));
			chkNews.text("News");
			if (chkUpdates != null) chkUpdates.text("Game Updates");
			if (chkBetas != null) chkBetas.text("Beta Updates");
		}
		if (sep2 != null) sep2.visible = false;
	}

	@Inject(method = "layout", at = @At("TAIL"))
	private void spdcoop$rows(CallbackInfo ci) {
		height = new Rows(width).title(title, sep1).row(spdcoop$check).row(chkNews).row(chkUpdates, chkBetas).row(chkWifi).row(btnBackupRestore).bottom();
	}
}
