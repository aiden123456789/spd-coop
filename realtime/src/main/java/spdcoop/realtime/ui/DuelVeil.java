package spdcoop.realtime.ui;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import spdcoop.realtime.RealTime;

/**
 * The red place of a duel: a circle grows out of the duelist until all she sees is red, stays as long as she is there, and shrinks back
 * into her when she returns. Only her own window has it. The way there and back makes a new screen, and it goes on in that one.
 */
public final class DuelVeil extends Image {
	private static final Object KEY = DuelVeil.class;
	private static final int R = 128, COLOR = 0xD01010;
	private static final float ALPHA = 0.28f, GROWS = 0.9f, SHRINKS = 0.7f;
	/** A host shows her for a moment that she has won before she is back. Without the way back it ends by itself. */
	private static final float LINGERS = 2.5f;

	/** From 0, nothing, to 1, the whole screen. */
	private static float size;
	/** How long the duel has been over, while the way back is awaited. */
	private static float over = LINGERS;

	public DuelVeil() {
		if (!TextureCache.contains(KEY)) {
			Pixmap p = TextureCache.create(KEY, 2 * R + 1, 2 * R + 1).bitmap;
			p.setBlending(Pixmap.Blending.None);
			p.setColor(0x00000000);
			p.fill();
			p.setColor(0xFFFFFFFF); // the rim is stronger
			p.fillCircle(R, R, R);
			p.setColor(0xFFFFFFA0);
			p.fillCircle(R, R, R - 5);
		}
		texture(KEY);
		hardlight(COLOR);
		visible = false;
		if (!duel()) over = LINGERS; // she is back
	}

	private static boolean duel() { return Dungeon.hero != null && Dungeon.hero.isAlive() && Dungeon.hero.buff(Challenge.DuelParticipant.class) != null; }

	/** How much of the screen is red now, from 0 to 1. */
	public static float size() { return size; }

	/** Some time goes by. */
	public static void pass(float seconds) {
		if (duel()) over = 0;
		else over = RealTime.replica == null || Dungeon.hero == null || !Dungeon.hero.isAlive() ? LINGERS : Math.min(LINGERS, over + seconds);
		size = over < LINGERS ? Math.min(1, size + seconds / GROWS) : Math.max(0, size - seconds / SHRINKS);
	}

	@Override
	public void update() {
		super.update();
		pass(Math.min(Game.elapsed, 0.05f)); // the first moment of a new screen takes long
		CharSprite s = Dungeon.hero == null ? null : Dungeon.hero.sprite;
		visible = size > 0 && s != null;
		if (!visible) return;
		PointF at = s.center();
		Camera c = Camera.main;
		float x = Math.max(at.x - c.scroll.x, c.scroll.x + c.width - at.x), y = Math.max(at.y - c.scroll.y, c.scroll.y + c.height - at.y);
		float far = (float) Math.sqrt(x * x + y * y) * 1.1f, r = far * size * size * (3 - 2 * size);
		scale.set(r / R);
		alpha(ALPHA / 0.63f); // so that it is this much inside the rim
		point(new PointF(at.x - r, at.y - r));
	}
}
