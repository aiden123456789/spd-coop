package spdcoop.api;

import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy;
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
 * The ability of a subclass in a quickslot, a single move of a gladiator's combo, one of a monk's abilities, or the ability of the
 * weapon that a duelist holds, whichever that is at the time.
 */
public final class AbilitySlot extends Item implements KitSlot {
	/** The subclasses that have an ability to press a button for. A champion only trades weapons with hers, and holds down the one she wants for that. */
	private static final Set<HeroSubClass> ABLE = EnumSet.of(HeroSubClass.BERSERKER, HeroSubClass.GLADIATOR, HeroSubClass.ASSASSIN, HeroSubClass.FREERUNNER,
			HeroSubClass.SNIPER, HeroSubClass.MONK);
	private static final String BEGINS = "ability:";

	/** The move, or null for all that the ability button does. */
	public final Combo.ComboMove move;
	/** The ability of a monk, or null. */
	public final MonkEnergy.MonkAbility monk;
	/** 1 for her weapon and 2 for a champion's second one, or else 0. */
	private final int hand;
	private int count = -1;
	private boolean ready;

	private AbilitySlot() { this(null, null, 0); }

	private AbilitySlot(Combo.ComboMove move, MonkEnergy.MonkAbility monk, int hand) {
		this.move = move;
		this.monk = monk;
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

	/** All that the subclass of this hero can do, or null. It is no item, so it has to be shown beside the bag. */
	public static AbilitySlot own(Hero h) { return able(h) ? new AbilitySlot() : null; }

	/** What there is to choose from in the ability of the subclass. Empty if it does only one thing. */
	public static List<AbilitySlot> parts(Hero h) {
		List<AbilitySlot> out = new ArrayList<>();
		if (h == null) return out;
		if (h.subClass == HeroSubClass.GLADIATOR) for (Combo.ComboMove m : Combo.ComboMove.values()) out.add(new AbilitySlot(m, null, 0));
		if (h.subClass == HeroSubClass.MONK) for (MonkEnergy.MonkAbility m : MonkEnergy.MonkAbility.abilities) out.add(new AbilitySlot(null, m, 0));
		return out;
	}

	/** The slot for this weapon if a duelist has it in one of her hands, or null. */
	public static AbilitySlot of(Hero h, Item weapon) {
		for (int i = 1; i <= 2; i++) if (h != null && weapon != null && holds(h, i) && weapon(h, i) == weapon) return new AbilitySlot(null, null, i);
		return null;
	}

	private static boolean holds(Hero h, int hand) { return h.heroClass == HeroClass.DUELIST && (hand == 1 || h.subClass == HeroSubClass.CHAMPION); }

	/** What she has in that hand, if it has an ability, or null. */
	private static MeleeWeapon weapon(Hero h, int hand) {
		return (hand == 1 ? h.belongings.weapon() : h.belongings.secondWep()) instanceof MeleeWeapon w && MeleeWeapon.AC_ABILITY.equals(w.defaultAction()) ? w : null;
	}

	/** Whether it is all that the subclass can do. */
	public boolean whole() { return hand == 0 && move == null && monk == null; }

	/** Whether this is the ability of a weapon, and not of the subclass. */
	public boolean held() { return hand > 0; }

	/** The weapon whose ability this is now, or null. */
	public MeleeWeapon weapon() { return hand == 0 || Dungeon.hero == null ? null : weapon(Dungeon.hero, hand); }

	/** The one that is kept as this, or null. */
	static AbilitySlot named(String id) {
		if (!id.startsWith(BEGINS)) return null;
		String name = id.substring(BEGINS.length());
		if (name.isEmpty()) return new AbilitySlot();
		if (name.equals("1") || name.equals("2")) return new AbilitySlot(null, null, Integer.parseInt(name));
		for (Combo.ComboMove m : Combo.ComboMove.values()) if (m.name().equals(name)) return new AbilitySlot(m, null, 0);
		MonkEnergy.MonkAbility monk = monk(name);
		return monk == null ? null : new AbilitySlot(null, monk, 0);
	}

	/** What a monk's ability goes by in settings and between a window and its host. */
	public static String name(MonkEnergy.MonkAbility a) { return a.getClass().getSimpleName(); }

	/** The one with that name, or null. */
	public static MonkEnergy.MonkAbility monk(String name) {
		for (MonkEnergy.MonkAbility m : MonkEnergy.MonkAbility.abilities) if (name(m).equals(name)) return m;
		return null;
	}

	/** The same slot if she had traded her weapons, or itself. */
	static String traded(String id) { return id.equals(BEGINS + 1) ? BEGINS + 2 : id.equals(BEGINS + 2) ? BEGINS + 1 : id; }

	@Override public String id() { return BEGINS + (hand > 0 ? "" + hand : monk != null ? name(monk) : move == null ? "" : move.name()); }
	@Override public boolean has(Hero h) { return hand > 0 ? holds(h, hand) : monk != null ? h.subClass == HeroSubClass.MONK : move == null ? able(h) : h.subClass == HeroSubClass.GLADIATOR; }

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
		if (monk != null) {
			MonkEnergy e = h.buff(MonkEnergy.class);
			int left = e == null ? 0 : (int) e.energy;
			boolean can = e != null && monk.usable(e);
			if (left == count && can == ready) return false;
			count = left;
			ready = can;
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
		HeroIcon icon = picture();
		if (!ready) icon.hardlight(0x777777);
		return icon;
	}

	/** What the button for it looks like in the game, whether it can be used now or not. The moves have the color they have there. */
	public HeroIcon picture() {
		HeroIcon icon = new HeroIcon(new Picture(move != null ? HeroIcon.COMBO : monk != null ? HeroIcon.MONK_ABILITIES : icon(Dungeon.hero.subClass)));
		if (move != null) icon.hardlight(move.tintColor);
		if (monk != null) icon.hardlight(MONK[Math.min(MONK.length, monk.energyCost()) - 1]);
		return icon;
	}

	/** The symbol on the button of a subclass. */
	static int icon(HeroSubClass of) {
		return switch (of) {
			case BERSERKER -> HeroIcon.BERSERK;
			case GLADIATOR -> HeroIcon.COMBO;
			case ASSASSIN -> HeroIcon.PREPARATION;
			case FREERUNNER -> HeroIcon.MOMENTUM;
			case SNIPER -> HeroIcon.SNIPERS_MARK;
			case MONK -> HeroIcon.MONK_ABILITIES;
			default -> of.icon();
		};
	}

	/** The color of the button for it, as in the game. */
	public static int color(Hero h) {
		return switch (h.subClass) {
			case BERSERKER -> 0x660000;
			case GLADIATOR -> 0xDFDFDF;
			case MONK -> 0xA08840;
			default -> 0x444444;
		};
	}

	/** A monk's abilities all have the same picture, so each gets a color, by what it costs. */
	private static final int[] MONK = {0xFFFFFF, 0x66DDFF, 0x77FF77, 0xFFAA44, 0xDD88FF};

	private record Picture(int actionIcon) implements ActionIndicator.Action {
		@Override public String actionName() { return ""; }
		@Override public int indicatorColor() { return 0; }
		@Override public void doAction() {}
	}

	@Override
	public void execute(Hero hero) {
		changed(hero);
		if (hand > 0) {
			MeleeWeapon w = weapon(hero, hand);
			if (w == null) no("You have no weapon there.");
			else w.execute(hero);
			return;
		}
		if (monk != null) {
			if (!ready) no(count >= monk.energyCost() ? "You can't use " + name() + " again yet." : name() + " needs " + monk.energyCost() + " energy. You have " + count + ".");
			else HeroControls.get().monk(monk);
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
	@Override public String name() { return hand > 0 ? hand == 1 ? "Weapon Ability" : "Second Weapon Ability" : monk != null ? Messages.titleCase(monk.name()) : move == null ? title(Dungeon.hero) : Messages.titleCase(move.title()); }
	@Override public String desc() { return hand > 0 ? weapon() == null ? "The ability of the weapon you hold." : weapon().info() : monk != null ? monk.desc() : move == null ? Dungeon.hero.subClass.shortDesc() : move.desc(Math.max(0, count)); }
	@Override public String info() { return desc(); }
	@Override public boolean isUpgradable() { return false; }
	@Override public boolean isIdentified() { return true; }
	@Override public boolean isSimilar(Item item) { return item == this; }
	@Override public Item virtual() { return null; }
	@Override public boolean keptThroughLostInventory() { return true; }
	/** The hits so far, of those it takes, or the energy. */
	@Override public String status() { return hand > 0 ? weapon() == null ? null : weapon().status() : monk != null ? Math.max(0, count) + "/" + monk.energyCost() : move == null ? null : Math.max(0, count) + "/" + move.comboReq; }
}
