package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.Key;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.realtime.SoundCue;

/** Other things share the sounds of a dewdrop and of a key. */
@Mixin({Dewdrop.class, Key.class})
abstract class PickedUpCueMixin {
	@Inject(method = "doPickUp", at = @At(value = "INVOKE", target = "Lcom/watabou/noosa/audio/Sample;play(Ljava/lang/Object;)J"))
	private void spdcoop$cue(Hero hero, int pos, CallbackInfoReturnable<Boolean> cir) { SoundCue.play((Object) this instanceof Key ? SoundCue.KEY : SoundCue.DEW); }
}
