package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TimeStasis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pylon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfDisintegration;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfPrismaticLight;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfTransfusion;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import spdcoop.api.Difficulty;
import spdcoop.net.Messages;
import spdcoop.realtime.Settings;
import spdcoop.server.Fx;
import spdcoop.server.Room;

/** What the rules draw besides sprites reaches both players' windows, in the right place. And a hero out of time is soon back. */
final class FxCheck {
	private final FallCheck f;
	private NetCheck.Client a, b;
	private Hero ha, hb;
	private Room room;

	private FxCheck(FallCheck f) { this.f = f; }

	static void play(FallCheck f) throws Exception {
		Settings.difficulty(Difficulty.NORMAL);
		FxCheck c = new FxCheck(f);
		c.a = f.join("ann", "WARRIOR");
		c.b = f.join("bob", "MAGE");
		c.ha = f.hero(c.a);
		c.hb = f.hero(c.b);
		c.room = f.room(c.ha.id());
		c.wands();
		c.curses();
		c.coil();
		c.stasis();
	}

	/** An empty hall: ann at its left side, bob below her, and a rat five steps to her right. */
	private Rat hall() throws Exception {
		for (NetCheck.Client c : List.of(a, b)) c.send(new Messages.Ping(0)); // so many short waits would look like two dead lines
		StairsCheck.calm(room);
		Level l = room.level();
		int w = l.width();
		Rat rat = new Rat();
		room.withHero(ha, () -> {
			for (int c = 0; c < l.length(); c++) {
				if (!l.insideMap(c)) continue;
				l.heaps.remove(c);
				l.traps.remove(c);
				l.plants.remove(c);
				Level.set(c, Terrain.EMPTY, l);
			}
			l.blobs.clear();
			ha.pos = 10 + 10 * w;
			hb.pos = 10 + 11 * w;
			rat.pos = 15 + 10 * w;
			rat.HP = rat.HT = 5000;
			rat.state = rat.PASSIVE;
			GameScene.add(rat);
			Dungeon.observe();
		});
		room.withHero(hb, Dungeon::observe);
		f.until(20, () -> false);
		a.effects.clear();
		b.effects.clear();
		return rat;
	}

	/** Zaps as a player's click would, and gives the effects that both players were told of. */
	private List<Messages.Pose> zap(Wand wand, int cell) throws Exception {
		room.withHero(ha, () -> {
			user(ha);
			Ballistica bolt = new Ballistica(ha.pos, cell, wand.collisionProperties(cell));
			wand.fx(bolt, () -> wand.onZap(bolt));
		});
		f.until(4, () -> false);
		return new ArrayList<>(a.effects);
	}

