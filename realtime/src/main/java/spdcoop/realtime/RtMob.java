package spdcoop.realtime;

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
	/** Leftover fraction of a whole-number turn counter. */
	double[] spdcoop$carry(String field);
}
