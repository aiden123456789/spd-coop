package spdcoop.base.ui;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

/** A line across the window with a word in the middle, above rows that belong together. */
public final class Heading extends Component {
	public static final float HEIGHT = 8;
	private static final int GREY = 0xAAAAAA;

	private final RenderedTextBlock text;
	private final ColorBlock left = new ColorBlock(1, 1, 0xFF000000), right = new ColorBlock(1, 1, 0xFF000000);

	public Heading(String words) {
		add(left);
		add(right);
		add(text = PixelScene.renderTextBlock(words, 6));
		text.hardlight(GREY);
	}

	@Override
	protected void layout() {
		if (text == null) return;
		text.setPos(x + (width - text.width()) / 2, y + (height - text.height()) / 2);
		PixelScene.align(text);
		float at = y + (int) (height / 2), side = Math.max(0, text.left() - 3 - x);
		left.x = x;
		right.x = x + width - side;
		left.y = right.y = at;
		left.size(side, 1);
		right.size(side, 1);
	}
}
