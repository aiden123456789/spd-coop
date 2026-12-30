package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.WaterOfAwareness;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.WaterOfHealth;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.Bundle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Every hero can use every magic well once, by stepping in or by throwing something in. Like {@link Loot}, this shows the rules the
 * floor as it is for the hero they are about: a well that hero has used is dry. On the floor that all share, wells stay full.
 */
final class Wells {
	private static final List<Class<? extends Blob>> WATERS = List.of(WaterOfHealth.class, WaterOfAwareness.class);

	private record Well(int cell, Blob water, int amount) {}

	private final Level level;
	/** For every hero, the cells of the wells they have used. */
	private final Map<Integer, Set<Integer>> used = new HashMap<>();
	/** Heroes who have used one since their window was last told. */
	private final Set<Integer> fresh = new HashSet<>();
	/** Whose view it is now, or null for the shared one, and the wells that were full when it began. */
	private Hero hero;
	private List<Well> full = List.of();

	Wells(Level level) { this.level = level; }

	/** The floor as it is for this hero. */
	void show(Hero h) {
		showShared();
		hero = h;
		full = full();
		if (full.isEmpty()) return;
		Set<Integer> mine = used.getOrDefault(h.id(), Set.of());
		for (Well w : full) {
			if (!mine.contains(w.cell)) continue;
			w.water.cur[w.cell] = 0;
			w.water.volume -= w.amount;
			Level.set(w.cell, Terrain.EMPTY_WELL, level);
		}
	}

	/** The floor that all share. A well that has run dry in the meantime was used by the hero whose view it was. */
	void showShared() {
		if (hero == null) return;
		for (Well w : full) {
			if (level.map[w.cell] != Terrain.EMPTY_WELL) continue; // still full, or something else was built there
			if (used.computeIfAbsent(hero.id(), i -> new LinkedHashSet<>()).add(w.cell)) fresh.add(hero.id());
			w.water.volume += w.amount - w.water.cur[w.cell];
			w.water.cur[w.cell] = w.amount;
			Level.set(w.cell, Terrain.WELL, level);
		}
		hero = null;
		full = List.of();
	}

	private List<Well> full() {
		List<Well> all = List.of();
		for (Class<? extends Blob> kind : WATERS) {
			Blob water = level.blobs.get(kind);
			if (water == null || water.volume <= 0 || water.cur == null) continue;
			for (int c = 0; c < water.cur.length; c++) {
				if (water.cur[c] <= 0 || level.map[c] != Terrain.WELL) continue;
				if (all.isEmpty()) all = new ArrayList<>();
				all.add(new Well(c, water, water.cur[c]));
			}
		}
		return all;
	}

	/** What this hero's window has to hear because they have just used a well, or null. Call it with them current. */
	byte[] news(Hero h) {
		if (!fresh.remove(h.id())) return null;
		List<Blob> waters = new ArrayList<>();
		for (Class<? extends Blob> kind : WATERS) if (level.blobs.get(kind) != null) waters.add(level.blobs.get(kind));
		return FloorNews.only(level, used.get(h.id()).stream().mapToInt(c -> c).toArray(), waters);
	}

	void forget(Hero h) {
		used.remove(h.id());
		fresh.remove(h.id());
	}

	// ---- saving ----

	private static final String HEROES = "wells_heroes", CELLS = "wells_of_";

	void store(Bundle b) {
		b.put(HEROES, used.keySet().stream().mapToInt(i -> i).toArray());
		used.forEach((id, cells) -> b.put(CELLS + id, cells.stream().mapToInt(c -> c).toArray()));
	}

	void restore(Bundle b) {
		if (!b.contains(HEROES)) return; // from before each hero had their own
		for (int id : b.getIntArray(HEROES)) {
			Set<Integer> cells = new LinkedHashSet<>();
			for (int c : b.getIntArray(CELLS + id)) cells.add(c);
			used.put(id, cells);
		}
	}
}
