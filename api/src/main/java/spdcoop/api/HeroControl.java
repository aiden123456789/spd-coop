package spdcoop.api;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;

/**
 * The only way player input reaches the rules. Mouse, touch and controller all call this.
 * Solo play acts on it directly; multiplayer turns each call into a message.
 */
public interface HeroControl {
	/** Walks one step per call; each value is -1, 0 or 1. */
	void move(int dx, int dy);

	/** Attack pressed or released. Held means keep swinging, where the mode allows it. */
	void attack(boolean pressed);

	/** Picks an enemy by actor id, or -1 to clear it. */
	void target(int actorId);

	/** Uses the item the player has chosen to heal with, or the one that heals the hero best. */
	void heal();

	/** Shows everything that heals, to use one or to choose what {@link #heal} takes first. */
	default void healWheel() {}

	/** Takes the current ranged item in hand and aims it. */
	default void ranged() {}

	/**
	 * The same button while a throw is going on: throws what {@link #ranged} aims, or goes on throwing. False
	 * if there is nothing of the kind, so that the button may do something else.
	 */
	default boolean rangedAgain() { return false; }

	/** Shows everything that can be thrown or shot, to aim it or to choose what {@link #ranged} takes. */
	default void rangedWheel() {}

	/** An item from the ranged button is being aimed. */
	default boolean rangedAims() { return false; }

	/** False while an item is aimed that is not meant for enemies. */
	default boolean locksOn() { return true; }

	/** Uses what is on this button by {@link ClassItem#onButton}, or takes it in hand if it has to be aimed. False if nothing is on the button. */
	default boolean classItem(String button) { return false; }

	/** Casts one spell of this tome, if somebody else has to do that. False if the rules here do. */
	default boolean cast(HolyTome tome, ClericSpell spell) { return false; }

	/** Does what this ability button does, if somebody else has to do that. False if the rules here do. */
	default boolean ability(ActionIndicator.Action what) { return false; }
	/** The same for one move of a combo. */
	default boolean combo(Combo.ComboMove move) { return false; }
	/** Uses one of a monk's abilities, as picking it in their window would. */
	default void monk(MonkEnergy.MonkAbility what) {}

	void attackMode(AttackMode mode);

	AttackMode attackMode();

	/** True while the real-time clock runs (on a floor, with real time switched on). */
	boolean realTime();

	/** Whether an ability is held ready, to be used by itself. */
	default boolean readied() { return false; }

	/** Whether the rules run somewhere else, so that what is asked for here takes a moment. */
	default boolean hosted() { return false; }

	/** Whether the view of another player is on the screen. */
	default boolean watching() { return false; }

	/** Goes to the view of the next player, or of the one before. */
	default void watchNext(int dir) {}

	/** Whether the Wait button does anything now. */
	default boolean canWait() { return true; }
}
