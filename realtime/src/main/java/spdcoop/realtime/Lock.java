package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.watabou.input.ControllerHandler;
import com.watabou.noosa.Game;
import java.util.ArrayList;
import java.util.List;
import spdcoop.api.Friends;
import spdcoop.api.HeroControl;
import spdcoop.api.HeroControls;
import spdcoop.api.LockOn;
import spdcoop.api.Range;
import spdcoop.api.StepAim;
import spdcoop.api.TargetStep;
import spdcoop.realtime.mixin.ActorStatics;
import spdcoop.realtime.mixin.SelectorAccess;

/** The enemy that whatever is being aimed would go for. */
public final class Lock {
	private Lock() {}

	/** An item or ability waits for a cell. Not the search button, which only looks. */
	public static boolean asks() {
		CellSelector s = SelectorAccess.spdcoop$selector();
		return s != null && s.listener != null && s.listener.prompt() != null
				&& !(Game.scene() instanceof SelectorAccess g && g.spdcoop$bar() != null && g.spdcoop$bar().examining);
	}

	/** It is meant for a friend, so that it goes for no enemy. */
	public static boolean friendly() { return asks() && Friends.asks(SelectorAccess.spdcoop$selector()); }

	/** What was used from a quickslot last. */
	private static Item began;
	public static void begin(Item item) { began = item; }
	/** Whether what is being aimed at a friend came from the slot with this item. */
	public static boolean begun(Item item) { return item != null && (item == began && friendly() || StepAim.active() && StepAim.from(item)); }

	/** Gives what is meant for a friend to the one it is locked on to, or puts it beside the hero if it needs a place. False if nothing of the kind is being aimed. */
	public static boolean give() {
		if (StepAim.active()) {
			StepAim.confirm();
			return true;
		}
		Char c = friendly() ? target() : null;
		if (c == null) {
			int place = friendly() ? Friends.place() : -1;
			if (place >= 0) GameScene.handleCell(place);
			return place >= 0;
		}
		int cell = cell(c, item());
		GameScene.handleCell(cell >= 0 ? cell : c.pos);
		return true;
	}

	public static boolean inSight(Char c) { return seen(c) && c.alignment == Char.Alignment.ENEMY; }

	private static boolean seen(Char c) {
		return c != null && c.isAlive() && c.invisible <= 0 && c.alignment != Char.Alignment.ALLY && ActorStatics.spdcoop$rtChars().contains(c) && Dungeon.level.heroFOV[c.pos];
	}

	/** Whether any enemy is in sight. */
	public static boolean anyone() {
		for (Mob m : Dungeon.level.mobs) if (inSight(m)) return true;
		return false;
	}

	/**
	 * Who would be hit without aiming any further, or null. With a mouse that goes only for the ranged
	 * button and for a quickslot, whose second press fires.
	 */
	public static Char target() {
		if (Dungeon.hero == null || Dungeon.level == null || !Dungeon.hero.isAlive() || !asks() || StepAim.active()) return null;
		if (friendly()) return ControllerHandler.controllerActive && LockOn.byHand ? null : Friends.target();
		if (!Ranged.locksOn()) return null;
		boolean own = Ranged.aims() || ControllerHandler.controllerActive;
		if (ControllerHandler.controllerActive ? LockOn.byHand : !own && QuickSlotButton.targetingSlot < 0) return null;
		Char last = QuickSlotButton.lastTarget;
		if ((own ? inSight(last) : seen(last)) && reaches(last)) return last;
		Mob near = own ? nearest() : null; // the last one is gone
		if (near != null) QuickSlotButton.target(near);
		return near;
	}

	/** Whether what is being aimed goes that far. */
	private static boolean reaches(Char c) { return Range.fits(SelectorAccess.spdcoop$selector(), c); }

	/** Seconds since the crosshair of a quickslot has had anything to aim. */
	private static float idle;

	/** Called every frame: the crosshair of a quickslot goes to somebody within reach as well, and away if there is nobody or nothing to aim. */
	public static void frame(float elapsed) {
		if (QuickSlotButton.targetingSlot < 0 || Dungeon.hero == null || Dungeon.level == null) {
			idle = 0;
			return;
		}
		if (!asks()) {
			if ((idle += elapsed) > 2) QuickSlotButton.cancel(); // nobody has asked for a target, so the next press uses the item again
			return;
		}
		idle = 0;
		Char last = QuickSlotButton.lastTarget;
		if (friendly() || StepAim.active() || last == null || reaches(last)) return;
		Mob near = nearest();
		if (near != null) QuickSlotButton.target(near);
		else QuickSlotButton.cancel();
	}

	private static Mob nearest() {
		Mob near = null;
		for (Mob m : Dungeon.level.mobs)
			if (inSight(m) && reaches(m) && (near == null || Dungeon.level.distance(m.pos, Dungeon.hero.pos) < Dungeon.level.distance(near.pos, Dungeon.hero.pos))) near = m;
		return near;
	}

	/** To the next enemy that way, if there is one, or the next friend for what is meant for those. */
	public static void step(int dx, int dy) {
		if (friendly()) {
			Friends.toward(dx, dy);
			return;
		}
		Char now = target();
		int w = Dungeon.level.width(), at = Dungeon.hero.pos;
		List<TargetStep.Foe> foes = new ArrayList<>();
		for (Mob m : Dungeon.level.mobs) if (inSight(m) && reaches(m)) foes.add(new TargetStep.Foe(m.id(), m.pos % w - at % w, m.pos / w - at / w));
		int id = TargetStep.next(foes, now == null ? -1 : now.id(), dx, dy);
		if (id < 0 || !(Actor.findById(id) instanceof Char c)) return;
		QuickSlotButton.target(c);
		HeroControl control = HeroControls.get();
		if (control != null && control.realTime()) control.target(id);
	}

	/** What is being aimed, if that is known. */
	public static Item item() {
		Item item = Ranged.inHand();
		return item != null || QuickSlotButton.targetingSlot < 0 ? item : Dungeon.quickslot.getItem(QuickSlotButton.targetingSlot);
	}

	/** Where to aim so that this creature is hit, or -1 if something is in the way. Slow. */
	public static int cell(Char c, Item item) { return friendly() && (item == null || Friends.straight(c)) ? c.pos : item == null ? QuickSlotButton.autoAim(c) : QuickSlotButton.autoAim(c, item); }
}
