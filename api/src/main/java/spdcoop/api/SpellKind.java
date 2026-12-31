package spdcoop.api;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.*;
import java.util.Set;

/** What a cleric's spell is for. The spellbook is sorted by it. */
public enum SpellKind {
	/** The forms of the Trinity ability, above all others in the book. */
	TRINITY("Trinity", 0xFFCC66, BodyForm.class, MindForm.class, SpiritForm.class),
	ATTACKS("Attacks", 0xFF7755, GuidingLight.class, Sunray.class, Smite.class, Radiance.class, HolyLance.class, Judgement.class),
	BUFFS("Buffs", 0xFFFF44, HolyWeapon.class, HolyWard.class, ShieldOfLight.class, AuraOfProtection.class, MnemonicPrayer.class,
			LifeLinkSpell.class),
	HEALING("Healing", 0x66FF66, BlessSpell.class, Cleanse.class, LayOnHands.class, HallowedGround.class, DivineIntervention.class),
	/** Also where a spell goes that a newer game may bring. */
	UTILITY("Utility", 0x66CCFF, HolyIntuition.class, RecallInscription.class, DivineSense.class, WallOfLight.class, Flash.class,
			BeamingRay.class, Stasis.class);

	public final String title;
	public final int color;
	private final Set<Class<? extends ClericSpell>> spells;

	@SafeVarargs
	SpellKind(String title, int color, Class<? extends ClericSpell>... spells) {
		this.title = title;
		this.color = color;
		this.spells = Set.of(spells);
	}

	public static SpellKind of(ClericSpell s) {
		for (SpellKind k : values()) if (k.spells.contains(s.getClass())) return k;
		return UTILITY;
	}

	/** The tier of the talents that this spell comes with, from 1, or 0 if this hero does not have it. */
	public static int tier(Hero h, ClericSpell s) {
		for (int tier = 1; tier <= Talent.MAX_TALENT_TIERS; tier++) if (ClericSpell.getSpellList(h, tier).contains(s)) return tier;
		return 0;
	}

	/** The spell of that name, or null. */
	public static ClericSpell named(String name) {
		for (ClericSpell s : ClericSpell.getAllSpells()) if (s.getClass().getSimpleName().equals(name)) return s;
		return null;
	}

	/** Whether this spell was given a place here on purpose. */
	public static boolean knows(ClericSpell s) { return of(s) != UTILITY || UTILITY.spells.contains(s.getClass()); }
}
