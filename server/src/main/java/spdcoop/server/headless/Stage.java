package spdcoop.server.headless;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.files.FileHandle;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HallowedGround;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Eye;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Spinner;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.tweeners.Tweener;
import com.watabou.utils.Callback;
import com.watabou.utils.FileUtils;
import com.watabou.utils.GameSettings;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.RectF;
import com.watabou.utils.Reflection;
import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.WeakHashMap;
import spdcoop.realtime.Owners;
import spdcoop.server.Fx;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RatSprite;

/** Stand-ins for the window, files and sprites. Effects finish at once, so rules never wait. */
public final class Stage {
	private Stage() {}

	/** Puts the choices the rules ask for to a player. */
	public interface Asker {
		void cell(CellSelector.Listener listener);
		void item(WndBag.ItemSelector selector);
		void window(Window window);
	}

	/** Who answers for the current hero, or null when nobody does: then nothing is chosen. */
	public static Asker asker;

	/** Hears about heroes who run out of health. Without one, death works as in solo play. */
	public interface Mourner {
		void fallen(Hero h, Object cause);
		/** The hero has an ankh, and the rules have just asked what they want to keep. */
		void dying(Hero h);
		/** The hero has an ankh. Whether they lie there first and choose when to use it, since a friend could help them up. */
		boolean waits(Hero h, Object cause);
		/** Whether this hero is down already. */
		boolean down(Hero h);
	}

	public static Mourner mourner;
	/** Runs something with another hero of the current floor as the one it is about. */
	public static java.util.function.BiConsumer<Hero, Runnable> turn;
	/** All the heroes of the floor being run, for rules that share what one hero earned. Null in solo play. */
	public static java.util.function.Supplier<java.util.List<Hero>> party;

	/** Those and whoever else has a share in what is earned here: a duel is fought away from the floor, and its friends are paid all the same. */
	public static java.util.function.Supplier<java.util.List<Hero>> sharers;

	/** A duelist and the enemy she has just challenged. Null in solo play. */
	public static java.util.function.BiConsumer<Hero, com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob> duel;
	/** The floor being run is one of a duel, with nobody else on it. */
	public static boolean apart;

	/** A fight is about to seal behind the hero it is about: are all the other living heroes of
	 *  the floor on cells that count as inside? True lets the seal go ahead; false holds it open. */
	public static java.util.function.BiPredicate<Hero, java.util.function.IntPredicate> allInside;

	/** The floor was rebuilt: every hero who cannot walk to this cell any more is put near it. Null in solo play. */
	public static java.util.function.IntConsumer gather;

	/** Hears which hero opens what kind of heap on the floor being run. Null in solo play. */
	public static java.util.function.BiConsumer<Hero, Heap.Type> looted;
	/** Hears that the boss of the floor being run has fallen. Null in solo play. */
	public static Runnable slain;

	/** Told which screen the rules want to open in place of the dungeon, about the current hero. */
	public static java.util.function.Consumer<Class<?>> door;

	/** How many heroes of the whole run are up and at the keyboard, while a server rules. Null in solo play. */
	public static java.util.function.IntSupplier playing;

	/** Quest rewards, one per hero of the run, while a server rules. Null in solo play. */
	public static spdcoop.server.QuestRewards rewards;

	public static void leave(Class<?> scene) {
		if (door != null) door.accept(scene);
	}

	/** Work meant for the drawing thread is mostly a window to open. With nobody to see it, it is left out. */
	public static void later(Callback what) {
		if (asker != null && what != null) what.call();
	}

