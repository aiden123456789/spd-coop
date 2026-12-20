package spdcoop.testkit.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import java.util.HashSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Opens the turn queue to the test kit. */
@Mixin(Actor.class)
public interface ActorAccess {
	@Accessor("time") float spdcoop$time();
	@Accessor("time") void spdcoop$time(float time);
	@Invoker("act") boolean spdcoop$act();

	@Accessor("all") static HashSet<Actor> spdcoop$all() { throw new AssertionError(); }
	@Accessor("now") static void spdcoop$now(float now) { throw new AssertionError(); }
	@Accessor("current") static void spdcoop$current(Actor actor) { throw new AssertionError(); }
}
