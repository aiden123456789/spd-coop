package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.NinePatch;
import com.watabou.utils.GameSettings;

/** The hero to join or host as: a face and a class name, one press to the next class. */
final class HeroBox extends Button {
	private final NinePatch bg = Chrome.get(Chrome.Type.TOAST);
	private final RenderedTextBlock text;
	private Image face;

	HeroBox() {
		addToBack(bg);
		text = PixelScene.renderTextBlock(6);
		text.setHightlighting(false);
		text.hardlight(0xCCCCCC);
		add(text);
		face(WndMultiplayer.heroClass());
	}

	@Override
	protected void onClick() {
		HeroClass[] all = HeroClass.values();
		HeroClass next = all[(WndMultiplayer.heroClass().ordinal() + 1) % all.length];
		GameSettings.put(WndMultiplayer.CLASS, next.name());
		face(next);
	}

	private void face(HeroClass cls) {
		if (face != null) remove(face);
		face = HeroSprite.avatar(cls, 0);
		add(face);
		text.text("Hero: " + cls.title());
		layout();
	}

	@Override
	protected void layout() {
		super.layout();
		bg.size(width, height);
		bg.x = x;
		bg.y = y;
		face.x = x + 2;
		face.y = y + (height - face.height()) / 2f;
		PixelScene.align(face);
		text.setPos(face.x + face.width() + 3, y + (height - text.height()) / 2f);
		PixelScene.align(text);
	}
}