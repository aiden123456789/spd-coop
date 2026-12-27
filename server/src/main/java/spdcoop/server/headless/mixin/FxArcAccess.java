package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.watabou.utils.PointF;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Where one arc of a lightning goes. */
@Mixin(Lightning.Arc.class)
public interface FxArcAccess {
	@Accessor("start") PointF spdcoop$start();
	@Accessor("end") PointF spdcoop$end();
}
