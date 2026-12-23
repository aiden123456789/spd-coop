package spdcoop.base.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndTabbed$Tab")
public interface TabAccess {
	@Accessor("selected") boolean spdcoop$selected();
}
