package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.BodyForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.MindForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.SpiritForm;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.api.Trinities;

/** The spell of a form can also use what is assigned to it. */
@Mixin({BodyForm.class, MindForm.class, SpiritForm.class})
abstract class TrinityFormMixin {
	@Inject(method = "onCast", at = @At("HEAD"), cancellable = true)
	private void spdcoop$use(HolyTome tome, Hero hero, CallbackInfo ci) { if (Trinities.cast(tome, hero, (ClericSpell) (Object) this)) ci.cancel(); }
}
