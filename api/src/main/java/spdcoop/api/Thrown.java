package spdcoop.api;

import java.util.function.IntFunction;

/** A thrown weapon that knows who threw it. It is theirs until they pick it up again or give it away. */
public interface Thrown {
	/** The number of the hero who threw it, or 0. */
	int spdcoop$by();
	void spdcoop$by(int hero);

	/** Who a hero with this number is, if they are in the game. A server sets it. Playing alone, nobody is. */
	final class Party {
		private static volatile IntFunction<String> names = id -> null;

		private Party() {}

		public static void names(IntFunction<String> of) { names = of; }

		/** The name of whoever else this item is waiting for, or null if this hero may have it. */
		public static String keeper(int hero, Object item) {
			return item instanceof Thrown t && t.spdcoop$by() != 0 && t.spdcoop$by() != hero ? names.apply(t.spdcoop$by()) : null;
		}
	}
}
