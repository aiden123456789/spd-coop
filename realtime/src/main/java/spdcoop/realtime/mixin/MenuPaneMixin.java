package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.ui.DangerIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.MenuPane;
import com.watabou.noosa.ui.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.realtime.ui.AttackModeButton;

@Mixin(MenuPane.class)
public abstract class MenuPaneMixin {
	@Shadow private DangerIndicator danger;

	/** The switch-enemy count drops below the attack-mode button instead of sitting right under the menu row. */
	@Redirect(method = "layout", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/ui/DangerIndicator;setPos(FF)Lcom/watabou/noosa/ui/Component;"))
	private Component spdcoop$belowModeButton(DangerIndicator self, float x, float y) {
		// setPos also lays the tag out again, so the icon and count follow the move
		return self.setPos(x, y + AttackModeButton.HEIGHT + 1);
	}
}