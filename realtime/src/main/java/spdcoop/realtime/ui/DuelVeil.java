package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import spdcoop.realtime.RealTime;

/** The red place of a duel: all that the duelist sees is red as long as she is there. Only her own window has it. The way there and back makes a new screen, and it goes on in that one. */
public final class DuelVeil extends ColorBlock {
	private static final int COLOR = 0x47D01010;
	/** Further than the screen, which may shake. */
	private static final int MORE = 32;
	/** A host shows her for a moment that she has won before she is back. Without the way back it ends by itself. */
	private static final float LINGERS = 2.5f;

	/** How long the duel has been over, while the way back is awaited. */
	private static float over = LINGERS;

	public DuelVeil() {
		super(1, 1, COLOR);
		visible = false;
		if (!duel()) over = LINGERS; // she is back
	}

	private static boolean duel() { return Dungeon.hero != null && Dungeon.hero.isAlive() && Dungeon.hero.buff(Challenge.DuelParticipant.class) != null; }

	/** Whether the screen is red now. */
	public static boolean on() { return over < LINGERS; }

	/** Some time goes by. */
	public static void pass(float seconds) {
		if (duel()) over = 0;
		else over = RealTime.replica == null || Dungeon.hero == null || !Dungeon.hero.isAlive() ? LINGERS : Math.min(LINGERS, over + seconds);
	}

	@Override
	public void update() {
		super.update();
		pass(Math.min(Game.elapsed, 0.05f)); // the first moment of a new screen takes long
		visible = on();
		if (!visible) return;
		Camera c = Camera.main;
		x = c.scroll.x - MORE;
		y = c.scroll.y - MORE;
		size(c.width + 2 * MORE, c.height + 2 * MORE);
	}
}
