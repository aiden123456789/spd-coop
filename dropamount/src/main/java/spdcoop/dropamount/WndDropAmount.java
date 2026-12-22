package spdcoop.dropamount;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;

/** How many to drop, in one row: minus, "Drop n", plus. */
final class WndDropAmount extends Window {
	private static final int WIDTH = 100, ROW = 18, GAP = 2, STEP = 20;

	private final Item item;
	private final RedButton drop;
	private int amount = 1;

	WndDropAmount(Hero hero, Item item) {
		this.item = item;

		IconTitle title = new IconTitle(item);
		title.setRect(0, 0, WIDTH, 0);
		add(title);
		float top = title.bottom() + 2 * GAP;

		step("-", -1, 0, top);
		drop = new RedButton("Drop 1") {
			@Override
			protected void onClick() {
				hide();
				// The game may have moved on while the window was open; this checks what is still true.
				DropAmount.drop(hero, item, amount);
			}
		};
		add(drop);
		drop.setRect(STEP + GAP, top, WIDTH - 2 * (STEP + GAP), ROW);
		step("+", 1, WIDTH - STEP, top);

		resize(WIDTH, (int) drop.bottom());
	}

	private void step(String label, int by, float x, float y) {
		RedButton b = new RedButton(label) {
			@Override
			protected void onClick() {
				amount = DropAmount.wrap(amount + by, item.quantity());
				drop.text("Drop " + amount);
			}
		};
		add(b);
		b.setRect(x, y, STEP, ROW);
	}
}
