package spdcoop.realtime;

import spdcoop.realtime.logic.Ambush;
import spdcoop.realtime.logic.AttackGate;
import spdcoop.realtime.logic.Beat;
import spdcoop.realtime.logic.TurnMeter;

/** Real-time state added to each enemy by a mixin. */
public interface RtMob {
	AttackGate spdcoop$gate();
	/** Keeps this enemy's actions on the beat. */
	Beat spdcoop$beat();
	/** How far along this enemy's current turn is, in rule time. */
	TurnMeter spdcoop$turn();
	/** This enemy's own time at its previous turn, or NaN. */
	/** Seconds this turn stands for (1 for an original-length turn). */
	float spdcoop$turnSeconds();
	void spdcoop$turnSeconds(float s);
	float spdcoop$lastTurn();
	void spdcoop$lastTurn(float time);
	/** The cell of this enemy's last step's start, or -1, and the play time of that step. */
	int spdcoop$steppedFrom();
	float spdcoop$steppedAt();
	void spdcoop$stepped(int from, float at);
	/** Its turn begins. */
	void spdcoop$turnBegins();
	/** A hero has just struck at it. */
	void spdcoop$provoke();
	/** Whether it strikes without a wind-up this turn: its last turn was a step, or it has been struck at since. */
	boolean spdcoop$strikesAtOnce();
	/** A hero's chance to surprise this enemy, by the hero's actor id. */
	Ambush spdcoop$ambush(int hero);
	/** Leftover fraction of a whole-number turn counter. */
	double[] spdcoop$carry(String field);
}
