package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import java.util.HashSet;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.realtime.Owners;

/** The mage's elemental blast makes their own guardian stronger. */
@Mixin(targets = "com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.mage.ElementalBlast$1")
abstract class OwnGuardianBlastMixin {
	@Redirect(method = "call", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lcom/shatteredpixel/shatteredpixeldungeon/levels/Level;mobs:Ljava/util/HashSet;"))
	private HashSet<Mob> spdcoop$mine(Level level) { return Owners.mineOf(level.mobs); }
}
