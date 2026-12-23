package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MagesStaff.class)
public interface StaffAccess {
	@Accessor("wand") Wand spdcoop$wand();
}
