package spdcoop.api;

import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * The ability of a subclass in a quickslot, a single move of a gladiator's combo, or the ability of the weapon that a duelist holds,
 * whichever that is at the time.
 */
public final class AbilitySlot extends Item implements KitSlot {
	/** The subclasses that have an ability to press a button for. */
	private static final Set<HeroSubClass> ABLE = EnumSet.of(HeroSubClass.BERSERKER, HeroSubClass.GLADIATOR, HeroSubClass.ASSASSIN, HeroSubClass.FREERUNNER,
			HeroSubClass.SNIPER, HeroSubClass.CHAMPION, HeroSubClass.MONK);
	private static final String BEGINS = "ability:";

	/** The move, or null for all that the ability button does. */
	public final Combo.ComboMove move;
	/** 1 for her weapon and 2 for a champion's second one, or else 0. */
	private final int hand;
	private int count = -1;
	private boolean ready;

	private AbilitySlot(Combo.ComboMove move) { this(move, 0); }

	private AbilitySlot(Combo.ComboMove move, int hand) {
		this.move = move;
		this.hand = hand;
		image = ItemSpriteSheet.SOMETHING; // the slot draws the icon over it
		defaultAction = "USE";
		unique = true;
		bones = false;
	}

	/** Whether this hero's subclass has an ability with a button. */
	public static boolean able(Hero h) { return h != null && h.subClass != null && ABLE.contains(h.subClass); }

	/** What that ability is called. */
	public static String title(Hero h) { return Messages.titleCase(h.subClass.title()) + " Ability"; }

	/** Everything of this kind that the hero could put into a slot. */
	public static List<AbilitySlot> all(Hero h) {
		List<AbilitySlot> out = new ArrayList<>();
		for (int i = 1; i <= 2; i++) if (h != null && holds(h, i)) out.add(new AbilitySlot(null, i));
		if (!able(h)) return out;
		out.add(new AbilitySlot(null));
		if (h.subClass == HeroSubClass.GLADIATOR) for (Combo.ComboMove m : Combo.ComboMove.values()) out.add(new AbilitySlot(m));
		return out;
	}

	/** The slot for this weapon if a duelist has it in one of her hands, or null. */
	public static AbilitySlot of(Hero h, Item weapon) {
		for (int i = 1; i <= 2; i++) if (h != null && weapon != null && holds(h, i) && weapon(h, i) == weapon) return new AbilitySlot(null, i);
		return null;
	}

	private static boolean holds(Hero h, int hand) { return h.heroClass == HeroClass.DUELIST && (hand == 1 || h.subClass == HeroSubClass.CHAMPION); }

	/** What she has in that hand, if it has an ability, or null. */
	private static MeleeWeapon weapon(Hero h, int hand) {
		return (hand == 1 ? h.belongings.weapon() : h.belongings.secondWep()) instanceof MeleeWeapon w && MeleeWeapon.AC_ABILITY.equals(w.defaultAction()) ? w : null;
	}

	/** Whether it is all that the subclass can do. */
	boolean whole() { return hand == 0 && move == null; }

	/** The weapon whose ability this is now, or null. */
	MeleeWeapon weapon() { return hand == 0 || Dungeon.hero == null ? null : weapon(Dungeon.hero, hand); }

	/** The one that is kept as this, or null. */
	static AbilitySlot named(String id) {
		if (!id.startsWith(BEGINS)) return null;
		String name = id.substring(BEGINS.length());
		if (name.isEmpty()) return new AbilitySlot(null);
		if (name.equals("1") || name.equals("2")) return new AbilitySlot(null, Integer.parseInt(name));
		for (Combo.ComboMove m : Combo.ComboMove.values()) if (m.name().equals(name)) return new AbilitySlot(m);
		return null;
	}

