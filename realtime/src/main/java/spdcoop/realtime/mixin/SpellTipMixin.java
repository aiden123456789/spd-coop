package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.windows.WndClericSpells;
import org.spongepowered.asm.mixin.Mixin;
import spdcoop.api.Tipped;

/** What a spell does comes up for a controller as it does for a mouse. */
@Mixin(WndClericSpells.SpellButton.class)
abstract class SpellTipMixin implements Tipped {}
