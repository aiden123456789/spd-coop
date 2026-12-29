package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import spdcoop.realtime.Lives;

/** A player's place in the run. It outlives their connection, and waits for them under its name. */
final class Seat {
	/** How often a fallen hero gets back up by themselves. */
	static final int RESPAWNS = Lives.EXTRA;

	final String name;
	final HeroClass cls;
	Hero hero;
	int respawns;
	/** The floor the hero is on, or was on when the player left. */
	int depth, branch;
	/** A fingerprint of the secret of the player it belongs to, or empty while it is anyone's. */
	String owner = "";

	Seat(String name, HeroClass cls, Hero hero) {
		this.name = name;
		this.cls = cls;
		this.hero = hero;
	}

	/** Whether a player with this secret may have the hero. */
	boolean belongsTo(String token) { return owner.isEmpty() || owner.equals(print(token)); }

	/** The secret itself is not kept, so that a saved run gives nobody away. */
	static String print(String token) {
		if (token.isEmpty()) return "";
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	static String key(String name) { return name.toLowerCase(java.util.Locale.ROOT); }
}
