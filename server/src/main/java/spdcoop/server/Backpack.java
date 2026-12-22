package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

/** What a hero who fell left behind. Only they can pick it up. Public, as the game's saves need it. */
public final class Backpack extends LostBackpack {
	private static final String OWNER = "spdcoop_owner", NAME = "spdcoop_name";

	private int owner;
	private String name = "";

	public Backpack() {}

	Backpack(Hero owner, String name) {
		this.owner = owner.id();
		this.name = name;
	}

	boolean of(Hero h) { return h.id() == owner; }

	@Override public String name() { return name.isEmpty() ? super.name() : name + "'s backpack"; }

	@Override
	public boolean doPickUp(Hero hero, int pos) {
		if (of(hero)) return super.doPickUp(hero, pos);
		GLog.w("Only %s can use this.", name);
		return false;
	}

	@Override
	public void storeInBundle(Bundle b) {
		super.storeInBundle(b);
		b.put(OWNER, owner);
		b.put(NAME, name);
	}

	@Override
	public void restoreFromBundle(Bundle b) {
		super.restoreFromBundle(b);
		owner = b.getInt(OWNER);
		name = b.getString(NAME);
	}
}
