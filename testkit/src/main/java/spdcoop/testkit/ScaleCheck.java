package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import java.util.ArrayList;
import java.util.List;
import spdcoop.realtime.RtHero;
import spdcoop.server.Room;
import spdcoop.server.Rules;

/** What grows with the party: how soon enemies come back, and with the rule for it, bosses. */
final class ScaleCheck {
	private final FallCheck f;
	private NetCheck.Client a, b;
	private Hero ha, hb;
	private Room room;

	private ScaleCheck(FallCheck f) { this.f = f; }

	static void play(FallCheck f) throws Exception {
		ScaleCheck c = new ScaleCheck(f);
		try {
			c.enter();
			c.respawns();
			c.bosses();
		} finally {
			Rules.use(Rules.USUAL);
		}
	}

	private void enter() throws Exception {
		Rules.use(Rules.USUAL);
		a = f.join("ann", "WARRIOR");
		ha = f.hero(a);
		room = f.room(ha.id());
	}

	private float cooldown() {
		float[] out = {0};
		room.withHero(ha, () -> out[0] = Dungeon.level.respawnCooldown());
		return out[0];
	}

	private void go(int depth) throws Exception {
		for (NetCheck.Client c : b == null ? List.of(a) : List.of(a, b)) {
			Hero h = f.hero(c);
			FallCheck.send(f.room(h.id()), h, depth);
			f.until(200, () -> f.room(h.id()).depth() == depth);
		}
		f.until(20, () -> false);
		room = f.room(ha.id());
	}

	private static boolean near(float is, float wanted) { return Math.abs(is - wanted) < 0.02f; }

	private void respawns() throws Exception {
		go(3);
		// The clock of this computer counts in this, and the dark floors too.
		float alone = cooldown();
		b = f.join("bob", "MAGE");
		hb = f.hero(b);
		FallCheck.send(f.room(hb.id()), hb, 3);
		f.until(200, () -> f.room(hb.id()) == room);
		float two = cooldown();
		((RtHero) hb).spdcoop$afk(true);
		float away = cooldown();
		((RtHero) hb).spdcoop$afk(false);
		Rules.use(Rules.parse("respawns=normal"));
		float chosen = cooldown();
		Rules.use(Rules.USUAL);
		check("enemies come back after 2.95 turns on floor 3 for two heroes, and as in the game for one", near(two, alone * 2.95f / 50) && alone > 30 && near(away, alone) && near(chosen, alone),
				alone + " turns alone, " + two + " for two, " + away + " beside one who is AFK, " + chosen + " with the rule off");

		StairsCheck.calm(room);
		int[] limit = {0, 0};
		boolean[] seen = {false};
		List<Mob> known = new ArrayList<>();
		f.until(1600, () -> {
			for (Hero h : List.of(ha, hb)) h.HP = h.HT;
			for (Mob m : room.level().mobs) {
				if (known.contains(m)) continue;
				known.add(m);
				if (m.state == m.SLEEPING) limit[1]++;
				for (Hero h : List.of(ha, hb)) if (h.fieldOfView[m.pos]) seen[0] = true;
			}
			limit[0] = Math.max(limit[0], room.level().mobCount());
			return false;
		});
		// Three, one for each floor of the region, and up to two; a third more on a large floor.
		check("and only as many as the floor has room for, asleep and out of sight", known.size() >= 4 && limit[0] <= 11 && limit[1] == known.size() && !seen[0],
				known.size() + " came in 40 seconds, " + limit[1] + " asleep, at most " + limit[0] + " at once, seen " + seen[0]);
		go(5);
		boolean[] none = {false};
		room.withGlobals(() -> none[0] = room.level().addRespawner() == null);
		check("none come back on a boss floor", none[0], "");
	}

	private void bosses() throws Exception {
		go(5);
		Goo goo = new Goo();
		Rat rat = new Rat();
		room.withHero(ha, () -> { goo.pos = rat.pos = room.level().randomRespawnCell(goo); GameScene.add(goo); GameScene.add(rat); });
		Rules.use(Rules.USUAL);
		int plain = lost(goo), servant = 0;
		Rules.use(Rules.parse("bosses=party"));
		int party = lost(goo);
		servant = lost(rat);
		Rules.use(Rules.parse("bosses=double"));
		int twice = lost(goo);
		Rules.use(Rules.parse("bosses=party"));
		room.withHero(hb, () -> ((RtHero) hb).spdcoop$afk(true));
		int away = lost(goo);
		((RtHero) hb).spdcoop$afk(false);
		check("a boss lasts half as long again or twice as long against two, as the rule says, and nothing else does", plain == 600 && party == 400 && twice == 300 && servant == 600 && away == 600,
				"of 600 it loses " + plain + ", with the rules " + party + " and " + twice + ", a rat " + servant + ", with one hero AFK " + away);
		room.withHero(ha, () -> { for (Mob m : new ArrayList<>(room.level().mobs)) { Actor.remove(m); room.level().mobs.remove(m); } });
	}

	private static final class Rat extends com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat {}

	private int lost(Mob m) {
		int[] out = {0};
		room.withHero(ha, () -> {
			m.HP = m.HT = 5000;
			for (int i = 0; i < 20; i++) m.damage(30, new Gold());
			out[0] = 5000 - m.HP;
		});
		return out[0];
	}

	private void check(String what, boolean ok, String detail) { f.check(what, ok, detail); }
}
