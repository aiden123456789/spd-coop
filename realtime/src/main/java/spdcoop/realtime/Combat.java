package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HoldFast;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Speed;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TargetActTriggerBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.AttackIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import spdcoop.api.AttackMode;
import spdcoop.api.Balance;
import spdcoop.api.Difficulty;
import spdcoop.realtime.logic.AttackGate;
import spdcoop.realtime.logic.Glance;
import spdcoop.realtime.logic.TargetPicker;

/** Hero and enemy attack timing. Rule code only; the screen is updated through the original's own calls. */
public final class Combat {
	/** How often an idle hero re-checks what it can see. */
	static final float REFRESH = 0.2f;
	/** Fork rule: rest healing stops while an enemy is this close (counted in steps along each axis). */
	static final int REST_ENEMY_RADIUS = 5;

	/** Attack button or key held down (solo play). */
	public static volatile boolean held;
	private static boolean watching;
	/** Set while the hero swings on its own, so the click handler does not intercept it. */
	static boolean swinging;

	private Combat() {}

	/** Set while the original's own surprise rule is being asked. */
	public static boolean watching() { return watching; }
	public static boolean swinging() { return swinging; }

	/** This hero's attack mode: its player's in a room, the saved setting in solo play. */
	public static AttackMode mode(Hero h) {
		HeroInput in = ((RtHero) h).spdcoop$input();
		return in == null ? Settings.attackMode() : in.mode;
	}

	private static boolean held(Hero h) {
		HeroInput in = ((RtHero) h).spdcoop$input();
		return in == null ? held : in.held;
	}

	/** The original swing delay, scaled like any other action, as a cooldown in seconds. */
	public static float heroWeaponDelay(Hero h, float delay) {
		return delay * Balance.get().heroAttack() / timeScale(h);
	}

	/** Hero housekeeping and automatic swings, before creatures act. */
	static void beforeStep(Hero h, float world, float real) {
		if (!h.isAlive()) return;
		RtHero x = (RtHero) h;
		RtActor r = (RtActor) h;
		restHeal(h, x, world);
		watchForSurprises(h);

		boolean idle = r.spdcoop$parked() && h.ready;
		if (!idle) {
			if (Beats.keeps(h)) x.spdcoop$presses().keep(world); // it is for when this turn is over
			return;
		}
		Beats.idle(h);
		if (h.paralysed > 0) {
			r.spdcoop$parked(false); // let the original turn code handle paralysis
			return;
		}
		if (world >= x.spdcoop$refreshAt()) {
			x.spdcoop$refreshAt(world + REFRESH);
			Dungeon.observe();
			if (somethingNew(h, x.spdcoop$glance(), world)) h.checkVisibleMobs();
			AttackIndicator.updateState();
			BuffIndicator.refreshHero();
		}
		boolean free = x.spdcoop$weapon().ready(world) && Beats.mayAct(h);
		standStill(h, free && h.curAction == null, world);
		if (h.curAction == null && free) autoSwing(h, x, world);
		else if (!free && Beats.keeps(h)) x.spdcoop$presses().keep(world); // it is for the next beat
	}

	/** Since when each hero of a shared game has done nothing. */
	private static final Map<Hero, Float> STILL = new WeakHashMap<>();

	/**
	 * Nobody can wait for a turn in a shared game, as the button for it means AFK there. The talents that reward
	 * a turn of waiting get their due from whoever does nothing for as long.
	 */
	private static void standStill(Hero h, boolean still, float world) {
		if (!RealTime.inRoom()) return;
		if (!still) {
			STILL.remove(h);
			return;
		}
		Float since = STILL.putIfAbsent(h, world);
		if (since == null) return;
		if (world < since) STILL.put(h, world); // another floor, with a clock of its own
		if (world - since < 1) return;
		if (h.hasTalent(Talent.HOLD_FAST) && (h.heroClass != HeroClass.WARRIOR || h.buff(BrokenSeal.WarriorShield.class) != null)) Buff.affect(h, HoldFast.class).pos = h.pos;
		if (h.hasTalent(Talent.PATIENT_STRIKE)) Buff.affect(h, Talent.PatientStrikeTracker.class).pos = h.pos;
	}

