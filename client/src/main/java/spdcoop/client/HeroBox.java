package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.watabou.utils.GameSettings;

/** The hero to join or host as: a face and a class name, one press to the next class. */
final class HeroBox extends RedButton {
	HeroBox() {
		super("", 6);
		leftJustify = true;
		show(WndMultiplayer.heroClass());
	}

	@Override
	protected void onClick() {
		HeroClass[] all = HeroClass.values();
		HeroClass next = all[(WndMultiplayer.heroClass().ordinal() + 1) % all.length];
		GameSettings.put(WndMultiplayer.CLASS, next.name());
		show(next);
	}

	private void show(HeroClass cls) {
		text("Hero: " + Messages.titleCase(cls.title()));
		icon(HeroSprite.avatar(cls, 1));
	}
}
