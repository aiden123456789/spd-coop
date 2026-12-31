package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy;
import spdcoop.api.AbilitySlot;
import spdcoop.api.SpellKind;
import spdcoop.api.SpellSlot;
import spdcoop.dropamount.DropAmount;
import spdcoop.realtime.MonkMoves;
import spdcoop.net.Messages;

/**
 * What a player may tell their hero to do besides walking and fighting. Each checks that a window
 * would have offered it, since what a client sends cannot be trusted. Call them with that hero current.
 */
final class Orders {
	private Orders() {}

	static void use(Hero h, Messages.UseItem x) {
		Item item = Carried.find(h, x.itemId());
		if (item instanceof HolyTome tome && x.action().startsWith(SpellSlot.ACTION)) {
			ClericSpell spell = SpellKind.named(x.action().substring(SpellSlot.ACTION.length()));
			if (spell != null && (!h.belongings.lostInventory() || tome.keptThroughLostInventory())) SpellSlot.cast(tome, h, spell);
			return;
		}
		if (item == null || !item.actions(h).contains(x.action())) return; // used up, or never there
		if (h.belongings.lostInventory() && !item.keptThroughLostInventory()) return;
		if (x.amount() > 0 && x.action().equals(Item.AC_DROP) && DropAmount.drop(h, item, x.amount())) return;
		item.execute(h, x.action());
	}

	static void order(Hero h, Messages.Order x) {
		switch (x.what()) {
			case Messages.Order.SEARCH -> h.search(true);
			case Messages.Order.ABILITY -> {
				if (x.name().startsWith(Messages.Order.COMBO)) {
					Combo c = h.buff(Combo.class);
					for (Combo.ComboMove m : Combo.ComboMove.values()) if (c != null && m.name().equals(x.name().substring(Messages.Order.COMBO.length())) && c.canUseMove(m)) {
						c.useMove(m);
						return;
					}
					GLog.w("Your combo is over."); // since they pressed it
					return;
				}
				if (x.name().startsWith(Messages.Order.MONK)) {
					MonkEnergy.MonkAbility a = AbilitySlot.monk(x.name().substring(Messages.Order.MONK.length()));
					if (a != null) MonkMoves.use(a);
					return;
				}
				for (Buff b : new ArrayList<>(h.buffs())) {
					if (b instanceof ActionIndicator.Action a && b.getClass().getName().equals(x.name())) {
						a.doAction();
						return;
					}
				}
			}
			default -> { }
		}
	}

	static void talent(Hero h, String name) {
		for (int i = 0; i < h.talents.size(); i++) {
			for (Talent t : h.talents.get(i).keySet()) {
				if (!t.name().equals(name)) continue;
				if (h.isAlive() && h.talentPointsAvailable(i + 1) > 0 && h.pointsInTalent(t) < t.maxPoints()) h.upgradeTalent(t);
				return;
			}
		}
	}

	static void slot(Hero h, int slot, int itemId) {
		if (slot < 0 || slot >= QuickSlot.SIZE) return;
		Item item = itemId == 0 ? null : Carried.find(h, itemId);
		if (itemId == 0) Dungeon.quickslot.clearSlot(slot);
		else if (item != null && item.defaultAction() != null) Dungeon.quickslot.setSlot(slot, item);
	}
}