	@Override public String id() { return BEGINS + (hand > 0 ? "" + hand : move == null ? "" : move.name()); }
	@Override public boolean has(Hero h) { return hand > 0 ? holds(h, hand) : move == null ? able(h) : h.subClass == HeroSubClass.GLADIATOR; }

	@Override
	public boolean changed(Hero h) {
		if (hand > 0) {
			MeleeWeapon w = weapon(h, hand);
			int now = w == null ? ItemSpriteSheet.WEAPON_HOLDER : w.image;
			MeleeWeapon.Charger c = h.buff(MeleeWeapon.Charger.class);
			int left = c == null ? 0 : c.charges;
			if (now == image && left == count) return false;
			image = now;
			count = left;
			return true;
		}
		Combo c = h.buff(Combo.class);
		int now = move == null ? 0 : ComboTag.count(h);
		boolean can = move == null ? ActionIndicator.action != null && !ComboTag.idle() : c != null && c.canUseMove(move);
		usesTargeting = can && move != null && move != Combo.ComboMove.PARRY && Range.leaps(h); // or else it is held ready, and not aimed
		if (now == count && can == ready) return false;
		count = now;
		ready = can;
		return true;
	}

	/** In the color of the move, and grey as long as it cannot be used. */
	@Override
	public HeroIcon icon() {
		if (hand > 0) return null; // the weapon itself
		HeroIcon icon = move != null ? new HeroIcon(COMBO) : new HeroIcon(Dungeon.hero.subClass);
		if (!ready) icon.hardlight(0x777777);
		else if (move != null) icon.hardlight(move.tintColor);
		return icon;
	}

	private static final ActionIndicator.Action COMBO = new ActionIndicator.Action() {
		@Override public String actionName() { return ""; }
		@Override public int actionIcon() { return HeroIcon.COMBO; }
		@Override public int indicatorColor() { return 0; }
		@Override public void doAction() {}
	};

	@Override
	public void execute(Hero hero) {
		changed(hero);
		if (hand > 0) {
			MeleeWeapon w = weapon(hero, hand);
			if (w == null) no("You have no weapon there.");
			else w.execute(hero);
			return;
		}
		if (move == null) {
			ActionIndicator.Action a = ActionIndicator.action;
			if (a == null) no("Your class ability is not ready.");
			else if (!HeroControls.get().ability(a)) a.doAction();
			return;
		}
		if (ready) hero.buff(Combo.class).useMove(move); // with a host that is passed on to it
		else no(count >= move.comboReq ? "You have used " + name() + " in this combo already." : name() + " needs a combo of " + move.comboReq + ". You have " + count + ".");
	}

	private static void no(String why) {
		GLog.w(why);
		Feel.refused.run();
	}

	@Override public void execute(Hero hero, String action) { execute(hero); }
	@Override public ArrayList<String> actions(Hero hero) { return new ArrayList<>(List.of(defaultAction)); }
	@Override public String actionName(String action, Hero hero) { return "USE"; }
	@Override public int targetingPos(Hero user, int dst) { return dst; }
	@Override public String name() { return hand > 0 ? hand == 1 ? "Weapon Ability" : "Second Weapon Ability" : move == null ? title(Dungeon.hero) : Messages.titleCase(move.title()); }
	@Override public String desc() { return hand > 0 ? weapon() == null ? "The ability of the weapon you hold." : weapon().info() : move == null ? Dungeon.hero.subClass.shortDesc() : move.desc(Math.max(0, count)); }
	@Override public String info() { return desc(); }
	@Override public boolean isUpgradable() { return false; }
	@Override public boolean isIdentified() { return true; }
	@Override public boolean isSimilar(Item item) { return item == this; }
	@Override public Item virtual() { return null; }
	@Override public boolean keptThroughLostInventory() { return true; }
	/** The hits so far, of those it takes. */
	@Override public String status() { return hand > 0 ? weapon() == null ? null : weapon().status() : move == null ? null : Math.max(0, count) + "/" + move.comboReq; }
}
