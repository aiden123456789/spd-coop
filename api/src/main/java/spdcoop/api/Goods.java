package spdcoop.api;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import java.util.List;
import java.util.function.Supplier;

/** Everything that lies on the floor. In a network game the players find different things, and {@code level.heaps} has only one player's. */
public final class Goods {
	private Goods() {}

	public static Supplier<List<Heap>> everywhere = () -> Dungeon.level.heaps.valueList();
}
