package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.sprites.StatueSprite;

/** Something to hit in the {@link DebugRoom}: it stands there, never hits back, and is whole again soon. */
public final class DebugDummy extends Mob {
	{
		spriteClass = StatueSprite.class;
		HP = HT = 10_000;
		defenseSkill = 0;
		EXP = 0;
		maxLvl = -2;
		state = PASSIVE;
		properties.add(Property.IMMOVABLE);
	}

	@Override protected boolean act() {
		// Not at once, so that a damaged bar can be seen.
		if (HP < HT) HP = Math.min(HT, HP + HT / 20);
		return super.act();
	}

	@Override public String name() { return "training dummy"; }
	@Override public String description() { return "It takes 10,000 damage and grows whole again. It never hits back."; }
	@Override public int drRoll() { return 0; }
	@Override public void beckon(int cell) {}
	@Override public boolean reset() { return true; }
}
