package spdcoop.quickslots;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.watabou.noosa.Image;

/**
 * A piece of a stretched toolbar button's background. It goes where its button goes and takes the colour of
 * the button's own background, so that pressing, fading and greying out show on the whole button.
 */
public final class ButtonPiece extends Image {
	private final Button button;
	private final Image base;
	private final float down;

	/** @param down how far below the button's top the piece starts */
	public ButtonPiece(Button button, Image base, int fx, int fy, int fw, int fh, float down, float tall) {
		super(Assets.Interfaces.TOOLBAR, fx, fy, fw, fh);
		this.button = button;
		this.base = base;
		this.down = down;
		scale.y = tall / fh;
	}

	@Override
	public void draw() {
		x = button.left();
		y = button.top() + down;
		rm = base.rm; gm = base.gm; bm = base.bm; am = base.am;
		ra = base.ra; ga = base.ga; ba = base.ba; aa = base.aa;
		super.draw();
	}
}
