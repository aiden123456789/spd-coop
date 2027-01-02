package spdcoop.realtime.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import spdcoop.realtime.Sentinel;

/** The same where it is described. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoMob$MobTitle")
abstract class NoBarInWindowMixin {
	@WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;hasProp(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char$Property;)Z"))
	private boolean spdcoop$thing(Char c, Char.Property what, Operation<Boolean> rules) { return Sentinel.unbreakable(c) || rules.call(c, what); }
}
