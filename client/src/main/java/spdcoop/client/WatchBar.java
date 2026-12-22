package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.input.GameAction;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

/**
 * Whose view is on the screen while a friend is watched, with arrows to go to the next one. For a fallen
 * player the keys and buttons for left and right do the same, since there is nowhere to walk.
 */
final class WatchBar extends Component {
	private static final float HEIGHT = 16, BUTTON = 16, WIDTH = 130;
	private ColorBlock back;
	private IconButton less, more, close;
	private RenderedTextBlock name;

	WatchBar() {
		camera = PixelScene.uiCamera;
		setRect((camera.width - WIDTH) / 2, camera.height / 5f - HEIGHT - 6, WIDTH, HEIGHT);
		visible = active = false;
	}

	@Override
	protected void createChildren() {
		add(back = new ColorBlock(1, 1, 0xAA000000));
		add(less = arrow(Icons.LEFTARROW, SPDAction.W, -1));
		add(more = arrow(Icons.RIGHTARROW, SPDAction.E, 1));
		close = new IconButton(Icons.CLOSE.get()) {
			@Override protected void onClick() { NetGame.stopWatching(); }
			@Override protected String hoverText() { return "Back to your hero"; }
		};
		add(close);
		add(name = PixelScene.renderTextBlock(7));
	}

	private static IconButton arrow(Icons icon, GameAction key, int dir) {
		return new IconButton(icon.get()) {
			@Override protected void onClick() { NetGame.watchNext(dir); }
			@Override public GameAction keyAction() { return Dungeon.hero != null && !Dungeon.hero.isAlive() ? key : null; }
		};
	}

	@Override
	protected void layout() {
		back.x = x;
		back.y = y;
		back.size(width, height);
		less.setRect(x, y, BUTTON, height);
		close.setRect(x + width - BUTTON, y, BUTTON, height);
		more.setRect(close.left() - BUTTON, y, BUTTON, height);
		float room = more.left() - less.right();
		name.setPos(less.right() + (room - name.width()) / 2, y + (height - name.height()) / 2);
		PixelScene.align(name);
	}

	/** The name of whom is watched, or null when nobody is. */
	void show(String who) {
		visible = active = who != null;
		if (who == null || who.equals(name.text())) return;
		name.text(who);
		layout();
	}
}
