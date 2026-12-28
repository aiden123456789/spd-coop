package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.ImpStatue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.QuestRewards;
import spdcoop.server.headless.Stage;

/** Every hero takes something of their own out of the Imp's vault, and the one statue in it counts for all of them. */
@Mixin(EscapeCrystal.class)
abstract class VaultLeftMixin {
	@Inject(method = "leaveVault", at = @At("HEAD"))
	private void spdcoop$left(Item preserve, int score, CallbackInfo ci) {
		if (Stage.rewards != null) Stage.rewards.leavesVault(Dungeon.hero);
	}

	@Redirect(method = "execute", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Belongings;getItem(Ljava/lang/Class;)Lcom/shatteredpixel/shatteredpixeldungeon/items/Item;"))
	private Item spdcoop$statue(Belongings mine, Class<Item> kind) {
		Item item = mine.getItem(kind);
		return item == null && (Class<?>) kind == ImpStatue.class && Stage.rewards != null && QuestRewards.statueFound() ? new ImpStatue() : item;
	}
}
