package spdcoop.api;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;

/** Something a hero can do, in a quickslot. Slots hold items, so it is one, but in no bag, in no save and unknown to a host. {@link SpellSlots} looks after them. */
public interface KitSlot {
	/** What it is kept as. */
	String id();
	/** Whether this hero can do that at all. */
	boolean has(Hero h);
	/** Null if it looks like the item it is. */
	HeroIcon icon();
	/** Called every frame while it is in a slot. Returns whether it looks different now. */
	default boolean changed(Hero h) { return false; }
}
