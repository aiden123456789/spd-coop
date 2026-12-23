package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Group;
import java.util.ArrayList;
import java.util.List;

/** "AFK" over the head of everyone who is away from the keyboard, as large as what rises from a creature that is hurt. */
public final class AfkMarks extends Group {
	private static final int SIZE = 9;
	private final List<RenderedTextBlock> marks = new ArrayList<>();

	@Override
	public void update() {
		super.update();
		List<CharSprite> who = NetGame.afkSprites();
		while (marks.size() < who.size()) {
			RenderedTextBlock t = new RenderedTextBlock("AFK", SIZE * PixelScene.defaultZoom);
			t.zoom(1 / (float) PixelScene.defaultZoom);
			t.hardlight(CharSprite.NEUTRAL);
			add(t);
			marks.add(t);
		}
		for (int i = 0; i < marks.size(); i++) {
			RenderedTextBlock t = marks.get(i);
			t.visible = i < who.size();
			if (!t.visible) continue;
			CharSprite s = who.get(i);
			t.setPos(PixelScene.align(Camera.main, s.x + (s.width() - t.width()) / 2), PixelScene.align(Camera.main, s.y - t.height() - 1));
		}
	}
}
