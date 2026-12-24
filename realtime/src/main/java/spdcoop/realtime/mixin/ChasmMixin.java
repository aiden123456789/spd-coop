package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import java.util.Map;
import java.util.WeakHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.SoundCue;
import spdcoop.realtime.logic.EdgeGate;

/**
 * Walking up to a chasm just stops there. The question whether to jump comes when the player keeps
 * walking at it, or tries again and again.
 */
@Mixin(Chasm.class)
abstract class ChasmMixin {
	@Unique private static final Map<Hero, EdgeGate> spdcoop$gates = new WeakHashMap<>();

	@Inject(method = "heroJump", at = @At("HEAD"), cancellable = true)
	private static void spdcoop$onlyIfMeant(Hero hero, CallbackInfo ci) {
		if (RealTime.active() && !spdcoop$gates.computeIfAbsent(hero, h -> new EdgeGate()).tried(hero.pos, RealTime.real())) ci.cancel();
	}

	/** Whoever falls like a feather does not hit the ground. */
	@Inject(method = "heroLand", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/scenes/PixelScene;shake(FF)V"))
	private static void spdcoop$landed(CallbackInfo ci) { SoundCue.play(SoundCue.FELL); }
}