	private static void autoSwing(Hero h, RtHero x, float world) {
		AttackMode mode = mode(h);
		if (x.spdcoop$afk()) return;
		boolean pressed = x.spdcoop$presses().pending(world);
		if (mode == AttackMode.MANUAL && !pressed && !held(h)) return;
		if (pressed && Actor.findById(x.spdcoop$presses().target()) instanceof Hero friend && friend != h) { // struck by hand while the weapon was not ready
			x.spdcoop$presses().take(world);
			x.spdcoop$tapped(-1);
			if (mode == AttackMode.MANUAL && friend.isAlive() && h.canAttack(friend)) swing(h, friend);
			return;
		}
		int tapped = pressed && x.spdcoop$presses().target() >= 0 ? x.spdcoop$presses().target() : x.spdcoop$tapped();
		// Auto keeps hitting the enemy the player struck, and no other: starting a fight is the player's choice.
		if (mode == AttackMode.AUTO && !pressed) tapped = x.spdcoop$current();
		if (mode == AttackMode.AUTO && !pressed && tapped < 0) return;
		if (pressed && Actor.findById(tapped) instanceof Mob m && h.isCharmedBy(m) && h.canAttack(m)) {
			x.spdcoop$presses().take(world);
			charmed(h);
			return;
		}
		Mob target = choose(h, mode, tapped, x.spdcoop$current(), true);
		if (target == null) {
			if (!pressed) return; // a charm that keeps the hero from going on is waited out in silence
			for (Mob m : Dungeon.level.mobs) {
				if (!m.isAlive() || !h.isCharmedBy(m) || !h.canAttack(m)) continue;
				x.spdcoop$presses().take(world);
				charmed(h);
				return;
			}
			return;
		}
		if (pressed) x.spdcoop$presses().take(world);
		swing(h, target);
	}

	/** Tells the player why the hero does not strike, but not again and again. */
	public static void charmed(Hero h) {
		RtHero x = (RtHero) h;
		if (RealTime.world() < x.spdcoop$charmToldUntil()) return;
		x.spdcoop$charmToldUntil(RealTime.world() + 1f);
		GLog.w(Messages.get(Charm.class, "cant_attack"));
	}

	/** Runs the original attack on a target in reach. Keeps the hero idle afterwards so aiming is not cancelled. */
	static void swing(Hero h, Char target) {
		if (Readied.instead(h, target)) return;
		RtActor r = (RtActor) h;
		((RtHero) h).spdcoop$current(target.id());
		// An automatic swing is a hero action: buffs waiting for "the hero's next action"
		// (Endure's release, for example) must see it, as they would in the original's turn code.
		for (TargetActTriggerBuff b : new ArrayList<>(h.buffs(TargetActTriggerBuff.class))) b.onTargetAct();
		swinging = true;
		try {
			((RtHero) h).spdcoop$swing(new HeroAction.Attack(target));
		} finally {
			swinging = false;
		}
		if (h.ready && h.curAction == null) {
			r.spdcoop$parked(true);
			r.spdcoop$parkedAt(RealTime.real());
		}
	}

