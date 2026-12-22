package spdcoop.shopkeeper;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hex;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Shaman;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SpectralNecromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.watabou.utils.Random;
import java.util.ArrayList;
import java.util.List;

/**
 * The magic a shopkeeper can learn, and the creature he learns each from. Damage and side
 * effects match that creature's own bolt; the game keeps those numbers inside private methods,
 * so they are the one thing written out here.
 *
 * <p>Left out on purpose: tricks that are not an attack (golem teleports, guard chains, webs,
 * gas vents) and the chaos elemental's random curse, which can do anything to anyone.
 */
public enum Spell {
	LIGHTNING(DM100.class, 3, 10, -1) {
		@Override Object source() { return new DM100.LightningBolt(); }
	},
	WEAKENING_BOLT(Shaman.RedShaman.class, 6, 15, MagicMissile.SHAMAN_RED) {
		@Override Object source() { return new Shaman.EarthenBolt(); }
		@Override void afflict(Char foe) { if (Random.Int(2) == 0) Buff.prolong(foe, Weakness.class, Weakness.DURATION); }
	},
	EXPOSING_BOLT(Shaman.BlueShaman.class, 6, 15, MagicMissile.SHAMAN_BLUE) {
		@Override Object source() { return new Shaman.EarthenBolt(); }
		@Override void afflict(Char foe) { if (Random.Int(2) == 0) Buff.prolong(foe, Vulnerable.class, Vulnerable.DURATION); }
	},
	HEXING_BOLT(Shaman.PurpleShaman.class, 6, 15, MagicMissile.SHAMAN_PURPLE) {
		@Override Object source() { return new Shaman.EarthenBolt(); }
		@Override void afflict(Char foe) { if (Random.Int(2) == 0) Buff.prolong(foe, Hex.class, Hex.DURATION); }
	},
	DARK_BOLT(Warlock.class, 12, 18, MagicMissile.SHADOW) {
		@Override Object source() { return new Warlock.DarkBolt(); }
		@Override void afflict(Char foe) {
			if (foe == Dungeon.hero && Random.Int(2) == 0) Buff.prolong(foe, Degrade.class, Degrade.DURATION);
		}
	},
	FIRE(Elemental.FireElemental.class, 0, 0, MagicMissile.FIRE) {
		@Override void afflict(Char foe) {
			if (!Dungeon.level.water[foe.pos]) Buff.affect(foe, Burning.class).reignite(foe, 4f);
		}
	},
	FROST(Elemental.FrostElemental.class, 0, 0, MagicMissile.FROST) {
		@Override void afflict(Char foe) { Freezing.freeze(foe.pos); }
	},
	BLINDING_SHOCK(Elemental.ShockElemental.class, 0, 0, -1) {
		@Override void afflict(Char foe) { Buff.affect(foe, Blindness.class, Blindness.DURATION / 2f); }
	},
	SUMMON_SKELETON(Necromancer.class, 0, 0, -1),
	SUMMON_WRAITH(SpectralNecromancer.class, 0, 0, -1);

	private final Class<? extends Mob> teacher;
	public final int min, max;
	/** MagicMissile type of the bolt, or -1 for lightning and summons. */
	public final int bolt;

	Spell(Class<? extends Mob> teacher, int min, int max, int bolt) {
		this.teacher = teacher;
		this.min = min;
		this.max = max;
		this.bolt = bolt;
	}

	public boolean summons() { return this == SUMMON_SKELETON || this == SUMMON_WRAITH; }

	/** What the damage counts as, so resistances to the original bolt still apply. */
	Object source() { return this; }

	/** Side effects of a hit. */
	void afflict(Char foe) {}

	static List<Spell> knownBy(List<Mob> creatures) {
		List<Spell> out = new ArrayList<>();
		for (Spell s : values())
			if (creatures.stream().anyMatch(m -> m.getClass() == s.teacher)) out.add(s);
		return out;
	}
}
