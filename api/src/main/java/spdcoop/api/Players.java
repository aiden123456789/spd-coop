package spdcoop.api;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/** The heroes on this floor, for rules that are about all of them. Alone that is {@code Dungeon.hero}; a host puts its own in place. */
public final class Players {
	private Players() {}

	/** All of them, also who has fallen. */
	public static Supplier<List<Hero>> here = () -> Dungeon.hero == null ? List.of() : List.of(Dungeon.hero);
	/** Runs something with this hero as {@code Dungeon.hero}. */
	public static BiConsumer<Hero, Runnable> as = (h, what) -> what.run();
}
