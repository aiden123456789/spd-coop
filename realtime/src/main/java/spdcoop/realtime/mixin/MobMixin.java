package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.realtime.Combat;
import spdcoop.realtime.RtMob;
import spdcoop.realtime.logic.AttackGate;

@Mixin(Mob.class)
public abstract class MobMixin implements RtMob {
	@Unique private final AttackGate spdcoop$gate = new AttackGate();

	@Unique private float spdcoop$lastTurn = Float.NaN;
	@Unique private java.util.Map<String, double[]> spdcoop$carry;

	@Override public AttackGate spdcoop$gate() { return spdcoop$gate; }
	@Unique private float spdcoop$turnSeconds = 1f;
	@Override public float spdcoop$turnSeconds() { return spdcoop$turnSeconds; }
	@Override public void spdcoop$turnSeconds(float s) { spdcoop$turnSeconds = s; }
	@Override public float spdcoop$lastTurn() { return spdcoop$lastTurn; }
	@Override public void spdcoop$lastTurn(float t) { spdcoop$lastTurn = t; }
	@Override public double[] spdcoop$carry(String field) {
		if (spdcoop$carry == null) spdcoop$carry = new java.util.HashMap<>();
		return spdcoop$carry.computeIfAbsent(field, k -> new double[1]);
	}

	/** Melee hits land at the start of the swing, as in the online version. */
	@Redirect(method = "doAttack", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/sprites/CharSprite;attack(I)V"))
	private void spdcoop$swingSprite(CharSprite sprite, int cell) {
		Combat.swingSprite(sprite, cell, (Mob) (Object) this);
	}
}
