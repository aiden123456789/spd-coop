package spdcoop.api;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCombo;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Visual;

/** A gladiator's combo while there are too few hits for any move. The game takes its button away then. Here it stays, in grey and with the hits so far. */
public final class ComboTag implements ActionIndicator.Action {
	private static final ComboTag IDLE = new ComboTag();
	private static int shown;

	private ComboTag() {}

	public static int count(Hero h) {
		Combo c = h == null ? null : h.buff(Combo.class);
		return c == null ? 0 : c.getComboCount();
	}

	/** Whether that is all there is on the ability button. */
	public static boolean idle() { return ActionIndicator.action == IDLE; }

	/** Called every frame. */
	public static void frame() {
		Hero h = Dungeon.hero;
		if (h == null || !h.isAlive() || h.subClass != HeroSubClass.GLADIATOR) {
			if (idle()) ActionIndicator.clearAction(IDLE);
			return;
		}
		int count = count(h);
		if (ActionIndicator.action == null) ActionIndicator.setAction(IDLE);
		else if (idle() && count != shown) ActionIndicator.refresh();
		shown = count;
	}

	@Override public String actionName() { return Messages.get(Combo.class, "action_name"); }
	@Override public int actionIcon() { return HeroIcon.COMBO; }
	@Override public int indicatorColor() { return 0x5A5A5A; }

	@Override
	public Visual primaryVisual() {
		HeroIcon icon = new HeroIcon(this);
		icon.hardlight(0x999999);
		return icon;
	}

	@Override
	public Visual secondaryVisual() {
		BitmapText t = new BitmapText(PixelScene.pixelFont);
		t.text(Integer.toString(count(Dungeon.hero)));
		t.hardlight(0xAAAAAA);
		t.measure();
		return t;
	}

	/** All the moves, with the hits that each of them needs. */
	@Override
	public void doAction() {
		Combo c = Dungeon.hero.buff(Combo.class);
		GameScene.show(new WndCombo(c != null ? c : new Combo()));
	}
}
