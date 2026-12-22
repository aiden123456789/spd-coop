package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.particles.Emitter.Factory;
import com.watabou.noosa.tweeners.Tweener;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Reflection;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Headless stand-ins for the window's sprites, effects and particles: they draw nothing, record what the rules asked to show, and fire every completion callback at once so no visual ever stalls the simulation. */
public final class Stands {
	private Stands() {}

	/** Receives one named event per visual the rules requested. */
	public interface Sink {
		void record(String what);
		/** {@code who} swung at {@code cell}. */
		default void swing(Char who, int cell) {}
	}

	/** A {@link Sink} that collects event names in order. */
	public static final class Recording implements Sink {
		private final List<String> events = new ArrayList<>();
		@Override public void record(String what){ events.add(what); }
		/** Unmodifiable view of the recorded events. */
		public List<String> events(){ return Collections.unmodifiableList(events); }
		/** How many times {@code what} was recorded. */
		public int count(String what){ int n=0; for(String e:events) if(e.equals(what)) n++; return n; }
		/** Drop all recorded events. */
		public void clear(){ events.clear(); }
	}

	/** Stand-in effect layer: records the effect and fires its completion callback at once. */
	public static final class Group extends com.watabou.noosa.Group {
		private final Sink sink;
		public Group(Sink sink){ this.sink=sink; }
		private void ev(String what){ if(sink!=null) sink.record(what); }
		@Override public Gizmo add(Gizmo g){ ev("effect"); finish(g); return g; }
		@Override public Gizmo addToFront(Gizmo g){ return add(g); }
		@Override public Gizmo addToBack(Gizmo g){ return add(g); }
		@Override public Gizmo recycle(Class<? extends Gizmo> c){ return Reflection.newInstance(c); }
		// Rule: a Tweener's listener runs immediately; otherwise fire the first Callback field found.
		private static void finish(Gizmo g){
			if(g instanceof Tweener t){ if(t.listener!=null) t.listener.onComplete(t); return; }
			for(Class<?> k=g.getClass();k!=null&&k!=Gizmo.class;k=k.getSuperclass()) for(Field x:k.getDeclaredFields()) if(x.getType()==Callback.class) try{
				x.setAccessible(true); Callback cb=(Callback)x.get(g); if(cb!=null){ x.set(g,null); cb.call(); return; } }catch(IllegalAccessException e){ throw new RuntimeException(e); }
		}
	}

	/** Stand-in sprite: draws nothing, records the event, completes at once. */
	public static final class Sprite extends CharSprite {
		private final Sink sink;
		public Sprite(Char c, Sink sink){ this.sink=sink; parent=new Group(sink); ch=c; c.sprite=this; visible=true; }
		private void ev(String what){ if(sink!=null) sink.record(what); }
		@Override public void play(MovieClip.Animation a){}
		@Override public void place(int cell){}
		@Override public PointF worldToCamera(int cell){ return new PointF(cell%Dungeon.level.width()*16, cell/Dungeon.level.width()*16); }
		@Override public com.watabou.noosa.particles.Emitter emitter(){ return Emitter.emitter(sink); }
		@Override public com.watabou.noosa.particles.Emitter centerEmitter(){ return Emitter.emitter(sink); }
		@Override public com.watabou.noosa.particles.Emitter bottomEmitter(){ return Emitter.emitter(sink); }
		@Override public void idle(){}
		@Override public boolean looping(){ return false; }
		@Override public void move(int a,int b){ ev("move"); }
		@Override public void attack(int cell, Callback cb){ ev("attack"); if(sink!=null) sink.swing(ch, cell); if(cb!=null) cb.call(); else ch.onAttackComplete(); }
		@Override public void operate(int cell, Callback cb){ ev("operate"); if(cb!=null) cb.call(); else ch.onOperateComplete(); }
		@Override public void zap(int cell, Callback cb){ ev("zap"); if(cb!=null){ cb.call(); return; } zapDone(ch); }
		// The game's one-argument forms simply pass a null callback on; without these the headless
		// loader's stubs would answer them instead, and the rules' swings would go unrecorded.
		@Override public void attack(int cell){ attack(cell, null); }
		@Override public void operate(int cell){ operate(cell, null); }
		@Override public void zap(int cell){ zap(cell, null); }
		@Override public void showStatusWithIcon(int c,String t,int i,Object... a){ ev("status"); }
		@Override public void die(){ ev("die"); }
		@Override public void add(State s){} @Override public void remove(State s){}
		@Override public void bloodBurstA(PointF p,int d){ ev("blood"); }
		@Override public void flash(){} @Override public void turnTo(int a,int b){}
		@Override public void showAlert(){} @Override public void showSleep(){} @Override public void showLost(){}
		@Override public void hideAlert(){} @Override public void hideSleep(){} @Override public void hideLost(){} @Override public void hideEmo(){}
	}

