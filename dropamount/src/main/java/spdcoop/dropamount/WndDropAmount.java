package spdcoop.dropamount;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;

/** How many to drop: minus and plus around the number, then Drop, or Drop all. */
final class WndDropAmount extends Window {
	private static final int WIDTH = 120, ROW = 18, GAP = 2, STEP = 24;
	/** Stacks bigger than this also get buttons that move by ten. */
	private static final int BIG = 10;

	private final Hero hero;
	private final Item item;
	private final RenderedTextBlock number;
	private final RedButton drop;
	private final float rowTop;
	private int amount = 1;

	WndDropAmount(Hero hero, Item item) {
		this.hero = hero;
		this.item = item;

		IconTitle title = new IconTitle(item);
		title.setRect(0, 0, WIDTH, 0);
		add(title);

		rowTop = title.bottom() + 2 * GAP;
		boolean big = item.quantity() > BIG;
		float left = 0, right = WIDTH;
		if (big) {
			step("-10", -10, left);
			step("+10", 10, right - STEP);
			left += STEP + 1;
			right -= STEP + 1;
		}
		step("-", -1, left);
		step("+", 1, right - STEP);

		number = PixelScene.renderTextBlock("1", 9);
		add(number);

		drop = new RedButton("Drop 1") {
			@Override protected void onClick() { finish(amount); }
		};
		add(drop);
		drop.setRect(0, rowTop + ROW + 2 * GAP, WIDTH, ROW);

		RedButton all = new RedButton("Drop all") {
			@Override protected void onClick() { finish(Integer.MAX_VALUE); }
		};
		add(all);
		all.setRect(0, drop.bottom() + GAP, WIDTH, ROW);

		show();
		resize(WIDTH, (int) all.bottom());
	}

	private void step(String label, int by, float x) {
		RedButton b = new RedButton(label) {
			@Override protected void onClick() { change(by); }
		};
		add(b);
		b.setRect(x, rowTop, STEP, ROW);
	}

	private void change(int by) {
		amount = clamp(amount + by, item.quantity());
		show();
	}

	/** From 1 to the whole stack. */
	static int clamp(int wanted, int stack) { return Math.max(1, Math.min(wanted, stack)); }

	private void show() {
		number.text(amount + " of " + item.quantity());
		number.setPos((WIDTH - number.width()) / 2, rowTop + (ROW - number.height()) / 2);
		PixelScene.align(number);
		drop.text("Drop " + amount);
	}

	/** The game may have moved on while the window was open; drop() checks what is still true. */
	private void finish(int n) {
		hide();
		DropAmount.drop(hero, item, n);
	}
}
