package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.ui.RightClickMenu;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUseItem;
import java.util.ArrayList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.client.NetGame;

/** The item windows still describe an item in a network game, but offer nothing to do with it. */
@Mixin({WndUseItem.class, RightClickMenu.class})
abstract class ItemActionsMixin {
	@Redirect(method = "<init>*", at = @At(value = "INVOKE",
			target = "Lcom/shatteredpixel/shatteredpixeldungeon/items/Item;actions(Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;)Ljava/util/ArrayList;"))
	private ArrayList<String> spdcoop$noActions(Item item, Hero hero) {
		return NetGame.active() ? new ArrayList<>() : item.actions(hero);
	}
}
