package spdcoop.controller;

import com.badlogic.gdx.Input;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.watabou.input.ControllerHandler;
import com.watabou.input.KeyEvent;
import com.watabou.noosa.Camera;
import com.watabou.utils.PointF;
import com.watabou.utils.Signal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import spdcoop.api.AttackMode;
import spdcoop.api.HeroControl;
import spdcoop.api.HeroControls;
import spdcoop.controller.logic.TargetCycle;
import spdcoop.controller.mixin.ButtonAccess;
import spdcoop.controller.mixin.GameSceneAccess;
import spdcoop.controller.mixin.QuickSlotAccess;

/**
 * Controller buttons on the dungeon screen, added to the original's own layout:
 * <ul>
 * <li>Bumpers: while aiming an item, jump between enemies. In real time, previous / next target.
 *     In turn-based play they stay as zoom.</li>
 * <li>Left bumper held + A/B/X/Y: hotbar slots 1 to 4.</li>
 * <li>Right stick click, real time: switch between Auto and Manual.</li>
 * </ul>
 */
public final class GamePad implements Signal.Listener<KeyEvent> {
	private boolean leftHeld, chordUsed;
	private int pointerTarget = -1;
	/** Releases of buttons whose press this class used, so the original does not see half a press. */
	private final Set<Integer> swallowRelease = new HashSet<>();

	@Override
	public boolean onSignal(KeyEvent e) {
		if (!ControllerHandler.controllerActive || Dungeon.hero == null || GameScene.showingWindow()) return false;
		int code = e.code;
		if (!e.pressed && swallowRelease.remove(code)) return true;
		HeroControl control = HeroControls.get();
		boolean realTime = control != null && control.realTime();

		int slot = slotFor(code);
		if (slot >= 0 && leftHeld && e.pressed) {
			chordUsed = true;
			swallowRelease.add(code);
			QuickSlotButton[] slots = QuickSlotAccess.spdcoop$slots();
			if (slot < slots.length && slots[slot] != null && slots[slot].active) ((ButtonAccess) slots[slot]).spdcoop$click();
			return true;
		}

		if (code == Input.Keys.BUTTON_L1 || code == Input.Keys.BUTTON_R1) {
			int dir = code == Input.Keys.BUTTON_R1 ? 1 : -1;
			if (aiming()) {
				if (e.pressed) jumpPointer(dir);
				return true;
			}
			if (code == Input.Keys.BUTTON_L1) {
				if (e.pressed) {
					leftHeld = true;
					chordUsed = false;
					return realTime; // turn-based: the original still zooms out
				}
				leftHeld = false;
				if (realTime && !chordUsed) cycleTarget(control, -1);
				return realTime;
			}
			if (realTime) {
				if (e.pressed) cycleTarget(control, 1);
				return true;
			}
			return false;
		}

		if (code == Input.Keys.BUTTON_THUMBR && realTime) {
			if (e.pressed) control.attackMode(control.attackMode() == AttackMode.AUTO ? AttackMode.MANUAL : AttackMode.AUTO);
			return true;
		}
		return false;
	}

	private static int slotFor(int code) {
		return switch (code) {
			case Input.Keys.BUTTON_A -> 0;
			case Input.Keys.BUTTON_B -> 1;
			case Input.Keys.BUTTON_X -> 2;
			case Input.Keys.BUTTON_Y -> 3;
			default -> -1;
		};
	}

	/** An item or ability is waiting for the player to pick a cell (the default listener has no prompt). */
	static boolean aiming() {
		CellSelector s = GameSceneAccess.spdcoop$cellSelector();
		return s != null && s.listener != null && s.listener.prompt() != null;
	}

	/** Visible living enemies, as offsets from the hero. */
	public static List<TargetCycle.Foe> foes() {
		List<TargetCycle.Foe> out = new ArrayList<>();
		if (Dungeon.level == null || Dungeon.hero == null) return out;
		int w = Dungeon.level.width(), hp = Dungeon.hero.pos;
		for (Mob m : new ArrayList<>(Dungeon.level.mobs)) {
			if (!m.isAlive() || m.alignment != Char.Alignment.ENEMY || !Dungeon.level.heroFOV[m.pos] || m.invisible > 0) continue;
			out.add(new TargetCycle.Foe(m.id(), m.pos % w - hp % w, m.pos / w - hp / w));
		}
		return out;
	}

	private void cycleTarget(HeroControl control, int dir) {
		int id = TargetCycle.step(foes(), currentTarget(), dir);
		if (id >= 0) {
			control.target(id);
			pointerTarget = id;
		}
	}

	private int currentTarget() { return pointerTarget; }

	/** Moves the controller pointer onto the next enemy, so the aimed item lands on it. */
	private void jumpPointer(int dir) {
		int id = TargetCycle.step(foes(), pointerTarget, dir);
		if (!(com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findById(id) instanceof Char c) || c.sprite == null) return;
		pointerTarget = id;
		PointF p = c.sprite.center();
		com.watabou.utils.Point s = Camera.main.cameraToScreen(p.x, p.y);
		ControllerHandler.setControllerPointer(true);
		ControllerHandler.updateControllerPointer(new PointF(s.x, s.y), true);
	}
}
