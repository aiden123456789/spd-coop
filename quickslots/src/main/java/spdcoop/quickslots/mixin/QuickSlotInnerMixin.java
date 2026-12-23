package spdcoop.quickslots.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.quickslots.QuickSlotLabels;

/** The item inside a quickslot has a hover text of its own, which needs the extra slots' names too. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton$1")
public abstract class QuickSlotInnerMixin {

	@Redirect(method = "hoverText",
			at = @At(value = "INVOKE",
					target = "Lcom/shatteredpixel/shatteredpixeldungeon/messages/Messages;get(Ljava/lang/Class;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"))
	private String spdcoop$label(Class<?> owner, String key, Object... args) {
		return QuickSlotLabels.get(owner, key, args);
	}
}
