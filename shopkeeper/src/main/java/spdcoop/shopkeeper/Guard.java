package spdcoop.shopkeeper;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Ghoul;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ShopRoom;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Bundle;
import spdcoop.shopkeeper.mixin.CityBossAccess;

/**
 * How a peaceful shopkeeper keeps monsters out of his shop: he walks up to each one, kills it
 * in one blow, and goes back to where he was standing. One of these belongs to each shopkeeper.
 */
public final class Guard {
	public static final String SHOUT = "GET OUTTA MY SHOP";
	private static final String POST = "spdcoop_post";
	/** Turns after the last intruder in which its leftover gas and flames are not blamed on the hero. */
	private static final float AFTERMATH = 20f;

	/** What a guard needs from the shopkeeper, whose own methods for it are protected. */
	public interface Body {
		boolean spdcoop$stepTo(int cell);
		void spdcoop$wait(float turns);
	}

	private final Shopkeeper keeper;
	private int post = -1;
	private boolean busy;
	private boolean breather;
	private boolean tookTurn;
	private float lastTrouble = Float.NaN;
	private int shouts;

	public Guard(Shopkeeper keeper) { this.keeper = keeper; }

	/** Takes his turn if there is guarding to do. False leaves the turn to the original. */
	public boolean act() {
		return tookTurn = guard();
	}

	private boolean guard() {
		if (post == -1) post = keeper.pos;
		Mob intruder = nearestIntruder();
		if (intruder != null) {
			breather = false;
			lastTrouble = Actor.now();
			if (!busy) shout();
			busy = true;
			if (Dungeon.level.adjacent(keeper.pos, intruder.pos)) strike(intruder);
			else if (!body().spdcoop$stepTo(intruder.pos)) body().spdcoop$wait(1f);
			return true;
		}
		busy = false;
		if (keeper.pos != post) {
			if (!body().spdcoop$stepTo(post)) body().spdcoop$wait(1f);
			return true;
		}
		// The original's idle turn takes two; afterTurn() ends it at one, and this is the other.
		if (breather) {
			breather = false;
			body().spdcoop$wait(1f);
			return true;
		}
		return false;
	}

	/** After an original idle turn: look around again in one turn rather than two. */
	public void afterTurn() {
		if (tookTurn) return;
		breather = true;
		body().spdcoop$wait(-1f);
	}

	private Body body() { return (Body) keeper; }

	private void shout() {
		shouts++;
		if (keeper.sprite != null) keeper.sprite.showStatus(CharSprite.NEGATIVE, SHOUT);
	}

	private void strike(Mob m) {
		if (keeper.sprite instanceof KeeperSprites.Caster c) c.showPunch(m.pos);
		body().spdcoop$wait(1f);
		// A ghoul can be propped up by its partner; this cause of death is the one that cannot be.
		m.die(m instanceof Ghoul ? new Ghoul.GhoulLifeLink() : keeper);
		if (nearestIntruder() == null) busy = false;
	}

	private Mob nearestIntruder() {
		Room shop = shop();
		if (shop == null) return null;
		Mob best = null;
		for (Mob m : Dungeon.level.mobs) {
			if (m == keeper || m.alignment != Char.Alignment.ENEMY || !m.isAlive()) continue;
			if (!shop.inside(Dungeon.level.cellToPoint(m.pos))) continue; // a doorway is not inside
			if (best == null || Dungeon.level.distance(keeper.pos, m.pos) < Dungeon.level.distance(keeper.pos, best.pos)) best = m;
		}
		return best;
	}

	/** The shop his post is in, or null if he stands somewhere else. */
	private Room shop() {
		Room r = null;
		if (Dungeon.level instanceof RegularLevel l) r = l.room(post);
		else if (Dungeon.level instanceof CityBossLevel l) r = ((CityBossAccess) l).spdcoop$shop();
		return r instanceof ShopRoom && r.inside(Dungeon.level.cellToPoint(post)) ? r : null;
	}

	/** Harm done by monsters, or left over from them, is not the hero's doing and does nothing. */
	public boolean ignoresDamage(Object src) {
		if (src instanceof Mob m && m.alignment != Char.Alignment.ALLY) return true;
		return src instanceof Blob && ignoresDebuffs();
	}

	public boolean ignoresDebuffs() {
		return busy || Math.abs(Actor.now() - lastTrouble) < AFTERMATH; // false for NaN
	}

	public void store(Bundle b) { b.put(POST, post); }
	public void restore(Bundle b) { post = b.contains(POST) ? b.getInt(POST) : -1; }

	/** For tests. */
	public int shouts() { return shouts; }
	public int post() { return post; }
}
