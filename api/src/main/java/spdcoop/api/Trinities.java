package spdcoop.api;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.Trinity;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.BodyForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.MindForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.SpiritForm;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.Bundlable;
import java.util.ArrayList;
import java.util.List;

/**
 * The three forms of the Trinity ability. In the original their spells only assign something, and it is used from the armor.
 * Here the spell offers both, and in a quickslot it uses what is assigned at once.
 */
public final class Trinities {
	private static final List<ClericSpell> FORMS = List.of(BodyForm.INSTANCE, MindForm.INSTANCE, SpiritForm.INSTANCE);
	/** What the game keeps to itself. Set by the mod that may look there. */
	public interface Parts {
		/** What is assigned to the first, second or third form, or null. */
		Bundlable held(Trinity t, int form);
		/** Presses this one of the red buttons of a window that nobody sees. False if it cannot be pressed. */
		boolean press(Window w, int button);
	}
	public static Parts parts;
	/** The spell goes on as in the original: it assigns. */
	private static boolean assigns;
	/** It came from a quickslot, and nothing has to be asked. */
	private static boolean direct;
	/** The rules are asked what the tome itself has charge for. */
	private static boolean strict;

	private Trinities() {}

	public static boolean is(ClericSpell s) { return s != null && FORMS.contains(s); }

	/** What this hero has assigned to that form, or null. */
	public static Bundlable held(Hero h, ClericSpell s) {
		int i = s == null ? -1 : FORMS.indexOf(s);
		if (i < 0 || h == null || !(h.armorAbility instanceof Trinity t)) return null;
		return parts == null ? null : parts.held(t, i);
	}

	/** To use a form takes charge from the armor, and none from the tome. */
	public static boolean free(Hero h, ClericSpell s) { return !strict && held(h, s) != null; }

	/** Casts it from a quickslot. */
	static void quick(HolyTome tome, Hero h, ClericSpell s) {
		direct = true;
		try {
			s.onCast(tome, h);
		} finally {
			direct = false;
		}
	}

	/** The spell of a form is cast. False if it goes on as in the original, and lets the player assign something. */
	public static boolean cast(HolyTome tome, Hero h, ClericSpell s) {
		if (assigns) return false;
		Bundlable held = held(h, s);
		if (direct) {
			if (held == null) return false;
			use(h, s);
			return true;
		}
		List<String> words = new ArrayList<>(List.of("Assign"));
		if (held != null) words.add(0, "Use");
		GameScene.show(new WndOptions(new HeroIcon(s), Messages.titleCase(s.name()), held == null ? "Nothing is assigned yet."
				: "_" + Messages.titleCase(name(held)) + "_\n\n" + Trinity.trinityItemUseText(held.getClass()), words.toArray(new String[0])) {
			@Override
			protected void onSelect(int i) {
				if (held != null && i == 0) use(h, s);
				else assign(tome, h, s);
			}
		});
		return true;
	}

	private static void assign(HolyTome tome, Hero h, ClericSpell s) {
		strict = true;
		boolean can;
		try {
			can = tome.canCast(h, s);
		} finally {
			strict = false;
		}
		if (!can) {
			GLog.w(Messages.get(HolyTome.class, "no_spell"));
			return;
		}
		assigns = true;
		try {
			s.onCast(tome, h);
		} finally {
			assigns = false;
		}
	}

	/** Presses the button that the ability's own window has for this form. */
	private static void use(Hero h, ClericSpell s) {
		if (!(h.belongings.armor() instanceof ClassArmor armor)) {
			GLog.w("You need to wear your hero armor for that.");
			return;
		}
		int at = 0;
		for (ClericSpell other : FORMS) {
			if (other == s) break;
			if (held(h, other) != null) at++;
		}
		Window w = ((Trinity) h.armorAbility).new WndUseTrinity(armor);
		if (parts.press(w, at)) return; // which closes the window
		GLog.w(Messages.get(ClassArmor.class, "low_charge"));
		Feel.refused.run();
		w.destroy();
	}

	private static String name(Bundlable held) {
		return held instanceof Weapon.Enchantment e ? e.name() : held instanceof Armor.Glyph g ? g.name() : ((Item) held).name();
	}
}
