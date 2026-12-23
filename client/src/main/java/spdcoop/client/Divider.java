package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.ui.Component;

/** A heading between parts of a window: a grey label in the middle, with a thin line on either side. */
final class Divider extends Component {
	private final RenderedTextBlock label;
	private final NinePatch left = Chrome.get(Chrome.Type.BLANK), right = Chrome.get(Chrome.Type.BLANK);

	Divider(String what) {
		label = PixelScene.renderTextBlock(what, 6);
		label.setHightlighting(false);
		label.hardlight(0xAAAAAA);
		left.hardlight(0x777777);
		right.hardlight(0x777777);
		addToBack(left);
		addToBack(right);
		add(label);
		setSize(1, label.height());
	}

	@Override
	protected void layout() {
		super.layout();
		// Where the label is put is known here, so the lines can hug it without reading its place back.
		float lx = x + (width - label.width()) / 2;
		label.setPos(lx, y + (height - label.height()) / 2);
		PixelScene.align(label);
		float mid = y + (height - 1) / 2;
		left.size(Math.max(0, lx - 4 - x), 1);
		left.x = x;
		left.y = mid;
		PixelScene.align(left);
		float rx = lx + label.width() + 4;
		right.size(Math.max(0, x + width - rx), 1);
		right.x = rx;
		right.y = mid;
		PixelScene.align(right);
	}
}