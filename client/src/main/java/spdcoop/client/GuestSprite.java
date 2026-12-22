package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.watabou.noosa.Camera;

/**
 * Another player's hero. The game's hero sprite draws whoever {@code Dungeon.hero} is and pulls
 * the camera along; this one draws the hero it was made for and leaves the camera alone.
 */
final class GuestSprite extends HeroSprite {
	private GuestSprite() {}

	static GuestSprite of(Hero h) {
		Hero own = Dungeon.hero;
		Dungeon.hero = h;
		try {
			return new GuestSprite();
		} finally {
			Dungeon.hero = own;
		}
	}

	/** The game asks {@code Dungeon.hero} which armour to draw, and whether to stand or lie. */
	@Override public void updateArmor() {
		Hero own = Dungeon.hero;
		if (ch instanceof Hero h) Dungeon.hero = h; // not yet known while of() makes this
		try {
			super.updateArmor();
		} finally {
			Dungeon.hero = own;
		}
	}

	private static void keepCamera(float intensity) {
		if (!NetGame.watching() && Dungeon.hero.sprite != null) Camera.main.panFollow(Dungeon.hero.sprite, intensity);
	}

	@Override public void place(int cell) {
		super.place(cell);
		keepCamera(5f);
	}

	@Override public void move(int from, int to) {
		super.move(from, to);
		keepCamera(20f);
	}
}
