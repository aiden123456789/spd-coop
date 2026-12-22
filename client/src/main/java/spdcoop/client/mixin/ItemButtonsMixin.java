package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.client.NetGame;

/** The buttons under an item's description, and the ones a right click on it shows. */
@Mixin(targets = {"com.shatteredpixel.shatteredpixeldungeon.windows.WndUseItem$1", "com.shatteredpixel.shatteredpixeldungeon.ui.RightClickMenu$3"})
abstract class ItemButtonsMixin {
	@Redirect(method = "onClick", at = @At(value = "INVOKE",
			target = "Lcom/shatteredpixel/shatteredpixeldungeon/items/Item;execute(Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;Ljava/lang/String;)V"))
	private void spdcoop$ask(Item item, Hero hero, String action) {
		if (!NetGame.active() || !NetGame.use(item, action)) item.execute(hero, action);
	}
}