	/** Brings the game up with no window: fake app, files, settings and camera. Idempotent enough for one test run. */
	public static void boot() {
		Gdx.app = proxy(Application.class);
		// A screen of one pixel, for the text that measures itself against it.
		Gdx.graphics = (Graphics) Proxy.newProxyInstance(Stage.class.getClassLoader(), new Class<?>[] {Graphics.class}, (p, m, a) -> {
			Class<?> r = m.getReturnType();
			return r == int.class ? (Object) 1 : r == float.class ? (Object) 1f : r == boolean.class ? (Object) false : r == long.class ? (Object) 0L : null;
		});
		Gdx.files = (Files) Proxy.newProxyInstance(Stage.class.getClassLoader(), new Class<?>[] {Files.class}, (p, m, a) -> {
			if (m.getName().equals("absolute")) return new FileHandle(new File((String) a[0]));
			if (m.getReturnType() == FileHandle.class) return new JarFile((String) a[0]);
			return m.getReturnType() == boolean.class ? (Object) true : "";
		});
		GameSettings.set(proxy(Preferences.class));
		FileUtils.setDefaultFileProperties(Files.FileType.Absolute, new File(System.getProperty("spdcoop.saves", "saves")).getAbsolutePath() + "/");
		com.badlogic.gdx.utils.GdxNativesLoader.load();
		Game.versionCode = 937;
		Game.version = "4.0.4";
		// Teleports and pulls move the main camera to follow the hero.
		com.watabou.noosa.Camera.main = new com.watabou.noosa.Camera(0, 0, 256, 256, 1f);
		// The rules build their windows even here; see WindowText.
		com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene.uiCamera = new com.watabou.noosa.Camera(0, 0, 256, 256, 1f);
		com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene.defaultZoom = 1;
		com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene.pixelFont = com.watabou.noosa.BitmapText.Font.colorMarked(
				com.watabou.gltextures.TextureCache.get(com.shatteredpixel.shatteredpixeldungeon.Assets.Fonts.PIXELFONT), 0x00000000,
				com.watabou.noosa.BitmapText.Font.LATIN_FULL);
		Game.platform = new NoScreen();
		// Some rules ask it which enemy the player has marked, which is nobody here, or take that mark away.
		new com.shatteredpixel.shatteredpixeldungeon.ui.TargetHealthIndicator();
	}

	public static void enter(Level level) {
		Dungeon.level = level;
		PathFinder.setMapSize(level.width(), level.height());
	}

	/** Gives everything on the floor a stand-in sprite. */
	public static void dress(Level level, Iterable<Hero> heroes) {
		for (Hero h : heroes) {
			dress(h);
			h.fieldOfView = new boolean[level.length()];
		}
		for (Mob m : level.mobs) dress(m);
		for (Blob b : level.blobs.values()) emit(b);
		for (Heap h : level.heaps.valueList()) add(h);
	}

	public static void add(Heap heap) {
		if (heap.sprite == null) heap.sprite = new Dropped();
	}

	public static void add(Blob gas) {
		if (gas instanceof HallowedGround.HallowedTerrain) Owners.claim(gas); // it heals and shields by its priest's talents
		Actor.add(gas);
		emit(gas);
	}

	/** Gives gas or water an emitter, which never emits without a window. Some rules add an effect beside it, so it is somewhere. */
	public static void emit(Blob gas) {
		new BlobEmitter(gas).parent = new Effects(); // its constructor hands it to the blob
	}

	public static void add(Mob mob, float delay) {
		Dungeon.level.mobs.add(mob);
		Owners.made(mob);
		dress(mob);
		Actor.addDelayed(mob, (float) Math.ceil(Actor.now() + delay) - Actor.now());
		mob.spendToWhole();
	}

	public static Emitter emitter() { return new Silent(null, Fx.OVER); }

	/** For what lies under everything that stands on the floor. */
	public static Emitter floorEmitter() { return new Silent(null, Fx.FLOOR); }

	/** Draws nothing itself, and tells the windows what it was asked for. */
	private static final class Silent extends Emitter {
		private final Char of;
		private final int how;
		private PointF at = new PointF();

		Silent(Char of, int how) {
			this.of = of;
			this.how = how;
		}

		@Override public void pos(PointF p) {
			super.pos(p);
			at = p;
		}

		@Override public void pos(float x, float y, float w, float h) {
			super.pos(x, y, w, h);
			at = new PointF(x, y);
		}

		@Override public void pos(com.watabou.noosa.Visual v) {
			super.pos(v);
			if (v instanceof CharSprite s && s.ch != null) at = middle(s.ch);
		}

		/** The rules' own dice are not to be thrown for the delay. */
		@Override public void startDelayed(Factory f, float interval, int quantity, float delay) { start(f, interval, quantity); }

		/** One that never ends belongs to an effect or a gas, and every window has those itself. */
		@Override public void start(Factory f, float interval, int quantity) {
			if (sink == null || quantity <= 0 || f == null) return;
			String name = Fx.name(f);
			if (name == null) return;
			PointF p = of == null ? at : middle(of);
			// Spread over a creature that did not make it: the same as if it had.
			boolean body = how == Fx.OVER && target instanceof CharSprite s && s.ch != null;
			int[] out = new int[Fx.PLACE + 5];
			out[0] = body ? Fx.BODY : how;
			int i = Fx.place(out, 1, p);
			out[i++] = Math.round(width);
			out[i++] = Math.round(height);
			out[i++] = Math.round(interval * 1000);
			out[i] = quantity;
			fx(Fx.EMIT + name, out);
		}
	}