	/**
	 * Stand-in hero sprite. The hero's has to be a {@link HeroSprite}, because rule code casts the
	 * hero's sprite to it - for speed, for armour, for disguise - so a plain {@link Sprite} will
	 * not do. It draws nothing and records what the rules asked to show, exactly like {@link Sprite};
	 * the only things left out are the parts that reach for a texture, so the game's own
	 * constructor can run with no window at all.
	 */
	public static final class Hero extends HeroSprite {
		private final Sink sink;
		public Hero(Char c, Sink sink){ this.sink=sink; parent=new Group(sink); ch=c; c.sprite=this; visible=true; }
		private void ev(String what){ if(sink!=null) sink.record(what); }
		/**
		 * {@code HeroSprite}'s constructor links the creature and then reads it straight back, but in a
		 * headless run the loader has stubbed {@code link} away (see {@code spdcoop.loader.HeadlessSprites}),
		 * so nothing would ever arrive here and the constructor would fall over on a null creature. An
		 * override runs from inside the superclass constructor, which is the one moment a stand-in can
		 * hand itself its creature: link by hand, and let the game's own run whenever it has not been
		 * stubbed - a windowed run, or a dedicated server that carries no such patch.
		 */
		@Override public void link(Char c){ super.link(c); if(ch==null) ch=c; }
		// HeroSprite's own, minus the texture film behind them.
		@Override public void updateArmor(){}
		@Override public void disguise(HeroClass cls){}
		@Override public void sprint(float speed){}
		@Override public void read(){ ev("read"); }
		@Override public void jump(int from,int to,float height,float duration,Callback cb){ ev("jump"); if(cb!=null) cb.call(); }
		@Override public void place(int cell){}
		@Override public void move(int a,int b){ ev("move"); }
		@Override public void idle(){}
		@Override public void bloodBurstA(PointF p,int d){ ev("blood"); }
		// The quiet CharSprite behaviour, as in Sprite.
		@Override public void play(MovieClip.Animation a){}
		@Override public PointF worldToCamera(int cell){ return new PointF(cell%Dungeon.level.width()*16, cell/Dungeon.level.width()*16); }
		@Override public com.watabou.noosa.particles.Emitter emitter(){ return Emitter.emitter(sink); }
		@Override public com.watabou.noosa.particles.Emitter centerEmitter(){ return Emitter.emitter(sink); }
		@Override public com.watabou.noosa.particles.Emitter bottomEmitter(){ return Emitter.emitter(sink); }
		@Override public boolean looping(){ return false; }
		@Override public void attack(int cell, Callback cb){ ev("attack"); if(sink!=null) sink.swing(ch, cell); if(cb!=null) cb.call(); else ch.onAttackComplete(); }
		@Override public void operate(int cell, Callback cb){ ev("operate"); if(cb!=null) cb.call(); else ch.onOperateComplete(); }
		@Override public void zap(int cell, Callback cb){ ev("zap"); if(cb!=null){ cb.call(); return; } zapDone(ch); }
		// As in Sprite: the one-argument forms have to be answered here, or the loader's stubs would.
		@Override public void attack(int cell){ attack(cell, null); }
		@Override public void operate(int cell){ operate(cell, null); }
		@Override public void zap(int cell){ zap(cell, null); }
		@Override public void showStatusWithIcon(int c,String t,int i,Object... a){ ev("status"); }
		@Override public void die(){ ev("die"); }
		@Override public void add(State s){} @Override public void remove(State s){}
		@Override public void flash(){} @Override public void turnTo(int a,int b){}
		@Override public void showAlert(){} @Override public void showSleep(){} @Override public void showLost(){}
		@Override public void hideAlert(){} @Override public void hideSleep(){} @Override public void hideLost(){} @Override public void hideEmo(){}
	}

