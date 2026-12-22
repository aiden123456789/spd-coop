package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.CircleArc;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.Group;
import com.watabou.utils.PointF;
import spdcoop.realtime.RealTime;

/**
 * The rhythm of a fight, over the hero's head while the combat pace is on. It fills up with each turn,
 * the hero's and the enemies' alike since they share one beat, and goes on while the hero stands
 * still. It follows where the hero is, not how they are animated. The original's counter and spinner
 * in the corner are hidden in real time.
 */
public final class TurnCircle extends Group {
	private static final float RADIUS = 3.5f, RIM = 1, ABOVE = 5;

	private final CircleArc back = arc(RADIUS + RIM, 0x000000, 0.6f), pie = arc(RADIUS, 0xFFFFFF, 1);

	public TurnCircle() {
		add(back);
		add(pie);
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
		back.visible = pie.visible = show;
		if (!show) return;
		pie.setSweep(RealTime.heroBeat());
		PointF over = new PointF(s.x + s.width() / 2, s.y - ABOVE);
		back.point(over);
		pie.point(over);
	}
}
