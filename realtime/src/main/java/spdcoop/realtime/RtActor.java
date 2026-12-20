package spdcoop.realtime;

/** Real-time state added to every creature, buff and effect by a mixin. */
public interface RtActor {
	float spdcoop$rtTime();
	void spdcoop$rtTime(float time);
	boolean spdcoop$rtAct();

	/** Waiting for {@code next()}: an animation is playing, or the hero is idle. */
	boolean spdcoop$parked();
	void spdcoop$parked(boolean parked);
	float spdcoop$parkedAt();
	void spdcoop$parkedAt(float real);
	boolean spdcoop$nextCalled();
	void spdcoop$nextCalled(boolean called);
}
