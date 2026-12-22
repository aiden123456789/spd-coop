package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.CircleArc;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.Group;
import com.watabou.utils.PointF;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.RtHero;

/**
 * The turn counter, over the hero's head while the combat pace is on: it fills up as the turn
 * passes and is green when the hero can act. It follows where the hero is, not how they are
 * animated. The original's counter and spinner in the corner are hidden in real time.
 */
public final class TurnCircle extends Group {
	private static final float RADIUS = 3.5f, RIM = 1, ABOVE = 5;
	private static final int BUSY = 0xFFFFFF, FREE = 0x66FF66;

	private final CircleArc back = new CircleArc(24, RADIUS + RIM), pie = new CircleArc(24, RADIUS);

	public TurnCircle() {
		back.color(0x000000, false);
		back.alpha(0.6f);
		pie.scale.x = -1; // fills clockwise
		add(back);
		add(pie);
		back.visible = pie.visible = false;
	}

	@Override
	public void update() {
		super.update();
		CharSprite s = Dungeon.hero == null ? null : Dungeon.hero.sprite;
		boolean show = s != null && s.visible && RealTime.showsFight();
		back.visible = pie.visible = show;
		if (!show) return;
		float done = ((RtHero) Dungeon.hero).spdcoop$turn().progress(RealTime.shownTime());
		pie.setSweep(done);
		pie.color(done >= 1 ? FREE : BUSY, false);
		PointF over = new PointF(s.x + s.width() / 2, s.y - ABOVE);
		back.point(over);
		pie.point(over);
	}
}
