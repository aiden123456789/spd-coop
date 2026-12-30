package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.Chains;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.effects.Enchanting;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.Identification;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.effects.Surprise;
import com.shatteredpixel.shatteredpixeldungeon.effects.Transmuting;
import com.shatteredpixel.shatteredpixeldungeon.effects.Wound;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.PointF;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.function.IntPredicate;
import spdcoop.server.Fx;

/** Makes the effects that the host's rules asked for with the game's own. See {@link Fx}. */
final class FxPlayer {
	/** How fast magic missiles fly, in pixels of the world a second. */
	private static final float SPEED = 200;
	/** What follows a shot never waits longer than this for it to land. */
	private static final float LONGEST = 0.6f;
	/** How soon after a creature was thrown it has to be where it was thrown to. */
	private static final float LANDS = 0.5f;

	private record Later(float at, String name, List<Integer> args, boolean mine, boolean seen) {}
	private record Thrown(int to, float until) {}
	private record Dragged(float at, int from, int to) {}

	private final IntFunction<Char> creatures;
	private final IntPredicate sees;
	private final Deque<Later> later = new ArrayDeque<>();
	private final Map<Integer, Thrown> thrown = new HashMap<>();
	/** The pushes on the screen. Each ends by putting its creature where it pushed it to. */
	private final Map<Integer, Pushing.Effect> pushes = new HashMap<>();
	/** When the chain that was thrown at a creature reaches it, and who is pulled as soon as it does. */
	private final Map<Integer, Float> chained = new HashMap<>();
	private final Map<Integer, Dragged> dragged = new HashMap<>();
	private float now, landsAt;

	FxPlayer(IntFunction<Char> creatures, IntPredicate sees) {
		this.creatures = creatures;
		this.sees = sees;
	}

	/** Another floor. */
	void clear() {
		later.clear();
		thrown.clear();
		pushes.clear();
		chained.clear();
		dragged.clear();
		landsAt = 0;
	}

	/** Called every frame before the news of the host. Everything it tells at once happened at once. */
	void frame(float time) {
		now = time;
		landsAt = 0;
		chained.values().removeIf(at -> at <= now);
		dragged.entrySet().removeIf(e -> {
			Dragged d = e.getValue();
			if (d.at > now) return false;
			Char c = creatures.apply(e.getKey());
			if (c == null || c.sprite == null || c.sprite.parent == null) return true;
			if (c.pos == d.to && (sees.test(d.from) || sees.test(d.to))) pushes.put(e.getKey(), new Pushing(c, d.from, d.to).new Effect());
			else c.sprite.place(c.pos);
			return true;
		});
		while (!later.isEmpty() && later.peek().at <= now) {
			Later l = later.poll();
			play(l.name, l.args, l.mine, l.seen);
		}
	}

	/** Something flies this far. On the host it has landed already, so what comes of it follows now, and has to wait here. */
	void flies(float pixels) { landsAt = Math.max(landsAt, now + Math.min(LONGEST, pixels / SPEED)); }

	/** Whether this creature is being shown on its way to a cell, so that it must not be put there. */
	boolean flying(Char c, int to) {
		Thrown t = thrown.remove(c.id());
		if (t != null && t.to == to && now <= t.until) return true;
		// It is somewhere else by now, thrown and then teleported for example, and must not be put back when the push ends.
		stop(c.id());
		return false;
	}

	private void stop(int id) {
		dragged.remove(id);
		Pushing.Effect push = pushes.remove(id);
		if (push != null && push.alive) push.killAndErase();
	}

	/** {@code mine} is an effect about the hero of this window, {@code seen} one about a hero who can be seen. */
	void show(String name, List<Integer> args, boolean mine, boolean seen) {
		// Where a creature is depends on this one, so it cannot wait.
		if (name.equals(Fx.PUSH) || name.equals(Fx.MISSILE) || landsAt <= now) play(name, args, mine, seen);
		else later.add(new Later(later.isEmpty() ? landsAt : Math.max(landsAt, later.peekLast().at), name, args, mine, seen));
	}

