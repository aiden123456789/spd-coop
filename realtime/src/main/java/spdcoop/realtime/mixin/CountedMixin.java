package spdcoop.realtime.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FireImbue;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ToxicImbue;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sai;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import spdcoop.realtime.TurnsLeft;

/**
 * These keep count themselves, in parts of a turn when a turn or a resistance is not whole. Their icons left the
 * part out, and showed 0 for a turn that had begun.
 */
@Mixin({Poison.class, Burning.class, Ooze.class, ToxicImbue.class, FireImbue.class, Combo.class, Blocking.BlockBuff.class,
		Sai.ComboStrikeTracker.class, Swiftthistle.TimeBubble.class, TimekeepersHourglass.timeFreeze.class})
abstract class CountedMixin extends Buff {
	@ModifyExpressionValue(method = "iconTextDisplay", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD))
	private float spdcoop$whole(float left) { return TurnsLeft.counts() ? TurnsLeft.whole(left) : left; }
}
