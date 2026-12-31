package spdcoop.api;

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

/** The ability of a subclass in a quickslot, or a single move of a gladiator's combo. */
public final class AbilitySlot extends Item implements KitSlot {
	/** The subclasses that have an ability to press a button for. */
	private static final Set<HeroSubClass> ABLE = EnumSet.of(HeroSubClass.BERSERKER, HeroSubClass.GLADIATOR, HeroSubClass.ASSASSIN, HeroSubClass.FREERUNNER,
			HeroSubClass.SNIPER, HeroSubClass.CHAMPION, HeroSubClass.MONK);
	private static final String BEGINS = "ability:";

	/** The move, or null for all that the ability button does. */
	public final Combo.ComboMove move;
	private int count = -1;
	private boolean ready;

	private AbilitySlot(Combo.ComboMove move) {
		this.move = move;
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
		if (!able(h)) return out;
		out.add(new AbilitySlot(null));
		if (h.subClass == HeroSubClass.GLADIATOR) for (Combo.ComboMove m : Combo.ComboMove.values()) out.add(new AbilitySlot(m));
		return out;
	}

	/** The one that is kept as this, or null. */
	static AbilitySlot named(String id) {
		if (!id.startsWith(BEGINS)) return null;
		String name = id.substring(BEGINS.length());
		if (name.isEmpty()) return new AbilitySlot(null);
		for (Combo.ComboMove m : Combo.ComboMove.values()) if (m.name().equals(name)) return new AbilitySlot(m);
		return null;
	}

	@Override public String id() { return BEGINS + (move == null ? "" : move.name()); }
	@Override public boolean has(Hero h) { return move == null ? able(h) : h.subClass == HeroSubClass.GLADIATOR; }

	@Override
	public boolean changed(Hero h) {
		Combo c = h.buff(Combo.class);
		int now = move == null ? 0 : ComboTag.count(h);
		boolean can = move == null ? ActionIndicator.action != null && !ComboTag.idle() : c != null && c.canUseMove(move);
		usesTargeting = can && move != null && move != Combo.ComboMove.PARRY;
		if (now == count && can == ready) return false;
		count = now;
		ready = can;
		return true;
	}

	/** In the color of the move, and grey as long as it cannot be used. */
	@Override
	public HeroIcon icon() {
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
	@Override public String name() { return move == null ? title(Dungeon.hero) : Messages.titleCase(move.title()); }
	@Override public String desc() { return move == null ? Dungeon.hero.subClass.shortDesc() : move.desc(Math.max(0, count)); }
	@Override public String info() { return desc(); }
	@Override public boolean isUpgradable() { return false; }
	@Override public boolean isIdentified() { return true; }
	@Override public boolean isSimilar(Item item) { return item == this; }
	@Override public Item virtual() { return null; }
	@Override public boolean keptThroughLostInventory() { return true; }
	/** The hits so far, of those it takes. */
	@Override public String status() { return move == null ? null : Math.max(0, count) + "/" + move.comboReq; }
}
