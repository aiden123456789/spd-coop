package spdcoop.realtime;

import spdcoop.api.AttackMode;

/**
 * One player's held button and attack mode. A hero in a server room carries its own, because
 * several players share the process there. A solo hero carries none and follows the window's
 * button ({@link Combat#held}) and the saved setting ({@link Settings#attackMode()}).
 */
public final class HeroInput {
	public boolean held;
	public AttackMode mode = AttackMode.AUTO;
}
