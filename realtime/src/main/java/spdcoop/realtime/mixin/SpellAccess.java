package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndClericSpells;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(WndClericSpells.SpellButton.class)
public interface SpellAccess {
	@Accessor("spell") ClericSpell spdcoop$spell();
}
