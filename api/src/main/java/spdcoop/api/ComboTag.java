package spdcoop.api;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCombo;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMonkAbilities;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Visual;
import java.util.Objects;

/**
 * The ability button of a subclass while there is nothing to use it for: no momentum, too few hits for a move, not enough rage. The
 * game takes its button away then. Here it stays, in grey and with the number it has at the time, which may be 0.
 */
public final class ComboTag implements ActionIndicator.Action {
	private static final ComboTag IDLE = new ComboTag();
	/** The number on it, and whose button it is. */
	private static String shown;
	private static HeroSubClass of;

	private ComboTag() {}

	/** The hits of a combo so far. */
	public static int count(Hero h) {
		Combo c = h == null ? null : h.buff(Combo.class);
		return c == null ? 0 : c.getComboCount();
	}

	/** Whether that is all there is on the ability button. */
	public static boolean idle() { return ActionIndicator.action == IDLE; }

	/** Whether the ability button does anything now. A list of moves can be looked at any time. */
	public static boolean works() { return ActionIndicator.action != null && (!idle() || lists(Dungeon.hero)); }

	private static boolean lists(Hero h) { return h.subClass == HeroSubClass.GLADIATOR || h.subClass == HeroSubClass.MONK; }

	/** Called every frame. */
	public static void frame() {
		Hero h = Dungeon.hero;
		if (h == null || !h.isAlive() || !AbilitySlot.able(h)) {
			if (idle()) ActionIndicator.clearAction(IDLE);
			return;
		}
		if (ActionIndicator.action != null && !idle()) return;
		String now = number(h);
		if (!idle()) ActionIndicator.setAction(IDLE);
		else if (of != h.subClass || !Objects.equals(now, shown)) ActionIndicator.refresh();
		shown = now;
		of = h.subClass;
	}

	/** What the game would write on the button, or null if this one has no number. */
	private static String number(Hero h) {
		switch (h.subClass) {
			case GLADIATOR: return Integer.toString(count(h));
			case SNIPER: return null;
			default:
				for (Buff b : h.buffs()) if (b instanceof ActionIndicator.Action a && a.secondaryVisual() instanceof BitmapText t) return t.text();
				return h.subClass == HeroSubClass.BERSERKER ? "0%" : "0";
		}
	}

	@Override public String actionName() { return AbilitySlot.title(Dungeon.hero); }
	@Override public int actionIcon() { return AbilitySlot.icon(Dungeon.hero.subClass); }
	@Override public int indicatorColor() { return Dungeon.hero.subClass == HeroSubClass.GLADIATOR ? 0x5A5A5A : AbilitySlot.color(Dungeon.hero); }

	@Override
	public Visual primaryVisual() {
		HeroIcon icon = new HeroIcon(this);
		icon.hardlight(0x999999);
		return icon;
	}

	@Override
	public Visual secondaryVisual() {
		String n = number(Dungeon.hero);
		if (n == null) return null;
		BitmapText t = new BitmapText(PixelScene.pixelFont);
		t.text(n);
		t.hardlight(0xAAAAAA);
		t.measure();
		return t;
	}

	/** All the moves there are, with what each of them needs, or what it takes to use the ability. */
	@Override
	public void doAction() {
		Hero h = Dungeon.hero;
		switch (h.subClass) {
			case GLADIATOR: {
				Combo c = h.buff(Combo.class);
				GameScene.show(new WndCombo(c != null ? c : new Combo()));
				return;
			}
			case MONK: {
				MonkEnergy e = h.buff(MonkEnergy.class);
				GameScene.show(new WndMonkAbilities(e != null ? e : new MonkEnergy()));
				return;
			}
			case FREERUNNER: GLog.w("Keep moving to build up momentum first."); break;
			case ASSASSIN: GLog.w("You have to be invisible to prepare an attack."); break;
			case BERSERKER: GLog.w("You need 100% rage for that. Being hit builds it up."); break;
			case SNIPER: GLog.w("Hit an enemy with a thrown weapon first."); break;
			default: GLog.w(Messages.titleCase(h.subClass.title()) + ": not ready yet.");
		}
		Feel.refused.run();
	}
}