	private static PointF middle(Char c) { return new Fx.Middle(c, Dungeon.level); }

	/** Where the middle of this is, if it is a creature's sprite: those are nowhere here. */
	public static PointF center(Object visual, PointF real) {
		return visual instanceof CharSprite s && s.ch != null && Dungeon.level != null ? middle(s.ch) : real;
	}

	/** An effect for the windows to make. See {@link Fx}. */
	public static void fx(String name, int... args) {
		if (sink != null) sink.fx(name, args);
	}

	/** The same between two places. */
	public static void between(String name, int kind, PointF from, PointF to) {
		int[] out = new int[1 + 2 * Fx.PLACE];
		out[0] = kind;
		Fx.place(out, Fx.place(out, 1, from), to);
		fx(name, out);
	}

	public static void splash(PointF p, float w, float h, float dir, float cone, int color, int n, float interval) {
		if (n <= 0) return;
		int[] out = new int[Fx.PLACE + 7];
		int i = Fx.place(out, 0, p);
		out[i++] = Math.round(w);
		out[i++] = Math.round(h);
		out[i++] = Float.floatToIntBits(dir);
		out[i++] = Float.floatToIntBits(cone);
		out[i++] = color;
		out[i++] = n;
		out[i] = Math.round(interval * 1000);
		fx(Fx.SPLASH, out);
	}

	/** A blow drew blood. */
	public static void blood(Object sprite, PointF from, int damage) {
		if (!(sprite instanceof CharSprite s) || s.ch == null) return;
		int[] out = new int[Fx.PLACE + 2];
		out[0] = s.ch.id();
		out[Fx.place(out, 1, from)] = damage;
		fx(Fx.BLOOD, out);
	}

	/** While something is only for one player to see and hear, their hero. */
	private static Hero only;

	/** The hero whose player alone is shown what the rules do now, or null. */
	public static Hero only() { return only; }

	/** Runs something that nobody but this hero's player sees and hears. */
	public static void privately(Hero h, Runnable what) {
		Runnable r = () -> {
			Hero before = only;
			only = h;
			try {
				what.run();
			} finally {
				only = before;
			}
		};
		if (turn == null || Dungeon.hero == h) r.run();
		else turn.accept(h, r);
	}

	/** Whether what the rules do now is to be seen by more than the hero it is about. A flash from a scroll is not. */
	public static int forAll() { return spdcoop.realtime.RealTime.acting() instanceof Hero ? 0 : 1; }

	/** Set between firing a bolt and its first look at where it goes. */
	private static boolean told;

	/** A magic missile that no creature's bolt has told about. */
	public static void missile(int type, PointF from, PointF to) {
		if (!told) between(Fx.MISSILE, type, from, to);
		told = false;
	}

	private static final class Dropped extends ItemSprite {
		@Override public ItemSprite view(Heap h) { return this; }
		@Override public void link(Heap h) { heap = h; }
		@Override public void place(int cell) {}
		@Override public void drop() {}
		@Override public void drop(int from) {}
	}

	/** A creature that was thrown lands. It is about that hero, or else about whoever threw it. */
	public static void landed(Char who, Hero by, Callback done) {
		Hero about = who instanceof Hero h ? h : by;
		if (turn == null || party == null || about == null || !party.get().contains(about)) done.call();
		else turn.accept(about, done::call);
	}

	/** Runs an effect's completion callback straight away instead of showing the effect. */
	private static final class Effects extends Group {
		@Override public Gizmo add(Gizmo g) { finish(g); return g; }
		@Override public Gizmo addToFront(Gizmo g) { return add(g); }
		@Override public Gizmo addToBack(Gizmo g) { return add(g); }
		@Override public Gizmo recycle(Class<? extends Gizmo> c) { return Reflection.newInstance(c); }

		static void finish(Gizmo g) {
			if (g instanceof Tweener t) {
				// Some rules go on in here, such as what comes after a delay. The one of the game's own tells the listener.
				for (Class<?> k = t.getClass(); k != Gizmo.class; k = k.getSuperclass()) {
					try {
						Method m = k.getDeclaredMethod("onComplete");
						m.setAccessible(true);
						m.invoke(t);
						return;
					} catch (NoSuchMethodException e) {
						// keep looking in the parent class
					} catch (ReflectiveOperationException e) {
						throw new IllegalStateException(e);
					}
				}
				return;
			}
			for (Class<?> k = g.getClass(); k != null && k != Gizmo.class; k = k.getSuperclass()) {
				for (Field f : k.getDeclaredFields()) {
					if (f.getType() != Callback.class) continue;
					try {
						f.setAccessible(true);
						Callback done = (Callback) f.get(g);
						if (done == null) continue;
						f.set(g, null);
						done.call();
						return;
					} catch (IllegalAccessException e) {
						throw new IllegalStateException(e);
					}
				}
			}
		}
	}

