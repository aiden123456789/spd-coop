package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bee;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Honeypot;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.watabou.utils.Reflection;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import spdcoop.dropamount.DropAmount;
import spdcoop.server.headless.Stage;

/** Dropping part of a stack, on every stackable thing the game can generate. */
final class DropCheck {
	interface Report { void check(String name, boolean ok, String detail); }
	/** A fresh floor with one hero on it. */
	interface Floors { Hero open(); }

	private DropCheck() {}

	static void run(Report r, Floors floors) {
		Hero hero = floors.open();
		Set<Class<?>> kinds = new LinkedHashSet<>();
		for (Generator.Category c : Generator.Category.values()) if (c.classes != null) kinds.addAll(List.of(c.classes));
		int tested = 0;
		List<String> bad = new ArrayList<>();
		for (Class<?> k : kinds) {
			if (!Item.class.isAssignableFrom(k) || k == Gold.class) continue; // gold is a counter, never a stack in the bag
			Item stack = (Item) Reflection.newInstance(k);
			if (stack == null || !stack.stackable) continue;
			tested++;
			String wrong = twoOfThree(hero, stack);
			if (wrong != null) bad.add(k.getSimpleName() + ": " + wrong);
		}
		r.check("any stack can be split when dropped, and picked up whole again", tested > 40 && bad.isEmpty(), tested + " kinds " + bad);
		limits(r, hero);
		pots(r, hero);
	}

	/** Null if dropping 2 of 3 and taking them back behaves. */
	private static String twoOfThree(Hero hero, Item stack) {
		clear(hero);
		int whole = 3;
		stack.quantity(whole);
		if (!stack.collect(hero.belongings.backpack)) return "could not carry it";
		if (!DropAmount.drop(hero, stack, 2)) return "refused";
		Heap h = Dungeon.level.heaps.get(hero.pos);
		Item part = h == null ? null : h.peek();
		if (part == null || part == stack) return "nothing separate on the floor";
		if (part.quantity() != 2 || stack.quantity() != 1) return "floor " + part.quantity() + ", bag " + stack.quantity();
		if (part instanceof MissileWeapon m && m.parent != null) return "still tied to the old stack";
		if (!hero.belongings.backpack.contains(stack)) return "the rest left the bag";
		if (!h.pickUp().doPickUp(hero)) return "could not pick it up";
		return stack.quantity() == whole ? null : "came back as " + stack.quantity();
	}

	private static void limits(Report r, Hero hero) {
		clear(hero);
		Item potions = new PotionOfHealing().quantity(3);
		potions.collect(hero.belongings.backpack);
		boolean none = !DropAmount.drop(hero, potions, 0) && !DropAmount.drop(hero, potions, -4) && potions.quantity() == 3
				&& Dungeon.level.heaps.get(hero.pos) == null;
		boolean stranger = !DropAmount.drop(hero, new PotionOfHealing().quantity(3), 1);
		boolean all = DropAmount.drop(hero, potions, 99) && !hero.belongings.backpack.contains(potions)
				&& Dungeon.level.heaps.get(hero.pos).peek().quantity() == 3;
		r.check("drop amounts are kept in range and nothing is copied", none && stranger && all, "");
		r.check("the amount goes round at both ends", DropAmount.wrap(0, 5) == 5 && DropAmount.wrap(6, 5) == 1 && DropAmount.wrap(3, 5) == 3, "");
		boolean again = !DropAmount.drop(hero, potions, 1);
		r.check("a stack that is gone cannot be dropped again", again, "");
	}

	/** Two bees, two broken pots, one dropped: exactly one bee should go with it. */
	private static void pots(Report r, Hero hero) {
		clear(hero);
		Item pots = new Honeypot.ShatteredPot().quantity(2);
		pots.collect(hero.belongings.backpack);
		List<Bee> bees = new ArrayList<>();
		for (int i = 0; i < 2; i++) {
			Bee b = new Bee();
			b.spawn(5);
			b.setPotInfo(-1, hero);
			b.pos = hero.pos + 1 + i;
			Dungeon.level.mobs.add(b);
			Stage.dress(b);
			Actor.add(b);
			bees.add(b);
		}
		DropAmount.drop(hero, pots, 1);
		int moved = 0;
		for (Bee b : bees) if (b.potPos() == hero.pos) moved++;
		r.check("dropping one broken pot of two moves one bee", moved == 1, moved + " moved");
	}

	private static void clear(Hero hero) {
		hero.belongings.backpack.items.clear();
		Dungeon.level.heaps.remove(hero.pos);
	}
}
