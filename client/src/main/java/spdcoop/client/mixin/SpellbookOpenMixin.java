package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndClericSpells;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.client.NetGame;

/** Each side of the spellbook is a window of its own. */
@Mixin(WndClericSpells.class)
abstract class SpellbookOpenMixin {
	@Inject(method = "<init>", at = @At("TAIL"))
	private void spdcoop$open(HolyTome tome, Hero cleric, boolean info, CallbackInfo ci) { NetGame.book((Window) (Object) this); }
}
