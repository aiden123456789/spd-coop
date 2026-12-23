package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.watabou.noosa.ui.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.base.ui.Rows;
import spdcoop.client.ChatLog;

/** How many lines of the chat are kept, at the end of Interface Settings. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings$UITab", priority = 1100)
abstract class ChatHistoryMixin extends Component {
	@Unique private OptionSlider spdcoop$history;

	@Inject(method = "createChildren", at = @At("TAIL"))
	private void spdcoop$history(CallbackInfo ci) {
		add(spdcoop$history = new OptionSlider("Chat History", "" + ChatLog.STEP, "" + ChatLog.STEP * ChatLog.MOST_STEPS, 1, ChatLog.MOST_STEPS) {
			@Override
			protected void onChange() {
				ChatLog.most(getSelectedValue() * ChatLog.STEP);
				spdcoop$name();
			}
		});
		spdcoop$history.setSelectedValue(ChatLog.most() / ChatLog.STEP);
		spdcoop$name();
	}

	@Unique
	private void spdcoop$name() { Rows.name(spdcoop$history, "Chat History: " + ChatLog.most() + " Lines"); }

	@Inject(method = "layout", at = @At("TAIL"))
	private void spdcoop$place(CallbackInfo ci) { height = new Rows(width).space(height).row(spdcoop$history).bottom(); }
}
