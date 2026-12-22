package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import spdcoop.net.Deltas;
import spdcoop.net.Messages.Delta;
import spdcoop.realtime.Pace;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.RtMob;
import spdcoop.realtime.logic.TurnMeter;

/**
 * Finds what changed on one floor since the last look, by comparing every creature with what the
 * players were last told. Call it with the room's globals installed.
 */
final class Broadcaster {
	/** The enemy a hero faces and when its turn began, or -1. */
	private record Beat(int foe, float from) {}
	private record Seen(int pos, int hp, int state, Beat beat) {}

	private static final Beat NONE = new Beat(-1, 0);

	private Map<Integer, Seen> last = new HashMap<>();

	/** Everything that moved, was hurt or healed, began or ended a fight, arrived or left, in that order per creature. */
	List<Delta.Change> changes(Room room) {
		int w = room.level().width();
		Map<Integer, Seen> now = new HashMap<>();
		List<Delta.Change> out = new ArrayList<>();
		for (Char c : creatures(room)) {
			int id = c.id();
			Mob foe = c instanceof Hero h ? Pace.foe(h) : null;
			TurnMeter turn = foe == null ? null : ((RtMob) foe).spdcoop$turn();
			Seen is = new Seen(c.pos, c.HP, state(c), foe == null ? NONE : new Beat(foe.id(), turn.from())), was = last.get(id);
			now.put(id, is);
			if (was == null) {
				out.add(add(c));
				now.put(id, new Seen(c.pos, c.HP, 0, NONE)); // an arrival says nothing about its status; the next look does
				continue;
			}
			if (was.pos != is.pos) out.add(new Delta.Change(id, Delta.KIND_MOVE, Deltas.move(c.pos % w, c.pos / w)));
			if (was.hp != is.hp) out.add(new Delta.Change(id, Delta.KIND_HP, Deltas.hp(c.HP)));
			if (was.state != is.state) out.add(new Delta.Change(id, Delta.KIND_STATE, new byte[] {(byte) is.state}));
			if (!was.beat.equals(is.beat)) out.add(new Delta.Change(id, Delta.KIND_FOE_TURN, turn == null ? Deltas.foeTurn(0, 0)
					: Deltas.foeTurn((turn.until() - turn.from()) * RealTime.turnSeconds(), (turn.until() - RealTime.world()) * RealTime.turnSeconds())));
		}
		for (Integer id : last.keySet()) {
			if (!now.containsKey(id)) out.add(new Delta.Change(id, Delta.KIND_REMOVE, new byte[0]));
		}
		last = now;
		return out;
	}

	private static int state(Char c) {
		return c instanceof Hero h && h.isAlive() && Pace.fighting(h) ? Delta.STATE_FIGHTING : 0;
	}

	/** The heroes a snapshot leaves out: everyone's but the receiver's own. */
	static List<Delta.Change> others(Room room, Hero own) {
		List<Delta.Change> out = new ArrayList<>();
		for (Hero h : room.heroes()) if (h != own) out.add(add(h));
		return out;
	}

	private static Delta.Change add(Char c) {
		return new Delta.Change(c.id(), Delta.KIND_ADD, Saves.actor(c));
	}

	/** Fallen heroes stay listed: their player is still here and still has to see the floor. */
	private static List<Char> creatures(Room room) {
		List<Char> all = new ArrayList<>(room.heroes());
		for (Mob m : room.level().mobs) if (Actor.chars().contains(m)) all.add(m);
		return all;
	}
}
