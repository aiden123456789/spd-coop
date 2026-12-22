package spdcoop.realtime;

import spdcoop.realtime.logic.AttackGate;
import spdcoop.realtime.logic.PressBuffer;
import spdcoop.realtime.logic.RestRegen;

/** Real-time state added to each hero by a mixin. */
public interface RtHero {
	/** When the hero may next swing. Walking does not wait for it. */
	AttackGate spdcoop$weapon();
	/** Real time until which items, equipping and other actions keep the hero busy. */
	float spdcoop$bodyUntil();
	PressBuffer spdcoop$presses();
	RestRegen spdcoop$rest();
	/** This hero's own button and mode in a server room, or null in solo play. */
	HeroInput spdcoop$input();
	void spdcoop$input(HeroInput input);
	/** The enemy the player last clicked or tapped, by actor id, or -1. */
	int spdcoop$tapped();
	void spdcoop$tapped(int id);
	/** The enemy the hero last swung at, or -1. */
	int spdcoop$current();
	void spdcoop$current(int id);
	int spdcoop$lastPos();
	void spdcoop$lastPos(int pos);
	float spdcoop$refreshAt();
	void spdcoop$refreshAt(float world);
	/** A new floor or a restarted clock: forget timers measured on the old clock. */
	void spdcoop$resetClocks();
	/** Runs the original attack code on a target already known to be in reach. */
	boolean spdcoop$swing(com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction.Attack action);
}