	/** Stand-in particle emitter: records a start, positions nothing. */
	public static final class Emitter extends com.watabou.noosa.particles.Emitter {
		private final Sink sink;
		public Emitter(Sink sink){ this.sink=sink; }
		@Override public void start(Factory f,float i,int q){ if(sink!=null) sink.record("particles"); }
		@Override public void pos(float x,float y,float w,float h){}
		/** A new emitter sharing {@code s}. */
		public static Emitter emitter(Sink s){ return new Emitter(s); }
	}

	/** Stand-in item sprite: links to its heap, records a drop, places nothing. */
	public static final class Drop extends ItemSprite {
		private final Sink sink;
		public Drop(Sink sink){ super(); this.sink=sink; }
		@Override public ItemSprite view(Heap h){ return this; }
		@Override public void link(Heap h){ heap=h; }
		@Override public void place(int c){}
		@Override public void drop(){ if(sink!=null) sink.record("drop"); }
		@Override public void drop(int from){ if(sink!=null) sink.record("drop"); }
	}

	/**
	 * Rule: a zapping creature finishes its zap through a method the sprite would normally call,
	 * and it is not public - {@code onZapComplete}, except for a Spinner, which has {@code shootWeb}.
	 * With no window to call it from, find it on the creature and run it.
	 */
	private static void zapDone(Char ch){
		for(Class<?> k=ch.getClass();k!=null;k=k.getSuperclass()) try{
			Method m=k.getDeclaredMethod(ch.getClass().getSimpleName().equals("Spinner")?"shootWeb":"onZapComplete");
			m.setAccessible(true); m.invoke(ch); return;
		}catch(NoSuchMethodException e){}catch(Exception e){ throw new RuntimeException(e); }
	}

	/** Give one creature its stand-in: the hero's has to be a {@link Hero}, anybody else's a {@link Sprite}. */
	public static void standIn(Char c, Sink sink){
		if(c!=null && c.sprite==null){
			// The game's Hero, not this file's stand-in of the same name.
			if(c instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero h) new Hero(h, sink);
			else new Sprite(c, sink);
		}
	}

	/** Dress a floor: stand in for everything already on it, then pull the enemies toward the hero. */
	public static void dress(Level level, Sink sink){
		standIns(level, sink);
		for(Mob m:level.mobs){
			if(m!=null && m.alignment==Char.Alignment.ENEMY) m.beckon(Dungeon.hero.pos);
		}
	}

	/**
	 * Give a stand-in to anything on the floor that arrived without one: a mob spawned mid-fight,
	 * an item dropped into a new heap, or a gas blob whose emitter the window would normally
	 * attach. Cheap enough to call on every beat, so the rules never see a null sprite or emitter.
	 */
	public static void standIns(Level level, Sink sink){
		for(Mob m:level.mobs){
			standIn(m, sink);
		}
		standIn(Dungeon.hero, sink);
		for(Heap h:level.heaps.valueList()){
			if(h!=null && h.sprite==null) h.sprite=new Drop(sink);
		}
		for(Blob b:level.blobs.values()){
			// BlobEmitter's constructor calls blob.use(this); it never emits without a window.
			if(b!=null && b.emitter==null) new BlobEmitter(b);
		}
	}

	/** Enter a floor: make it current and resize the pathfinder to match. */
	public static void enter(Level level){
		Dungeon.level=level;
		PathFinder.setMapSize(level.width(), level.height());
	}
}
