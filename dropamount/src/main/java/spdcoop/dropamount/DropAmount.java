package spdcoop.dropamount;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.Game;

/** Dropping part of a stack. */
public final class DropAmount {
	private DropAmount() {}

	/** Opens the amount window for a stack. False if there is nothing to choose or no window to open. */
	public static boolean ask(Hero hero, Item item) {
		if (item.quantity() < 2 || hero != Dungeon.hero || !hero.belongings.backpack.contains(item)) return false;
		if (!(Game.scene() instanceof GameScene)) return false; // no screen: bots and the server
		GameScene.show(new WndDropAmount(hero, item));
		return true;
	}

	/** From 1 to the whole stack, going round at the ends: one below 1 is everything. */
	public static int wrap(int wanted, int stack) { return wanted < 1 ? stack : wanted > stack ? 1 : wanted; }

	/**
	 * Drops {@code amount} of a stack at the hero's feet for the usual one turn. More than the
	 * stack holds drops all of it. Needs no window, so a server can call it for a remote player.
	 *
	 * @return false if the hero cannot drop it: dead, no longer carrying it, or an amount below 1
	 */
	public static boolean drop(Hero hero, Item item, int amount) {
		if (amount < 1 || !hero.isAlive() || !hero.belongings.backpack.contains(item)) return false;
		if (amount >= item.quantity()) {
			item.doDrop(hero);
			return true;
		}
		// Split first and let the smaller stack drop itself: some items do more than fall, and
		// they count how many of themselves did.
		Item part = item.split(amount);
		if (part == null) return false;
		// A thrown weapon split off a stack wears that stack down until it lands. This one is given away.
		if (part instanceof MissileWeapon m) m.parent = null;
		part.doDrop(hero);
		Item.updateQuickslot();
		return true;
	}
}
