package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

/** A small bar that looks like the ones of the game's status pane, from the same picture. */
public final class PaneBar extends Component {
	/** Of the bars in the picture. The frame adds one on every side. */
	private static final int THICK = 4, EXP_TOP = 48, HEALTH_TOP = 40;
	public static final float HEIGHT = THICK + 2;
	private static final int FRAME = 0xFFA3A695, UNDER = 0xFF555950, HOLLOW = 0xFF242620;

	private ColorBlock frame, shade, hollow;
	private final Image bar;
	private float level;

	private PaneBar(int top) {
		// The left end of the picture, so that the slanted end of the health bar stays out of it.
		bar = new Image(Assets.Interfaces.STATUS, 0, top, 1, THICK);
		add(bar);
	}

	/** Yellow, as experience is. */
	public static PaneBar exp() { return new PaneBar(EXP_TOP); }
	/** Red, as health is. */
	public static PaneBar health() { return new PaneBar(HEALTH_TOP); }

	@Override
	protected void createChildren() {
		add(frame = new ColorBlock(1, 1, FRAME));
		add(shade = new ColorBlock(1, 1, UNDER));
		add(hollow = new ColorBlock(1, 1, HOLLOW));
	}

	@Override
	protected void layout() {
		frame.size(width, height);
		frame.x = x;
		frame.y = y;
		shade.size(width, 1);
		shade.x = x;
		shade.y = y;
		hollow.size(width - 2, height - 2);
		hollow.x = bar.x = x + 1;
		hollow.y = bar.y = y + 1;
		level(level);
	}

	/** How solid it is, from 0 to 1. */
	public void alpha(float a) {
		frame.alpha(a);
		shade.alpha(a);
		hollow.alpha(a);
		bar.alpha(a);
	}

	/** How full it is, from 0 to 1. */
	public void level(float to) {
		level = Math.max(0, Math.min(1, to));
		bar.scale.set((width - 2) * level, (height - 2) / THICK);
	}
}