	static Mob choose(Hero h, AttackMode mode, int tapped, int current, boolean pressed) {
		if (h.fieldOfView == null || Dungeon.level == null) return null;
		List<TargetPicker.Foe> foes = new ArrayList<>();
		List<Mob> mobs = new ArrayList<>(Dungeon.level.mobs);
		for (Mob m : mobs) {
			if (!m.isAlive() || h.isCharmedBy(m) || mode == AttackMode.AUTO && tapped >= 0 && m.id() != tapped) continue;
			boolean visible = m.pos >= 0 && m.pos < h.fieldOfView.length && h.fieldOfView[m.pos] && m.invisible <= 0;
			foes.add(new TargetPicker.Foe(m.id(), visible && h.canAttack(m) ? 1 : 99, m.HP,
					m.alignment == Char.Alignment.ENEMY, m.state == m.HUNTING || m.state == m.FLEEING,
					visible, m.isInvulnerable(h.getClass()), false));
		}
		TargetPicker.Mode pick = mode == AttackMode.MANUAL ? TargetPicker.Mode.MANUAL : TargetPicker.Mode.AUTO;
		int id = TargetPicker.pick(foes, 1, pick, tapped, current, h.invisible > 0, pressed);
		for (Mob m : mobs) if (m.id() == id) return m;
		return null;
	}

	/**
	 * Whether it is worth looking who is in sight. For each enemy the game tries all the ways a shot could get there,
	 * which is slow in a crowd, and while nobody has moved the answer is the same.
	 */
	private static boolean somethingNew(Hero h, Glance glance, float world) {
		glance.begin();
		glance.add(h.id(), h.pos, h.resting ? 1 : 0);
		for (Mob m : Dungeon.level.mobs)
			glance.add(m.id(), m.pos, m.alignment.ordinal() * 2 + (h.fieldOfView != null && m.pos >= 0 && m.pos < h.fieldOfView.length && h.fieldOfView[m.pos] ? 1 : 0));
		Char last = QuickSlotButton.lastTarget;
		if (last != null) glance.add(-last.id(), last.pos, last.isAlive() ? 1 : 0);
		return glance.due(world);
	}

	/** Remembers which enemies have not noticed the hero, so the chance to surprise them can outlast their next turn. */
	private static void watchForSurprises(Hero h) {
		if (h.fieldOfView == null || Dungeon.level == null || h.fieldOfView.length != Dungeon.level.length()) return;
		watching = true;
		try {
			for (Mob m : Dungeon.level.mobs) {
				boolean unaware = m.isAlive() && m.alignment == Char.Alignment.ENEMY && h.fieldOfView[m.pos] && m.surprisedBy(h, false);
				((RtMob) m).spdcoop$ambush(h.id()).watch(m.pos, h.pos, unaware);
			}
		} finally {
			watching = false;
		}
	}

