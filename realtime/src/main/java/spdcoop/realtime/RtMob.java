package spdcoop.realtime;

import spdcoop.realtime.logic.AttackGate;

/** Real-time state added to each enemy by a mixin. */
public interface RtMob {
	AttackGate spdcoop$gate();
}
