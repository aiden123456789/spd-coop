package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.UnstableSpellbook;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Reading from the Unstable Spellbook counts as using the scroll it gives, for every talent that goes by that. So Recall
 * Inscription can bring it back. The original sets the chance of it to nothing just before; this comes last, right before the reading.
 */
@Mixin(UnstableSpellbook.class)
abstract class SpellbookReadsMixin {
	@Inject(method = "checkForArtifactProc", at = @At("HEAD"))
	private void spdcoop$counts(Hero user, Scroll scroll, CallbackInfo ci) { scroll.talentChance = 1; }
}
