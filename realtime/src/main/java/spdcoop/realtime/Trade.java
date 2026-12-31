package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import spdcoop.api.AbilitySlot;
import spdcoop.api.HeroControls;

/** A champion who holds down the quickslot of her second weapon strikes with that one from then on, and the other becomes the second. */
public final class Trade {
	private Trade() {}

	/** True if that is what holding down this slot has done. */
	public static boolean held(Item item) {
		Hero h = Dungeon.hero;
		if (h == null || !h.isAlive() || h.subClass != HeroSubClass.CHAMPION) return false;
		Item w = item instanceof AbilitySlot a ? a.weapon() : item;
		MeleeWeapon.Charger c = h.buff(MeleeWeapon.Charger.class);
		if (!(w instanceof MeleeWeapon) || c == null || w != h.belongings.secondWep()) return false;
		if (!HeroControls.get().ability(c)) {
			if (h.ready) c.doAction();
			else { // as soon as she is free
				if (ActionIndicator.action != c) ActionIndicator.setAction(c);
				QuickKeys.key(QuickKeys.ABILITY, true);
				QuickKeys.key(QuickKeys.ABILITY, false);
			}
		}
		GLog.i(Messages.titleCase(w.name()) + " is your main weapon now.");
		return true;
	}
}