	private void play(String name, List<Integer> args, boolean mine, boolean seen) {
		if (Dungeon.hero == null || Dungeon.hero.sprite == null || Dungeon.hero.sprite.parent == null) return;
		Args a = new Args(args);
		Group layer = Dungeon.hero.sprite.parent;
		if (name.startsWith(Fx.EMIT)) {
			emit(name.substring(Fx.EMIT.length()), a);
			return;
		}
		switch (name) {
			case Fx.BEAM -> {
				int look = a.next();
				PointF from = a.place(), to = a.place();
				if (!a.seen) return;
				if (look == -1) add(layer, new Beam.SunRay(from, to));
				else if (look == Effects.Type.DEATH_RAY.ordinal()) add(layer, new Beam.DeathRay(from, to));
				else if (look == Effects.Type.HEALTH_RAY.ordinal()) add(layer, new Beam.HealthRay(from, to));
				else add(layer, new Beam.LightRay(from, to));
			}
			case Fx.LIGHTNING -> {
				List<Lightning.Arc> arcs = new ArrayList<>();
				while (a.more()) arcs.add(new Lightning.Arc(a.place(), a.place()));
				if (a.seen) layer.addToFront(new Lightning(arcs, null));
			}
			case Fx.CHAINS -> {
				Effects.Type look = Effects.Type.values()[a.next()];
				PointF from = a.place(), to = a.place();
				if (!a.seen) return;
				add(layer, new Chains(from, to, look, null));
				// As long as the game's own chain takes. On the host it has them already, and here they wait for it.
				if (a.creature != null) chained.put(a.creature.id(), now + PointF.distance(from, to) / 320f + 0.2f);
			}
			case Fx.MISSILE -> {
				int type = a.next();
				PointF from = a.place(), to = a.place();
				if (!a.seen) return;
				((MagicMissile) layer.recycle(MagicMissile.class)).reset(type, from, to, null);
				flies(PointF.distance(from, to));
			}
			case Fx.FLARE -> {
				PointF at = a.place();
				Char on = a.creature;
				int rays = a.next(), radius = a.next(), color = a.next();
				boolean light = a.next() != 0;
				float seconds = a.next() / 1000f;
				if (!a.seen || seconds <= 0) return;
				Flare f = new Flare(rays, radius).color(color, light);
				if (on != null && on.sprite != null && on.sprite.parent != null) f.show(on.sprite, seconds);
				else f.show(layer, at, seconds);
			}
			case Fx.SPLASH -> {
				PointF at = a.place();
				int w = a.next(), h = a.next();
				float dir = a.real(), cone = a.real();
				int color = a.next(), n = a.next(), every = a.next();
				Char on = a.creature;
				if (!a.seen) return;
				if (w > 0 && h > 0 && on != null && on.sprite != null) Splash.around(on.sprite, color, n);
				else if (every > 0) Splash.at(at, dir, cone, color, n, every / 1000f);
				else Splash.at(at, dir, cone, color, n);
			}
			case Fx.BLOOD -> {
				Char c = creatures.apply(a.next());
				PointF from = a.place();
				if (c != null && c.sprite != null && sees.test(c.pos)) c.sprite.bloodBurstA(from, a.next());
			}
			case Fx.WOUND, Fx.SURPRISE -> {
				Char c = creatures.apply(a.next());
				int cell = a.next();
				float angle = a.real();
				if (!sees.test(cell)) return;
				boolean wound = name.equals(Fx.WOUND), on = c != null && c.sprite != null && c.sprite.parent != null;
				if (wound && on) Wound.hit(c, angle);
				else if (wound) Wound.hit(cell, angle);
				else if (on) Surprise.hit(c, angle);
				else Surprise.hit(cell, angle);
			}
			case Fx.IDENTIFY -> {
				PointF at = a.place();
				if (a.seen) add(layer, new Identification(at));
			}
			case Fx.SPELL -> {
				Char c = shown(a.next());
				if (c != null) SpellSprite.show(c, a.next(), a.real(), a.real(), a.real());
			}
			case Fx.ENCHANT -> {
				Char c = shown(a.next());
				if (c != null) Enchanting.show(c, picture(a.next(), a.next() != 0 ? new ItemSprite.Glowing(a.next()) : null));
			}
			case Fx.TRANSMUTE -> {
				Char c = shown(a.next());
				if (c != null) Transmuting.show(c, picture(a.next(), null), picture(a.next(), null));
			}
			case Fx.TALENTS -> {
				Char c = shown(a.next());
				if (c != null) Transmuting.show(c, Talent.values()[a.next()], Talent.values()[a.next()]);
			}
			case Fx.BLAST -> {
				int cell = a.next();
				if (sees.test(cell)) WandOfBlastWave.BlastWave.blast(cell, a.real(), a.next());
			}
			case Fx.RIPPLE -> {
				int cell = a.next();
				if (sees.test(cell)) GameScene.ripple(cell);
			}
			case Fx.DISCOVER -> {
				int cell = a.next();
				if (mine || sees.test(cell)) GameScene.discoverTile(cell, a.next());
			}
			case Fx.SLAIN -> GameScene.bossSlain();
			case Fx.STARS -> { if (mine) GameScene.showlevelUpStars(); }
			case Fx.PUSH -> push(a);
			case Fx.FLASH -> {
				int color = a.next();
				boolean light = a.next() != 0;
				if (mine || a.next() != 0 && seen) GameScene.flash(color, light);
			}
			case Fx.SHAKE -> {
				float strength = a.real(), seconds = a.real();
				if (mine || a.next() != 0 && seen) PixelScene.shake(strength, seconds);
			}
			default -> { } // a newer host
		}
	}

