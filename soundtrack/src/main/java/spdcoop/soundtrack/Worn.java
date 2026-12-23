package spdcoop.soundtrack;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/** Notices when the hero puts something on: it was in the bag a moment ago, and now it is worn. */
final class Worn {
	private Object hero;
	private Set<Object> bag = set(), worn = set();

	private static Set<Object> set() { return Collections.newSetFromMap(new IdentityHashMap<>()); }

	/** {@code all} is everything the hero has, what they wear included; {@code worn} may have gaps. */
	boolean look(Object hero, Iterable<?> all, Object... worn) {
		Set<Object> on = set(), rest = set();
		for (Object o : worn) if (o != null) on.add(o);
		for (Object o : all) if (o != null && !on.contains(o)) rest.add(o);
		boolean equipped = false;
		if (hero == this.hero) for (Object o : on) equipped |= !this.worn.contains(o) && bag.contains(o);
		this.hero = hero;
		this.worn = on;
		bag = rest;
		return equipped;
	}

	void forget() { hero = null; }
}
