package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfPrismaticImage;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import java.util.HashSet;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.realtime.Owners;

/** Every hero can have a prismatic image. In the game the scroll heals the one there is. */
@Mixin(ScrollOfPrismaticImage.class)
abstract class OwnImageMixin {
	@Redirect(method = "doRead", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lcom/shatteredpixel/shatteredpixeldungeon/levels/Level;mobs:Ljava/util/HashSet;"))
	private HashSet<Mob> spdcoop$mine(Level level) { return Owners.mineOf(level.mobs); }
}
