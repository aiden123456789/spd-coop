package spdcoop.soundtrack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Which music the next boss gets. All of it is heard, in an order drawn once, before that order begins again. It is written down,
 * since hours and another start of the game may lie between two bosses.
 */
final class BossShuffle {
	private final Supplier<String> read;
	private final Consumer<String> write;
	private final Random random;

	/** What is written down is the fight the last one was for, a line, and all of them in order, with the last one at the end. */
	BossShuffle(Supplier<String> read, Consumer<String> write, Random random) {
		this.read = read;
		this.write = write;
		this.random = random;
	}

	/** @param fight the same for the same boss, who keeps their music when the hero comes back to them */
	Clip next(String fight) {
		String[] parts = read.get().split("\\|", 2);
		List<Clip> order = new ArrayList<>();
		if (parts.length == 2) for (String name : parts[1].split(","))
			for (Clip c : Clip.BOSSES) if (c.name().equals(name) && !order.contains(c)) order.add(c);
		if (!order.isEmpty() && parts[0].equals(fight)) return order.get(order.size() - 1);
		// Whatever has been added to the game since comes first.
		List<Clip> fresh = new ArrayList<>(Clip.BOSSES);
		fresh.removeAll(order);
		Collections.shuffle(fresh, random);
		order.addAll(0, fresh);
		Clip next = order.remove(0);
		order.add(next);
		write.accept(fight + "|" + String.join(",", order.stream().map(Clip::name).toList()));
		return next;
	}
}
