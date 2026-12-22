package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.CircleArc;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.Group;
import com.watabou.utils.PointF;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.Settings;

/**
 * The rhythm of a fight, over the hero's head while the combat pace is on. It fills up with each turn,
 * the hero's and the enemies' alike since they share one beat, and goes on while the hero stands
 * still. It follows where the hero is, not how they are animated. The original's counter and spinner
 * in the corner are hidden in real time. A bar like the one for experience, or a circle for those who
 * chose that.
 */
public final class TurnCircle extends Group {
	private static final float RADIUS = 3.5f, RIM = 1, ABOVE = 5;
	private static final float BAR_WIDTH = 18, BAR_HEIGHT = 5;

	private final CircleArc back = arc(RADIUS + RIM, 0x000000, 0.6f), pie = arc(RADIUS, 0xFFFFFF, 1);
	private final PaneBar bar = PaneBar.exp();

	public TurnCircle() {
		add(back);
		add(pie);
		add(bar);
		bar.visible = false;
	}

	private static CircleArc arc(float radius, int color, float alpha) {
		CircleArc a = new CircleArc(24, radius);
		a.color(color, false);
		a.alpha(alpha);
		a.scale.x = -1; // fills clockwise
		a.visible = false;
		return a;
	}

	@Override
	public void update() {
		super.update();
		CharSprite s = Dungeon.hero == null ? null : Dungeon.hero.sprite;
		boolean show = s != null && s.visible && RealTime.showsFight();
		boolean circle = Settings.turnCircle();
		back.visible = pie.visible = show && circle;
		bar.visible = show && !circle;
		if (!show) return;
		if (!circle) {
			bar.setRect(s.x + (s.width() - BAR_WIDTH) / 2, s.y - BAR_HEIGHT - 1, BAR_WIDTH, BAR_HEIGHT);
			bar.level(RealTime.heroBeat());
			return;
		}
		pie.setSweep(RealTime.heroBeat());
		PointF over = new PointF(s.x + s.width() / 2, s.y - ABOVE);
		back.point(over);
		pie.point(over);
	}
}
