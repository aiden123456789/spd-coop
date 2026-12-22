package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.CircleArc;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.Group;
import com.watabou.utils.PointF;
import spdcoop.realtime.RealTime;

/**
 * The rhythm of a fight, over the hero's head while the combat pace is on. The white middle fills up
 * with each of the hero's turns, and goes on at the same beat while they stand still. The red ring
 * fills up with each turn of the enemy they face, who acts when it is full. It follows where the
 * hero is, not how they are animated. The original's counter and spinner in the corner are hidden in
 * real time.
 */
public final class TurnCircle extends Group {
	private static final float ABOVE = 7;

	private final CircleArc back = arc(6, 0x000000, 0.6f), foe = arc(5.25f, 0xFF3333, 1);
	private final CircleArc gap = arc(3.9f, 0x000000, 1), mine = arc(3.25f, 0xFFFFFF, 1);
	private final CircleArc[] all = {back, foe, gap, mine};

	public TurnCircle() {
		for (CircleArc a : all) add(a);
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
		for (CircleArc a : all) a.visible = show;
		if (!show) return;
		mine.setSweep(RealTime.heroBeat());
		float theirs = RealTime.foeBeat();
		foe.visible = theirs >= 0;
		foe.setSweep(Math.max(0, theirs));
		PointF over = new PointF(s.x + s.width() / 2, s.y - ABOVE);
		for (CircleArc a : all) a.point(over);
	}
}
