package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;

/** A player's place in the run. It outlives their connection, and whoever joins under its name takes it. */
final class Seat {
	/** How often a fallen hero gets back up by themselves. */
	static final int RESPAWNS = 3;

	final String name;
	final HeroClass cls;
	Hero hero;
	int respawns;
	/** The floor the hero is on, or was on when the player left. */
	int depth, branch;

	Seat(String name, HeroClass cls, Hero hero) {
		this.name = name;
		this.cls = cls;
		this.hero = hero;
	}

	static String key(String name) { return name.toLowerCase(java.util.Locale.ROOT); }
}
