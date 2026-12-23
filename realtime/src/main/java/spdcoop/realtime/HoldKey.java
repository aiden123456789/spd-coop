package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import spdcoop.api.HeroControls;

/** A key with two meanings: a tap counts when it is let go, and holding it opens a wheel. */
public final class HoldKey {
	public static final HoldKey HEAL = new HoldKey(() -> HeroControls.get().heal(), () -> HeroControls.get().healWheel());
	public static final HoldKey RANGED = new HoldKey(() -> HeroControls.get().ranged(), () -> HeroControls.get().rangedWheel());
	private static final float HOLD = 0.35f;

	private final Runnable tap, hold;
	private float held = -1;

	private HoldKey(Runnable tap, Runnable hold) {
		this.tap = tap;
		this.hold = hold;
	}

	public void key(boolean pressed) {
		if (pressed) {
			if (held < 0) held = 0; // a held key may repeat
			return;
		}
		boolean tapped = held >= 0;
		held = -1;
		if (tapped) tap.run();
	}

	public void forget() { held = -1; }
	public boolean down() { return held >= 0; }

	/** Called every frame. */
	public void frame(float elapsed) {
		if (held < 0) return;
		if (GameScene.showingWindow()) {
			held = -1;
			return;
		}
		if ((held += elapsed) < HOLD) return;
		held = -1;
		hold.run();
	}
}
