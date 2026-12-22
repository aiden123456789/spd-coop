package spdcoop.realtime;

import spdcoop.realtime.logic.Ambush;
import spdcoop.realtime.logic.AttackGate;

/** Real-time state added to each enemy by a mixin. */
public interface RtMob {
	AttackGate spdcoop$gate();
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
	/** A hero's chance to surprise this enemy, by the hero's actor id. */
	Ambush spdcoop$ambush(int hero);
	/** Leftover fraction of a whole-number turn counter. */
	double[] spdcoop$carry(String field);
}
