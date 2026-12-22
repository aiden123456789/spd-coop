package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;
import spdcoop.realtime.Pace;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.logic.FightAlarm;

/** A thin red border around the screen that blinks twice as a fight begins, when everyone slows down to turns. */
public final class CombatBorder extends Component {
	private static final float THICK = 3;
	/** Seconds both blinks take together. */
	private static final float SECONDS = 0.5f;
	private static final int BLINKS = 2;
	/** Seconds of quiet before it blinks again. This also keeps the screen from ever flashing quickly. */
	private static final float QUIET = 2;

	private final FightAlarm alarm = new FightAlarm(QUIET);
	private ColorBlock[] sides;
	private float left;

	@Override
	protected void createChildren() {
		sides = new ColorBlock[4];
		for (int i = 0; i < 4; i++) {
			sides[i] = new ColorBlock(1, 1, 0xFFFF0000);
			sides[i].visible = false;
			add(sides[i]);
		}
	}

	@Override
	protected void layout() {
		side(0, x, y, width, THICK);
		side(1, x, y + height - THICK, width, THICK);
		side(2, x, y + THICK, THICK, height - 2 * THICK);
		side(3, x + width - THICK, y + THICK, THICK, height - 2 * THICK);
	}

	private void side(int i, float x, float y, float w, float h) {
		sides[i].x = x;
		sides[i].y = y;
		sides[i].size(w, h);
	}

	@Override
	public void update() {
		super.update();
		left = Math.max(0, left - Game.elapsed);
		if (alarm.update(Game.elapsed, fighting())) left = SECONDS;
		float alpha = brightness(left);
		for (ColorBlock s : sides) {
			s.visible = alpha > 0;
			s.alpha(alpha);
		}
	}

	/** How bright the border is with this many seconds to go: up and down again once per blink. */
	public static float brightness(float left) {
		return left <= 0 ? 0 : (float) Math.abs(Math.sin(Math.PI * BLINKS * left / SECONDS));
	}

	private static boolean fighting() {
		if (RealTime.replica != null) return RealTime.replicaFighting;
		return RealTime.active() && Dungeon.hero != null && Dungeon.hero.isAlive() && Pace.fighting(Dungeon.hero);
	}
}
