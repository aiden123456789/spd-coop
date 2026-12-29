package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.TengusMask;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.server.Loot;
import spdcoop.server.headless.Stage;

/** The game leaves a mask if whoever struck last has no subclass yet. In a run every hero without one gets theirs. */
@Mixin(Tengu.class)
abstract class OwnMasksMixin {
	@Inject(method = "die", at = @At("HEAD"))
	private void spdcoop$masks(Object cause, CallbackInfo ci) {
		if (Stage.rewards == null) return;
		for (Hero h : Stage.rewards.heroes()) {
			if (h != Dungeon.hero && h.subClass == HeroSubClass.NONE) Loot.give(h, new TengusMask(), ((Char) (Object) this).pos);
		}
	}

	@Redirect(method = "die", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/levels/Level;drop(Lcom/shatteredpixel/shatteredpixeldungeon/items/Item;I)Lcom/shatteredpixel/shatteredpixeldungeon/items/Heap;"))
	private Heap spdcoop$own(Level level, Item item, int cell) { return Loot.give(Dungeon.hero, item, cell); }
}
