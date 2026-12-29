package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.client.NetGame;

/** The same from the menu of a right click on a spell. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndClericSpells$SpellButton$1")
abstract class SpellMenuMixin {
	@Redirect(method = "onSelect", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/spells/ClericSpell;onCast(Lcom/shatteredpixel/shatteredpixeldungeon/items/artifacts/HolyTome;Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;)V"))
	private void spdcoop$cast(ClericSpell spell, HolyTome tome, Hero hero) { if (!NetGame.spell(spell, false)) spell.onCast(tome, hero); }

	/** The host has a tome of its own to set. Setting this one as well shows it at once. */
	@Redirect(method = "onSelect", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/items/artifacts/HolyTome;setQuickSpell(Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/spells/ClericSpell;)V"))
	private void spdcoop$quick(HolyTome tome, ClericSpell spell) {
		NetGame.spell(spell, true);
		tome.setQuickSpell(spell);
	}
}
