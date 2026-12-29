package spdcoop.server.headless.mixin;

import spdcoop.realtime.RtHero;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import spdcoop.server.PartyLoot;
import spdcoop.server.headless.Stage;

/** In a run with others an enemy drops more, by the rule of {@link PartyLoot}: all but weapons and armor. The chance of the
 *  drop itself does not grow; the enemy still drops, or does not, as it always would. Only this floor's own roll is
 *  redirected: what a ring or an enchantment adds on top stays as it is. */
@Mixin(Mob.class)
abstract class PartyLootMixin {
	/** The enemy's own drop, made by the enemy's own rules, with the party's share dropped beside it. */
	@Redirect(method = "rollToDropLoot", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/mobs/Mob;createLoot()Lcom/shatteredpixel/shatteredpixeldungeon/items/Item;"))
	private Item spdcoop$createLoot(Mob self) {
		Item loot = self.createLoot();
		if (loot == null || Stage.party == null) return loot;
		if (!PartyLoot.grows(loot)) return loot;
		int living = 0;
		for (Hero h : Stage.party.get()) {
			if (h.isAlive() && !((RtHero) h).spdcoop$afk()) living++;
		}
		for (Item more : PartyLoot.beside(loot, living)) Dungeon.level.drop(more, self.pos).sprite.drop();
		return loot;
	}
}