	private static void add(Group to, Gizmo what) { to.add(what); }

	private void push(Args a) {
		int id = a.next(), from = a.next(), to = a.next();
		Char c = creatures.apply(id);
		if (c == null || c.sprite == null || c.sprite.parent == null || from == to || !sees.test(from) && !sees.test(to)) return;
		c.sprite.interruptMotion();
		thrown.put(id, new Thrown(to, now + LANDS));
		stop(id);
		Float reached = chained.remove(id);
		if (reached != null && reached > now) {
			dragged.put(id, new Dragged(reached, from, to));
			return;
		}
		pushes.put(id, new Pushing(c, from, to).new Effect()); // puts itself on the screen
	}

	private void emit(String name, Args a) {
		int how = a.next();
		PointF at = a.place();
		Char c = a.creature;
		int w = a.next(), h = a.next();
		float every = a.next() / 1000f;
		int n = a.next();
		// Some rise from the lower edge of their cell, which is the upper edge of the next.
		if (!a.seen && !a.sees(at.x + w / 2f, at.y - 1)) return;
		Emitter.Factory what = Fx.factory(name);
		if (what == null || n <= 0) return;
		boolean on = c != null && c.sprite != null;
		Emitter e = on && how == Fx.BODY ? c.sprite.emitter() : on && how == Fx.BOTTOM ? c.sprite.bottomEmitter()
				: how == Fx.FLOOR ? GameScene.floorEmitter() : GameScene.emitter();
		if (e == null) return;
		if (!on || how == Fx.OVER || how == Fx.FLOOR) {
			float half = Fx.CELL / 2f;
			if (how == Fx.BODY) e.pos(at.x - half, at.y - half, Fx.CELL, Fx.CELL);
			else if (how == Fx.BOTTOM) e.pos(at.x - half, at.y + half, Fx.CELL, 0);
			else e.pos(at.x, at.y, w, h);
		}
		e.start(what, every, n);
	}

	/** This creature, if the player can see it. */
	private Char shown(int id) {
		Char c = creatures.apply(id);
		return c != null && c.sprite != null && c.sprite.parent != null && sees.test(c.pos) ? c : null;
	}

	private static Item picture(int image, ItemSprite.Glowing glow) {
		Item it = new Item() {
			@Override public ItemSprite.Glowing glowing() { return glow; }
		};
		it.image = image;
		return it;
	}

	/** Reads the numbers one after the other. */
	private final class Args {
		private final List<Integer> all;
		private int i;
		/** The creature that the last place belongs to, if it is here. */
		private Char creature;
		/** Whether any of the places can be seen. */
		private boolean seen;

		Args(List<Integer> all) { this.all = all; }

		boolean more() { return i < all.size(); }
		int next() { return all.get(i++); }
		float real() { return Float.intBitsToFloat(next()); }

		boolean sees(float x, float y) {
			int w = Dungeon.level.width(), cx = (int) Math.floor(x / Fx.CELL), cy = (int) Math.floor(y / Fx.CELL);
			return cx >= 0 && cx < w && cy >= 0 && sees.test(cx + cy * w);
		}

		PointF place() {
			int id = next(), x = next(), y = next(), dx = next(), dy = next();
			creature = id == 0 ? null : creatures.apply(id);
			seen |= creature != null ? sees.test(creature.pos) : sees(x, y);
			if (creature == null || creature.sprite == null) return new PointF(x, y);
			PointF p = creature.sprite.center();
			return new PointF(p.x + dx, p.y + dy);
		}
	}
}