	/**
	 * Gives a creature an object of its real sprite class, made without running the constructor.
	 * In test runs the loader turns every sprite method into a no-op (see HeadlessSprites), so the
	 * object only carries the fields game rules read.
	 */
	public static CharSprite dress(Char c) { return c.sprite = picture(c); }

	/** The same without giving it to them. */
	public static CharSprite picture(Char c) {
		Class<? extends CharSprite> k = c instanceof Mob m && m.spriteClass != null ? m.spriteClass
				: c instanceof Hero ? HeroSprite.class : RatSprite.class;
		CharSprite s = (CharSprite) blank(k);
		s.ch = c;
		s.parent = new Effects();
		s.visible = true;
		return s;
	}

	private static final StageScene SCENE = new StageScene();

	public static com.watabou.noosa.Scene scene() { return SCENE; }

	/** Finishes effects at once, and hands out stubbed sprite objects (see HeadlessSprites). */
	private static final class StageScene extends com.watabou.noosa.Scene {
		@Override public Gizmo add(Gizmo g) { Effects.finish(g); return g; }
		@Override public Gizmo addToFront(Gizmo g) {
			// The windows for choosing a trinket come this way.
			if (!(g instanceof Window w)) return add(g);
			if (asker != null) asker.window(w);
			return g;
		}
		@Override public Gizmo addToBack(Gizmo g) { return add(g); }
		@Override public Gizmo recycle(Class<? extends Gizmo> c) {
			return c.getName().startsWith("com.shatteredpixel.shatteredpixeldungeon.sprites.") ? (Gizmo) blank(c) : Reflection.newInstance(c);
		}
	}

