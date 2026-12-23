package spdcoop.quickslots.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.quickslots.QuickSlotLabels;

/** Names the extra quickslots in Key Bindings, which would otherwise have no text for them. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndKeyBindings$BindingItem")
public abstract class WndKeyBindingsMixin {

	@Redirect(method = "<init>",
			at = @At(value = "INVOKE",
					target = "Lcom/shatteredpixel/shatteredpixeldungeon/messages/Messages;get(Ljava/lang/Class;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"))
	private String spdcoop$label(Class<?> owner, String key, Object... args) {
		return QuickSlotLabels.get(owner, key, args);
	}
}