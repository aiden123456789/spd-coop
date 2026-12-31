package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Cleanse;
import java.util.ArrayList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The spell is for all allies in sight. The game only looks for creatures among them. */
@Mixin(Cleanse.class)
abstract class CleanseMixin {
	@ModifyVariable(method = "onCast", ordinal = 0, at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/abilities/cleric/PowerOfMany;getPoweredAlly()Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;"))
	private ArrayList<Char> spdcoop$players(ArrayList<Char> affected) {
		for (Char c : Actor.chars()) if (c instanceof Hero && c.isAlive() && Dungeon.level.heroFOV[c.pos] && !affected.contains(c)) affected.add(c);
		return affected;
	}
}