	/** An object of a stubbed sprite class with its engine base fields filled in. */
	static Object blank(Class<?> k) {
		try {
			Object s = UNSAFE.allocateInstance(k);
			MovieClip base = new MovieClip();
			for (Class<?> b = MovieClip.class; b != Object.class; b = b.getSuperclass()) {
				for (Field f : b.getDeclaredFields()) {
					if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
					f.setAccessible(true);
					// A window can show the picture of a creature, as the one of the warp beacon does, and copies this.
					f.set(s, f.getType() == RectF.class ? new RectF() : f.get(base));
				}
			}
			return s;
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static final Map<CharSprite, Integer> ATTACKS = new WeakHashMap<>();

	/** Swings shown by this creature's sprite so far. */
	public static int attacks(Char c) { return c.sprite == null ? 0 : ATTACKS.getOrDefault(c.sprite, 0); }

	/** Told about each swing by a creature dressed here. A room points it at its own sink. */
	public static spdcoop.server.Stands.Sink sink;

	/** A bolt of the game's own {@code type} leaves this sprite for a cell. */
	public static void bolt(int type, Object from, int to) {
		told = from instanceof CharSprite s && s.ch != null;
		if (sink != null && told) sink.bolt(type, ((CharSprite) from).ch, to);
	}

	/** An item flies from one place to another; each is a cell, a creature's sprite, or something not worth telling. */
	public static void thrown(Object from, Object to, Object item) {
		if (sink == null || !(item instanceof Item i)) return;
		int a = cell(from), b = cell(to);
		if (a >= 0 && b >= 0) sink.thrown(i.image(), a, b);
	}

	private static int cell(Object place) {
		return place instanceof Integer i ? i : place instanceof CharSprite s && s.ch != null ? s.ch.pos : -1;
	}

	/** Text a creature's sprite was asked to show above itself. */
	public static void status(Object sprite, int color, String text, int icon, Object[] args) {
		if (sink == null || text == null || !(sprite instanceof CharSprite s) || s.ch == null) return;
		sink.record("status");
		sink.status(s.ch, color, args.length > 0 ? Messages.format(text, args) : text, icon);
	}

	/** Any other thing a creature's sprite was asked to show. */
	public static void pose(Object sprite, String name, int[] args) {
		if (!(sprite instanceof CharSprite s) || s.ch == null) return;
		if (sink != null) sink.pose(s.ch, name, args);
		// In a window the blow lands when these animations end.
		if (name.equals("pumpAttack")) s.ch.onAttackComplete();
		else if (name.equals("slam") && s.ch instanceof DM300 d) d.onSlamComplete();
	}

	public static void sound(Object name, float volume, float pitch) {
		if (sink != null && name instanceof String s) sink.sound(s, volume, pitch);
	}

	public static void checked(int cell, int source) {
		if (sink != null) sink.checked(cell, source);
	}

	public static void warning(int cell, float delay) {
		if (sink != null) sink.warning(cell, delay);
	}

	/** Called by every patched sprite method that would animate and then report back. */
	public static void spriteAction(Object sprite, String name, int cell, Callback done) {
		if (name.equals("attack") && sprite instanceof CharSprite s) {
			ATTACKS.merge(s, 1, Integer::sum);
			if (sink != null && s.ch != null) {
				sink.record(name);
				sink.swing(s.ch, cell);
			}
		} else if (cell >= 0) {
			pose(sprite, name, new int[] {cell});
		}
		if (done != null) {
			done.call();
			return;
		}
		Char ch = sprite instanceof CharSprite s ? s.ch : null;
		if (ch == null) return;
		switch (name) {
			case "attack" -> ch.onAttackComplete();
			case "operate" -> ch.onOperateComplete();
			case "zap" -> zapLanded(ch);
			default -> { }
		}
	}

	/** Patched sprite methods that return a point or an emitter get one of these. */
	public static Object spriteObject(Object sprite, String kind, String method) {
		Char c = sprite instanceof CharSprite s ? s.ch : null;
		boolean known = c != null && Dungeon.level != null;
		if (kind.equals("point")) return known && !method.equals("worldToCamera") ? middle(c) : new PointF();
		if (!known) return emitter();
		return new Silent(c, method.equals("centerEmitter") ? Fx.OVER : method.equals("bottomEmitter") ? Fx.BOTTOM : Fx.BODY);
	}

	/** Each original sprite calls its own creature's method when the bolt lands. */
	private static void zapLanded(Char ch) {
		if (ch instanceof Spinner s) {
			s.shootWeb();
			return;
		}
		if (ch instanceof Eye e) e.deathGaze();
		if (ch instanceof Eye || ch instanceof DM100) {
			ch.next();
			return;
		}
		for (Class<?> k = ch.getClass(); k != null; k = k.getSuperclass()) {
			try {
				Method m = k.getDeclaredMethod("onZapComplete");
				m.setAccessible(true);
				m.invoke(ch);
				return;
			} catch (NoSuchMethodException e) {
				// keep looking in the parent class
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		}
	}

	private static final sun.misc.Unsafe UNSAFE;
	static {
		try {
			Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
			f.setAccessible(true);
			UNSAFE = (sun.misc.Unsafe) f.get(null);
		} catch (ReflectiveOperationException e) {
			throw new ExceptionInInitializerError(e);
		}
	}

	private static final class JarFile extends FileHandle {
		private final String name;

		JarFile(String name) {
			super(new File(name), Files.FileType.Classpath);
			this.name = name;
		}

		@Override public InputStream read() { return Stage.class.getResourceAsStream("/" + name); }
		@Override public boolean exists() { return Stage.class.getResource("/" + name) != null; }
	}

	private static final java.util.Map<String, Object> PREFS = new java.util.HashMap<>();

	@SuppressWarnings("unchecked")
	private static <T> T proxy(Class<T> type) {
		InvocationHandler h = (p, m, a) -> {
			Class<?> r = m.getReturnType();
			switch (m.getName()) {
				case "getPreferences": return proxy(Preferences.class);
				case "getType": return Application.ApplicationType.HeadlessDesktop;
				case "hashCode": return 1;
				case "equals": return p == a[0];
				default: break;
			}
			if (type == Preferences.class && a != null && a.length >= 1 && a[0] instanceof String key) {
				// Settings live in memory for the run, so tests can change them.
				if (m.getName().startsWith("put") && a.length == 2) { PREFS.put(key, a[1]); return p; }
				if (m.getName().equals("contains")) return PREFS.containsKey(key);
				if (m.getName().equals("remove")) { PREFS.remove(key); return null; }
				if (m.getName().startsWith("get") && PREFS.containsKey(key)) return PREFS.get(key);
				if (a.length == 2 && r != void.class && r != Preferences.class) return a[1];
			}
			if (r == boolean.class) return false;
			if (r == int.class) return 0;
			if (r == long.class) return 0L;
			if (r == float.class) return 0f;
			return null;
		};
		return (T) Proxy.newProxyInstance(Stage.class.getClassLoader(), new Class<?>[] {type}, h);
	}
}
