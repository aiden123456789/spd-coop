package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.UnstableSpellbook;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The same as {@link SpellbookReadsMixin} for whoever left the game while the book asked which scroll to read. */
@Mixin(UnstableSpellbook.ExploitHandler.class)
abstract class SpellbookLateReadMixin {
	@Redirect(method = "act", at = @At(value = "FIELD", target = "Lcom/shatteredpixel/shatteredpixeldungeon/items/scrolls/Scroll;talentChance:F", opcode = Opcodes.PUTFIELD))
	private void spdcoop$counts(Scroll scroll, float none) { scroll.talentChance = 1; }
}
