package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.watabou.noosa.ui.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.base.ui.Rows;
import spdcoop.realtime.Settings;
import spdcoop.realtime.logic.LogFade;

/** How many lines of the chat and the log stay above the last one before they fade out, at the end of Interface Settings. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings$UITab", priority = 1100)
abstract class ChatHistoryMixin extends Component {
	@Unique private OptionSlider spdcoop$history;

	@Inject(method = "createChildren", at = @At("TAIL"))
	private void spdcoop$history(CallbackInfo ci) {
		add(spdcoop$history = new OptionSlider("Chat History", "" + LogFade.LEAST, "" + LogFade.MOST, LogFade.LEAST, LogFade.MOST) {
			@Override
			protected void onChange() {
				Settings.logLines(getSelectedValue());
				spdcoop$name();
			}
		});
		spdcoop$history.setSelectedValue(Settings.logLines());
		spdcoop$name();
	}

	@Unique
	private void spdcoop$name() { Rows.name(spdcoop$history, "Chat History: " + Settings.logLines() + (Settings.logLines() == 1 ? " Line" : " Lines") + " Above The Last"); }

	@Inject(method = "layout", at = @At("TAIL"))
	private void spdcoop$place(CallbackInfo ci) { height = new Rows(width).space(height).row(spdcoop$history).bottom(); }
}
