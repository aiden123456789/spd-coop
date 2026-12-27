package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TimeStasis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.RealTime;

/** A boss loses sight of a hero who is out of time. It is not to forget the fight: it comes to where the hero is back. */
@Mixin(TimeStasis.class)
abstract class StasisEndsMixin extends Buff {
	@Inject(method = "detach", at = @At("TAIL"))
	private void spdcoop$fightOn(CallbackInfo ci) {
		if (!RealTime.active() || !(target instanceof Hero) || !target.isAlive()) return;
		for (Mob m : Dungeon.level.mobs.toArray(new Mob[0]))
			if (m.alignment == Char.Alignment.ENEMY && m.properties().contains(Char.Property.BOSS) && m.state == m.WANDERING) m.beckon(target.pos);
	}
}
