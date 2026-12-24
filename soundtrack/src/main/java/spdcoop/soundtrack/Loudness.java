package spdcoop.soundtrack;

/** How loud the recordings are played, on top of the player's own volume. This is the place to turn them up or down. */
final class Loudness {
	/** Everything sounds 15 % quieter than its file; what is heard all the time, 25 %. The cave drips 30 % quieter still, then another 20 % and another 30 %. */
	static final float USUAL = heard(0.85f), OFTEN = heard(0.75f), CAVE = heard(0.85f * 0.7f * 0.8f * 0.7f);
	/** The other water is 25 % louder than its file. A volume above 1 is not played, so its samples are raised. */
	static final float WATER = heard(1.25f);

	private Loudness() {}

	static float of(String file) {
		if (file.equals("cave_dripping.ogg")) return CAVE;
		return file.startsWith("door_") || file.endsWith("_pickup.ogg") ? OFTEN : USUAL;
	}

	/** The volume that sounds this many times as loud. To the ear, half as loud is 10 dB less, not half the volume. */
	static float heard(float share) {
		double decibels = 10 * Math.log(share) / Math.log(2);
		return (float) Math.pow(10, decibels / 20);
	}
}
