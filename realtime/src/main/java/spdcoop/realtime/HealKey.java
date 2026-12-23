package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import spdcoop.api.HeroControls;

/** The healing key: a tap heals when it is let go, and holding it opens the wheel. */
public final class HealKey {
	private static final float HOLD = 0.35f;
	private static float held = -1;

	private HealKey() {}

	public static void key(boolean pressed) {
		if (pressed) {
			if (held < 0) held = 0; // a held key may repeat
			return;
		}
		boolean tapped = held >= 0;
		held = -1;
		if (tapped) HeroControls.get().heal();
	}

	public static void forget() { held = -1; }
	public static boolean down() { return held >= 0; }

	/** Called every frame. */
	public static void frame(float elapsed) {
		if (held < 0) return;
		if (GameScene.showingWindow()) {
			held = -1;
			return;
		}
		if ((held += elapsed) < HOLD) return;
		held = -1;
		HeroControls.get().healWheel();
	}
}
