package spdcoop.revive;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A downed hero, lying on the floor as an item. Items never block a cell, so anyone can walk
 * over the body, and the game already moves items out of the way when a boss floor changes shape.
 * Being a kind of lost backpack keeps it on top of a heap and safe from fire and explosions.
 *
 * <p>The hero itself is not saved with the floor: no save holds more than one hero yet.
 */
public final class Fallen extends LostBackpack {
	/** Who is down, or null if this came out of a save. */
	Hero hero;
	/** Effects that outlast death, with the time each had left. They stand still while the hero is down. */
	final Map<Buff, Float> kept = new LinkedHashMap<>();

	public Fallen() {}

	public Hero hero() { return hero; }

	@Override public String name() { return hero == null ? super.name() : hero.name(); }
	@Override public String info() { return hero == null ? super.info() : "Downed. Clear the room, then step here to help them up."; }

	/** Nobody carries a body. {@link Revive#help} is the only way to take one off the floor. */
	@Override public boolean doPickUp(Hero by, int pos) { return false; }
}