	private static void user(Hero h) {
		try {
			Field u = Item.class.getDeclaredField("curUser");
			u.setAccessible(true);
			u.set(null, h);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static Messages.Pose first(List<Messages.Pose> all, String name) {
		return all.stream().filter(p -> p.name().equals(name)).findFirst().orElse(null);
	}

	/** Whether the place that begins at number {@code i} is in this cell. */
	private boolean in(Messages.Pose p, int i, int cell) {
		int w = room.level().width();
		return p.args().get(i + 1) / Fx.CELL == cell % w && p.args().get(i + 2) / Fx.CELL == cell / w;
	}

	private void wands() throws Exception {
		Rat rat = hall();
		List<Messages.Pose> d = zap(new WandOfDisintegration(), rat.pos);
		Messages.Pose ray = first(d, Fx.BEAM);
		f.check("the ray of disintegration goes from the hero through the enemy, for both players",
				ray != null && first(b.effects, Fx.BEAM) != null && ray.args().get(0) == Effects.Type.DEATH_RAY.ordinal() && ray.args().get(1) == ha.id()
						&& in(ray, 1, ha.pos) && ray.args().get(8) / Fx.CELL == ha.pos / room.level().width() && ray.args().get(7) / Fx.CELL >= rat.pos % room.level().width(), "" + names(d));

		rat = hall();
		List<Messages.Pose> l = zap(new WandOfLightning(), rat.pos);
		Messages.Pose arc = first(l, Fx.LIGHTNING);
		f.check("lightning goes from the hero to the enemy", arc != null && arc.args().get(0) == ha.id() && arc.args().get(Fx.PLACE) == rat.id() && in(arc, Fx.PLACE, rat.pos), "" + names(l));

		StringBuilder missing = new StringBuilder();
		Object[][] kinds = {{new WandOfFireblast(), Fx.MISSILE}, {new WandOfPrismaticLight(), Fx.BEAM}, {new WandOfTransfusion(), Fx.BEAM}, {new WandOfBlastWave(), Fx.BLAST}};
		for (Object[] k : kinds) {
			rat = hall();
			List<Messages.Pose> got = zap((Wand) k[0], rat.pos);
			if (first(got, (String) k[1]) == null) missing.append(k[0].getClass().getSimpleName()).append(' ').append(names(got)).append("; ");
		}
		f.check("fire, light, blood and blast wands show what they do", missing.length() == 0, missing.toString());

		rat = hall();
		int from = rat.pos;
		int id = rat.id();
		room.withHero(ha, () -> {
			Rat r = (Rat) Actor.findById(id);
			WandOfBlastWave.throwChar(r, new Ballistica(r.pos, r.pos + 3, Ballistica.MAGIC_BOLT), 3, false, false, ha);
			ha.attack(r);
		});
		f.until(4, () -> false);
		Messages.Pose push = first(a.effects, Fx.PUSH);
		f.check("a creature that is thrown is shown on its way", push != null && push.args().equals(List.of(id, from, from + 3)), "" + names(a.effects));
		boolean blood = f.until(400, () -> {
			room.withHero(ha, () -> ha.attack((Char) Actor.findById(id)));
			return first(a.effects, Fx.BLOOD) != null;
		});
		f.check("blows draw blood", blood, "" + names(a.effects));
		room.withHero(ha, () -> {
			GameScene.flash(0x80FFFFFF);
			GameScene.bossSlain();
		});
		f.until(4, () -> false);
		f.check("a flash of light and the end of a boss are told", first(a.effects, Fx.FLASH) != null && first(b.effects, Fx.SLAIN) != null, "");
	}

	private static Set<String> names(List<Messages.Pose> all) {
		Set<String> out = new LinkedHashSet<>();
		for (Messages.Pose p : all) out.add(p.name());
		return out;
	}

	/** Every curse of a wand once. All the particles that it sends must be known to the window. */
	private void curses() throws Exception {
		Set<String> particles = new LinkedHashSet<>(), unknown = new LinkedHashSet<>(), silent = new LinkedHashSet<>();
		int kinds = 0, failed = f.failures();
		for (Class<?> k : CursedWand.class.getDeclaredClasses()) {
			if (!CursedWand.CursedEffect.class.isAssignableFrom(k) || k == CursedWand.CursedEffect.class) continue;
			if (k.getSimpleName().contains("InterFloor") || k.getSimpleName().contains("SinkHole") || k.getSimpleName().contains("AbortRetry")) continue; // these change the floor or ask something
			Rat rat = hall();
			CursedWand.CursedEffect e = (CursedWand.CursedEffect) k.getConstructor().newInstance();
			Wand origin = new WandOfLightning();
			room.withHero(ha, () -> {
				user(ha);
				Ballistica bolt = new Ballistica(ha.pos, rat.pos, Ballistica.MAGIC_BOLT);
				if (e.valid(origin, ha, bolt, false)) e.FX(origin, ha, bolt, () -> e.effect(origin, ha, bolt, false));
			});
			f.until(40, () -> false);
			if (a.effects.isEmpty()) silent.add(k.getSimpleName());
			for (Messages.Pose p : a.effects) {
				if (!p.name().startsWith(Fx.EMIT)) continue;
				String what = p.name().substring(Fx.EMIT.length());
				particles.add(what);
				if (Fx.factory(what) == null) unknown.add(what);
			}
			kinds++;
			room.withHero(ha, () -> { for (Buff x : ha.buffs()) if (x instanceof TimeStasis) x.detach(); });
		}
		f.check("cursed wands show what they do, with particles that every window has", kinds > 25 && particles.size() > 5 && unknown.isEmpty() && f.failures() == failed,
				kinds + " curses, " + particles.size() + " kinds of particle, unknown " + unknown + ", only bolts or sprites: " + silent);
	}

	private void coil() throws Exception {
		hall();
		Pylon p = new Pylon();
		room.withHero(ha, () -> {
			p.pos = ha.pos + 3;
			GameScene.add(p);
			p.activate();
		});
		f.until(200, () -> false);
		boolean right = true;
		Set<Integer> to = new LinkedHashSet<>();
		int w = room.level().width();
		for (Messages.Pose l : a.effects) {
			if (!l.name().equals(Fx.LIGHTNING)) continue;
			int cell = l.args().get(Fx.PLACE + 1) / Fx.CELL + l.args().get(Fx.PLACE + 2) / Fx.CELL * w;
			to.add(cell);
			right &= l.args().get(0) == p.id() && room.level().adjacent(cell, p.pos);
		}
		f.check("a coil's lightning goes round it", right && to.size() == 8, to.size() + " cells");
	}

	/** Aiden was held for more than a minute by a cursed wand, and saw no reason and no end. */
	private void stasis() throws Exception {
		for (boolean boss : new boolean[] {false, true}) {
			hall();
			Goo goo = new Goo();
			if (boss) room.withHero(ha, () -> {
				goo.pos = ha.pos + 4;
				GameScene.add(goo);
				goo.aggro(ha);
				goo.state = goo.HUNTING;
			});
			// Alone with it, as in solo play: otherwise it turns on the friend, which is right too.
			if (boss) room.withHero(hb, () -> hb.pos = 3 + 3 * room.level().width());
			f.until(10, () -> false);
			float took = held();
			if (boss) back = String.format("%d steps away", room.level().distance(goo.pos, ha.pos));
			TimeStasis seen = a.own.buff(TimeStasis.class);
			boolean after = !boss || f.until(800, () -> goo.state == goo.HUNTING);
			boolean[] acts = {false};
			int from = ha.pos;
			a.send(new Messages.Move(0, -1));
			acts[0] = f.until(200, () -> ha.pos != from);
			f.check("a cursed wand holds its user for a few seconds" + (boss ? " in a boss fight, and the boss comes back for them" : "") + ", with the turns left on an icon",
					took > 1 && took < 6.5f && icons.size() >= 8 && icons.get(0) <= 20 && icons.get(icons.size() - 1) <= 3 && after && acts[0] && ha.paralysed == 0 && ha.invisible == 0,
					String.format("%.1f s, icon %s, boss back %s, it was %s, acts again %s", took, icons, after, back, acts[0]));
			boolean gone = seen == null || f.until(40, () -> a.own.buff(TimeStasis.class) == null);
			f.check("and then the icon is gone", gone, "");
		}
	}

	private String back = "";
	private final List<Integer> icons = new ArrayList<>();

	private float held() throws Exception {
		icons.clear();
		room.withHero(ha, () -> {
			user(ha);
			new CursedWand.Petrify().effect(new WandOfLightning(), ha, new Ballistica(ha.pos, ha.pos + 3, Ballistica.MAGIC_BOLT), false);
		});
		int[] beats = {0};
		f.until(4000, () -> {
			beats[0]++;
			room.withHero(ha, () -> {
				TimeStasis t = ha.buff(TimeStasis.class);
				if (t == null || t.icon() != BuffIndicator.TIME) return;
				int n = Integer.parseInt(t.iconTextDisplay());
				if (icons.isEmpty() || icons.get(icons.size() - 1) != n) icons.add(n);
			});
			return ha.buff(TimeStasis.class) == null;
		});
		return beats[0] / 40f;
	}
}
