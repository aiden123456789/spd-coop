package spdcoop.shopkeeper.mixin;

import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.ImpShopRoom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Floor 20 keeps its shop in a private field instead of a room list. */
@Mixin(CityBossLevel.class)
public interface CityBossAccess {
	@Accessor("impShop") ImpShopRoom spdcoop$shop();
}
