package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.audio.Sample;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.server.headless.Stage;

/** The red flash and the warning sound of a heavy blow are for the player who was hit, and for nobody else. */
@Mixin(Hero.class)
abstract class OwnPainMixin {
	@Redirect(method = "damage", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/GameScene;flash(I)V"))
	private void spdcoop$flash(int color) { Stage.privately((Hero) (Object) this, () -> GameScene.flash(color)); }

	@Redirect(method = "damage", at = @At(value = "INVOKE", target = "Lcom/watabou/noosa/audio/Sample;play(Ljava/lang/Object;F)J"))
	private long spdcoop$warn(Sample sample, Object id, float volume) {
		Stage.privately((Hero) (Object) this, () -> sample.play(id, volume));
		return -1;
	}
}
