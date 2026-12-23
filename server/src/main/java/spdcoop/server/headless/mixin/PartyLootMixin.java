package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.watabou.utils.Random;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.server.headless.Stage;

/** In a run with others, the potions and scrolls an enemy drops come in greater number: half a copy
 *  more for each living hero beyond the first, counted to five heroes at most, each whole copy sure
 *  and each half a chance. Gear, food and gold do not scale, and neither does the chance of the drop
 *  itself; the enemy still drops, or does not, as it always would. Only this floor's own roll is
 *  redirected: what a ring or an enchantment adds on top stays as it is. */
@Mixin(Mob.class)
abstract class PartyLootMixin {
	/** The enemy's own drop, made by the enemy's own rules, with the party's share dropped beside it. */
	@Redirect(method = "rollToDropLoot", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/mobs/Mob;createLoot()Lcom/shatteredpixel/shatteredpixeldungeon/items/Item;"))
	@SuppressWarnings("unchecked")
	private Item spdcoop$createLoot(Mob self) {
		Item loot = self.createLoot();
		if (loot == null || Stage.party == null) return loot;
		if (!(loot instanceof Potion) && !(loot instanceof Scroll)) return loot;
		int living = 0;
		for (Hero h : Stage.party.get()) {
			if (h.isAlive()) living++;
		}
		if (living <= 1) return loot;
		float extra = 0.5f * (Math.min(5, living) - 1);
		while (extra > 0) {
			if (Random.Float() < Math.min(extra, 1f)) {
				Dungeon.level.drop(Generator.random((Class<? extends Item>) loot.getClass()), self.pos).sprite.drop();
			}
			extra -= 1f;
		}
		return loot;
	}
}