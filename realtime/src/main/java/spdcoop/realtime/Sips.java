package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArcaneArmor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Drowsy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FireImbue;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FrostImbue;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Levitation;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSight;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Stamina;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ToxicImbue;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLevitation;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfMindVision;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfAquaticRejuvenation;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfArcaneArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfDragonsBlood;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfFeatherFall;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfHoneyedHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfIcyTouch;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfToxicEssence;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfEarthenArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfMagicalSight;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShielding;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfStamina;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Keeps a player who clicks twice from drinking twice. What lasts for a time can be drunk again when half of it is over.
 * Healing and shielding wait until next to nothing of the last one is left. Healing is not drunk at full health, but a shield
 * goes on top of that, and is best put up before a fight.
 */
public final class Sips {
	/** Healing or a shield of less than this part of the hero's health no longer stands in the way of the next. */
	private static final float NEXT_TO_NOTHING = 0.1f;

	/** What drinking gives, and for how many turns. 0 if it does not simply run out. */
	private record Gives(Class<? extends Buff> effect, float turns) {}

	private static final Map<Class<? extends Potion>, Gives> GIVES = Map.ofEntries(
			Map.entry(PotionOfInvisibility.class, new Gives(Invisibility.class, Invisibility.DURATION)),
			Map.entry(PotionOfPurity.class, new Gives(BlobImmunity.class, BlobImmunity.DURATION)),
			Map.entry(PotionOfHaste.class, new Gives(Haste.class, Haste.DURATION)),
			Map.entry(PotionOfLevitation.class, new Gives(Levitation.class, Levitation.DURATION)),
			Map.entry(PotionOfMindVision.class, new Gives(MindVision.class, MindVision.DURATION)),
			Map.entry(PotionOfMagicalSight.class, new Gives(MagicalSight.class, MagicalSight.DURATION)),
			Map.entry(PotionOfStamina.class, new Gives(Stamina.class, Stamina.DURATION)),
			Map.entry(PotionOfCleansing.class, new Gives(PotionOfCleansing.Cleanse.class, PotionOfCleansing.Cleanse.DURATION)),
			Map.entry(ElixirOfDragonsBlood.class, new Gives(FireImbue.class, FireImbue.DURATION)),
			Map.entry(ElixirOfIcyTouch.class, new Gives(FrostImbue.class, FrostImbue.DURATION)),
			Map.entry(ElixirOfToxicEssence.class, new Gives(ToxicImbue.class, ToxicImbue.DURATION)),
			Map.entry(ElixirOfFeatherFall.class, new Gives(ElixirOfFeatherFall.FeatherBuff.class, ElixirOfFeatherFall.FeatherBuff.DURATION)),
			Map.entry(ElixirOfArcaneArmor.class, new Gives(ArcaneArmor.class, 0)),
			Map.entry(ElixirOfAquaticRejuvenation.class, new Gives(ElixirOfAquaticRejuvenation.AquaHealing.class, 0)),
			Map.entry(PotionOfEarthenArmor.class, new Gives(Barkskin.class, 0)),
			Map.entry(PotionOfShielding.class, new Gives(Barrier.class, 0)),
			Map.entry(PotionOfHealing.class, new Gives(Healing.class, 0)),
			Map.entry(ElixirOfHoneyedHealing.class, new Gives(Healing.class, 0)));

	/** Plants, wells and talents give these too, and weaker. Those are no reason to go without a potion. */
	private static final List<Class<? extends Buff>> FROM_ELSEWHERE = List.of(Healing.class, Barrier.class, Barkskin.class);

	/** What a potion of healing cures besides. */
	private static final List<Class<? extends Buff>> CURED = List.of(Poison.class, Cripple.class, Weakness.class, Vulnerable.class,
			Bleeding.class, Blindness.class, Drowsy.class, Slow.class, Vertigo.class);

	/** Effects that came out of a bottle, and what stood on it. */
	private static final Map<Buff, String> DRUNK = new WeakHashMap<>();

	private Sips() {}

	/** The hero has drunk this. */
	public static void drunk(Hero h, Potion p) {
		Gives g = GIVES.get(p.getClass());
		Buff b = g == null ? null : longest(h, g.effect);
		if (b != null) DRUNK.put(b, p.name());
	}

	/** Why the hero should not drink this now, or null if nothing is wrong with it. An unknown potion is never refused, since that would give it away. */
	public static String refusal(Hero h, Item i) {
		if (!(i instanceof Potion p) || !p.isKnown()) return null;
		Gives g = GIVES.get(p.getClass());
		if (g == null) return null;
		Buff b = longest(h, g.effect);
		String drunk = b == null ? null : DRUNK.get(b);
		if (b != null && (drunk != null || !FROM_ELSEWHERE.contains(g.effect)) && fresh(h, b)) {
			String why = drunk == null ? "You still have that effect." : "You just used " + (drunk.matches("(?i)[aeiou].*") ? "an " : "a ") + drunk + ".";
			if (g.turns == 0) return why + " It is still working.";
			int wait = Math.max(1, (int) Math.ceil((0.5f - b.iconFadePercent()) * g.turns));
			return why + " You can use another in " + wait + (wait == 1 ? " turn." : " turns.");
		}
		if (h.HP < h.HT) return null;
		if (p instanceof PotionOfHealing && CURED.stream().allMatch(c -> h.buff(c) == null)) return "You are at full health.";
		return null;
	}

	/** Whether too much of this is left to have it again. */
	private static boolean fresh(Hero h, Buff b) {
		if (b instanceof Barrier s) return s.shielding() > h.HT * NEXT_TO_NOTHING;
		if (b instanceof Healing) return Integer.parseInt(b.iconTextDisplay()) > h.HT * NEXT_TO_NOTHING; // shows what is left to heal
		if (b instanceof Barkskin s) return s.level() * 2 > 2 + h.lvl / 3; // as strong as the potion makes it
		return b.iconFadePercent() < 0.5f;
	}

	/** There can be several of a kind. */
	private static Buff longest(Hero h, Class<? extends Buff> kind) {
		Buff best = null;
		for (Buff b : h.buffs(kind)) if (best == null || b.cooldown() > best.cooldown()) best = b;
		return best;
	}
}
