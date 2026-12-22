package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Waterskin.class)
public interface WaterskinAccess {
	@Accessor("volume") int spdcoop$volume();
	@Accessor("volume") void spdcoop$volume(int drops);
}