	/** Fork rule: 1 HP every 3 s after standing still for 2 s with no enemy close. */
	private static void restHeal(Hero h, RtHero x, float world) {
		if (Dungeon.level == null) return;
		boolean moved = h.pos != x.spdcoop$lastPos();
		x.spdcoop$lastPos(h.pos);
		boolean enemyNear = false;
		for (Mob m : Dungeon.level.mobs) {
			if (m.isAlive() && m.alignment == Char.Alignment.ENEMY && manhattan(h.pos, m.pos) <= REST_ENEMY_RADIUS) {
				enemyNear = true;
				break;
			}
		}
		boolean canHeal = h.HP < h.HT && Regeneration.regenOn() && !h.isStarving();
		int heal = x.spdcoop$rest().update(world, moved, enemyNear, canHeal);
		if (heal > 0) {
			h.HP = Math.min(h.HT, h.HP + heal);
			if (h.sprite != null) h.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(heal), FloatingText.HEALING);
		}
	}

	private static int manhattan(int a, int b) {
		int w = Dungeon.level.width();
		return Math.abs(a % w - b % w) + Math.abs(a / w - b / w);
	}

	// ---- enemies ----

	/**
	 * Wraps every place an enemy starts an attack: wind-up on contact, then its own attack delay. In a fight that goes by turns,
	 * an enemy that has just walked up needs no wind-up, since its step took a turn already, and neither does one that has been
	 * struck at. Both are as in the original. With a wind-up a hero could strike, step back, let it follow and strike again for
	 * ever without being hit.
	 */
	public static boolean enemyAttack(Mob m, Char enemy, java.util.function.BooleanSupplier attack) {
		if (!RealTime.active()) return attack.getAsBoolean();
		AttackGate gate = ((RtMob) m).spdcoop$gate();
		float world = RealTime.world();
		boolean beat = Beats.keeps(m);
		float windup = beat && ((RtMob) m).spdcoop$strikesAtOnce() ? 0 : Balance.get().enemyWindup();
		gate.engage(world, beat && windup > 0 ? ((RtMob) m).spdcoop$beat().end(world, windup) - world : windup);
		if (!gate.ready(world)) {
			if (beat) { // nobody walks off between two beats
				float until = gate.readyAt();
				// On Easy it strikes every third turn. It looks again on the turns between, or it would stand there while a hero walks away.
				if (Settings.difficulty() == Difficulty.EASY) until = Math.min(until, ((RtMob) m).spdcoop$beat().end(world, 1));
				((RtActor) m).spdcoop$rtTime(until);
				return true;
			}
			// Wait no longer than one step, so the enemy can still follow a hero who walks off.
			// The wait is in clock seconds; spend() divides by the slow/haste factor, so pre-multiply.
			float wait = Math.max(RealTime.DT, Math.min(gate.readyAt() - world, Balance.get().enemyStep()));
			((RtChar) m).spdcoop$spend(wait * timeScale(m));
			return true;
		}
		float before = ((RtActor) m).spdcoop$rtTime();
		boolean result = attack.getAsBoolean();
		// What takes longer than an attack keeps its time. An evil eye charges for two, which is the time to get out of its way.
		float cooldown = Math.max(enemyCooldown(m), ((RtActor) m).spdcoop$rtTime() - before);
		gate.attacked(world, beat ? ((RtMob) m).spdcoop$beat().end(world, cooldown) - world : cooldown);
		return result;
	}

	/** A hero has struck at this enemy. In a fight that goes by turns it answers in the same turn, even if it was still winding up. */
	public static void provoked(Mob m) {
		RtMob x = (RtMob) m;
		x.spdcoop$provoke();
		if (Beats.keeps(m) && x.spdcoop$gate().provoke(RealTime.world())) ((RtActor) m).spdcoop$rtTime(RealTime.world());
	}

	/** Whether a once-per-turn random roll should happen on this (possibly short) turn. */
	public static boolean rollThisTurn(Mob m) {
		if (!RealTime.active()) return true;
		float s = ((RtMob) m).spdcoop$turnSeconds();
		return s >= 1f || com.watabou.utils.Random.Float() < s;
	}

	/** The original attack delay as a cooldown in seconds, worked out just as the hero's is. */
	static float enemyCooldown(Mob m) {
		return m.attackDelay() * Balance.get().enemyAttack(Settings.difficulty()) / timeScale(m);
	}

	/** The same speed factors the original applies to every action. */
	static float timeScale(Char c) {
		float scale = 1f;
		if (c.buff(Slow.class) != null) scale *= 0.5f;
		else if (c.buff(Chill.class) != null) scale *= c.buff(Chill.class).speedFactor();
		if (c.buff(Speed.class) != null) scale *= 2f;
		return scale;
	}

	/** Shows a swing and resolves it at once, instead of waiting for the animation to end. */
	public static void swingSprite(CharSprite sprite, int cell, Char attacker) {
		if (!RealTime.active()) {
			sprite.attack(cell);
			return;
		}
		showSwing(sprite, cell);
		attacker.onAttackComplete();
	}

	private static boolean showing;
	/** Whether a swing is only being shown, and something else sees to the blow. */
	public static boolean showing() { return showing; }

	/** Only the picture of a swing. */
	public static void showSwing(CharSprite sprite, int cell) {
		showing = true;
		try {
			sprite.attack(cell, sprite::idle);
		} finally {
			showing = false;
		}
	}
}
