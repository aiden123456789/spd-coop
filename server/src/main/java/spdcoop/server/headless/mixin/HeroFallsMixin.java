package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.Reviving;
import spdcoop.server.headless.Stage;

/** In solo play a hero's death ends the game. With others in it the hero falls, and may get up again. */
@Mixin(Hero.class)
abstract class HeroFallsMixin {
	/** The game looks for an ankh on the hero whose turn it is. A bomb or a gas can take another one. */
	@Inject(method = "die", at = @At("HEAD"), cancellable = true)
	private void spdcoop$own(Object cause, CallbackInfo ci) {
		Hero me = (Hero) (Object) this;
		if (Stage.mourner == null) return;
		if (Stage.mourner.down(me)) {
			ci.cancel();
		} else if (Dungeon.hero != me && Stage.turn != null) {
			Stage.turn.accept(me, () -> me.die(cause));
			ci.cancel();
		} else if (Stage.mourner.waits(me, cause)) {
			ci.cancel();
		}
	}

	/** After the ankhs, and instead of revealing the floor, scattering the bag and deleting the save. */
	@Inject(method = "die", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/Actor;fixTime()V"), cancellable = true)
	private void spdcoop$fall(Object cause, CallbackInfo ci) {
		if (Stage.mourner == null) return;
		Reviving.fall((Hero) (Object) this);
		Stage.mourner.fallen((Hero) (Object) this, cause);
		ci.cancel();
	}

	/** An ankh without a blessing asks what to keep. Until that is answered the hero lies there. */
	@Inject(method = "die", at = @At("RETURN"))
	private void spdcoop$ask(Object cause, CallbackInfo ci) {
		Hero me = (Hero) (Object) this;
		if (Stage.mourner != null && me.HP <= 0 && !Stage.mourner.down(me)) Stage.mourner.dying(me);
	}
}
