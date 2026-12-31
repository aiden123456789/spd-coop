package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCombo;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMonkAbilities;
import java.util.List;
import spdcoop.api.AbilitySlot;
import spdcoop.api.SlotPick;

/**
 * The game's own list of a gladiator's moves or of a monk's abilities, to pick the one that goes on a button or into a quickslot.
 * It looks as it does in a fight, but all of them can be picked, whatever there is charge for now.
 */
public final class WndAbilityPick extends Window {
	private static final int WIDTH_P = 120, WIDTH_L = 180, MARGIN = 2;

	private final SlotPick pick;
	private final int across = PixelScene.landscape() ? WIDTH_L : WIDTH_P;
	private float pos = MARGIN;

	public WndAbilityPick(SlotPick pick, List<AbilitySlot> parts) {
		this.pick = pick;
		boolean monk = parts.get(0).monk != null;
		RenderedTextBlock title = PixelScene.renderTextBlock(Messages.titleCase(Messages.get(monk ? WndMonkAbilities.class : WndCombo.class, "title")), 9);
		title.hardlight(TITLE_COLOR);
		title.setPos((across - title.width()) / 2, pos);
		add(title);
		pos = title.bottom() + 3 * MARGIN;
		for (AbilitySlot a : parts) button(words(a), a);
		button("_The Whole List:_ opens this list, to pick one when you use it.", AbilitySlot.own(Dungeon.hero));
		resize(across, (int) pos);
	}

	/** What the game's own list says of it. */
	private static String words(AbilitySlot a) {
		return a.monk != null ? "_" + a.name() + " " + Messages.get(WndMonkAbilities.class, "energycost", a.monk.energyCost()) + ":_ " + a.monk.desc()
				: "_" + a.name() + " " + Messages.get(WndCombo.class, "combo_req", a.move.comboReq) + ":_ " + a.move.desc(hits());
	}

	private static int hits() {
		Combo c = Dungeon.hero.buff(Combo.class);
		return c == null ? 0 : c.getComboCount();
	}

	private void button(String text, AbilitySlot what) {
		RedButton b = new RedButton(text, 6) {
			@Override
			protected void onClick() {
				hide();
				pick.ability(what);
			}
		};
		b.leftJustify = true;
		b.multiline = true;
		b.setSize(across, b.reqHeight());
		b.setRect(0, pos, across, b.reqHeight());
		add(b);
		pos = b.bottom() + MARGIN;
	}
}
