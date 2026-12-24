package spdcoop.soundtrack;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Blows struck in the same turn are heard one after the other: the player's own first, then whoever hits back. In a
 * fight everybody's turn begins at the same moment, so without this they would all sound at once.
 */
final class Exchange {
	/** From one blow to the next. With many of them it is less, so that all are heard within the turn. */
	static final float GAP = 0.15f, ALL = 0.5f;
	/** A blow that comes first waits this long for the player's own: for a moment, or while they are fighting for as long as they may still strike in this turn. */
	static final float MOMENT = 0.04f, LATE = 0.22f;
	/** The player's last blow belongs to this turn if it was this recent, and to the fight if it was that recent. */
	private static final float THIS_TURN = 0.35f, FIGHT = 1.2f;
	/** For how long a sound is about the swing we were told of. */
	private static final float SWING = 0.1f;

	private final Deque<Runnable> own = new ArrayDeque<>(), others = new ArrayDeque<>();
	private boolean mine;
	private float swing, hold, sinceOwn = FIGHT, sinceLast = GAP;

	/** Somebody strikes; the sounds that follow are theirs. */
	void swings(boolean mine) {
		this.mine = mine;
		swing = SWING;
	}

	/** Whether we were told whose swing the next sound is about. */
	boolean told() { return swing > 0; }

	/** Plays it when its turn comes, or at once when it belongs to no swing we know of. */
	void sound(Runnable play) {
		if (!told()) {
			play.run();
			return;
		}
		if (mine) {
			own.add(play);
			sinceOwn = 0;
			hold = 0;
		} else {
			if (others.isEmpty()) hold = sinceOwn < THIS_TURN ? 0 : sinceOwn < FIGHT ? LATE : MOMENT;
			others.add(play);
		}
		next();
	}

	void tick(float dt) {
		swing -= dt;
		hold -= dt;
		sinceOwn += dt;
		sinceLast += dt;
		next();
	}

	private void next() {
		Deque<Runnable> from = own.isEmpty() ? others : own;
		if (from.isEmpty() || own.isEmpty() && hold > 0 || sinceLast < Math.min(GAP, ALL / (own.size() + others.size()))) return;
		sinceLast = 0;
		from.poll().run();
	}

	void clear() {
		own.clear();
		others.clear();
		swing = 0;
		sinceOwn = FIGHT;
		sinceLast = GAP;
	}
}
