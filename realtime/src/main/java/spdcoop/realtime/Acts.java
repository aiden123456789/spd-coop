package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import java.util.Map;
import java.util.WeakHashMap;
import spdcoop.realtime.logic.Move;

/** Notes what everyone does, for the list of moves in a fight. */
public final class Acts {
	/** Holds the creatures themselves, since a blow may have been their last. {@code target} may be null. {@code item} goes by the name its user sees, or is empty. */
	public record Act(Char by, Move what, Char target, int damage, int icon, String item) {}
	private record Use(Move what, String item) {}

	/** What a hero began with an item. It counts once it takes time: aiming can still be called off. */
	private static final Map<Hero, Use> USES = new WeakHashMap<>();
	/** Set while somebody strikes, until damage is dealt. */
	private static Char striking;

	private Acts() {}

	private static void add(Char by, Move what, Char target, int damage, int icon, String item) {
		if (RealTime.active()) RealTime.act(new Act(by, what, target, damage, icon, item));
	}

	public static void stepped(Char c) {
		if (c instanceof Hero h) USES.remove(h);
		add(c, Move.STEP, null, 0, -1, "");
	}

	/** Damage from a strike, a shot or a spell. */
	static void hit(Char by, Char hurt, int damage, int icon) {
		if (by instanceof Hero h) USES.remove(h);
		if (by == striking) striking = null;
		add(by, Move.HIT, hurt, damage, icon, "");
	}

	public static void strikes(Char by) { striking = by; }

	/** The strike is over. One that did no harm was dodged, or stopped by armour. */
	public static void struck(Char by, Char at, boolean landed) {
		if (striking != by) return;
		striking = null;
		if (by instanceof Hero h) USES.remove(h);
		if (landed) add(by, Move.HIT, at, 0, -1, "");
		else if (!at.isInvulnerable(by.getClass())) add(by, Move.MISS, at, 0, -1, "");
	}

	public static void begins(Hero h, Item item, String action) {
		if (RealTime.active() && item != null && action != null) USES.put(h, new Use(Move.ofItem(action), item.name()));
	}

	/** The player chose something else instead. */
	public static void forget(Hero h) { USES.remove(h); }

	/** The hero spent time on something that is neither a step nor a strike. */
	public static void spent(Hero h, boolean waiting) {
		Use u = USES.remove(h);
		HeroAction doing = h.curAction;
		if (u != null) add(h, u.what, null, 0, -1, u.item);
		else if (waiting) add(h, Move.WAIT, null, 0, -1, "");
		else if (doing instanceof HeroAction.OpenChest) add(h, Move.OPEN, null, 0, -1, "a chest");
		else if (doing instanceof HeroAction.Unlock) add(h, Move.UNLOCK, null, 0, -1, "a door");
	}
}
