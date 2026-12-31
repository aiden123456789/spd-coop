package spdcoop.api;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Smite;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.TargetedClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import java.util.ArrayList;
import java.util.List;

/**
 * One of a cleric's spells in a quickslot. Slots hold items, so this is one, but it is never in a bag, never saved and never
 * at a host: it stands for the holy tome, opened at that page. {@link SpellSlots} looks after them.
 */
public final class SpellSlot extends Item implements KitSlot {
	/** Begins the action that casts one spell of a tome. The name of the spell comes after it. */
	public static final String ACTION = "SPELL:";

	public final ClericSpell spell;

	SpellSlot(ClericSpell spell) {
		this.spell = spell;
		image = ItemSpriteSheet.ARTIFACT_TOME; // the slot draws the spell's own icon over it
		defaultAction = ACTION;
		unique = true;
		bones = false;
		usesTargeting = spell instanceof TargetedClericSpell && spell.targetingFlags() != -1 && !(spell instanceof Smite); // which is held ready
	}

	@Override public String id() { return spell.getClass().getSimpleName(); }
	@Override public boolean has(Hero h) { return tome(h) != null && SpellKind.tier(h, spell) > 0; }
	@Override public HeroIcon icon() { return new HeroIcon(spell); }

	/** The tome of this hero, or null. */
	public static HolyTome tome(Hero h) { return h == null ? null : h.belongings.getItem(HolyTome.class); }

	/** Casts one of the spells of this tome, as picking it in the book would. */
	public static void cast(HolyTome tome, Hero h, ClericSpell spell) {
		if (!tome.actions(h).contains(HolyTome.AC_CAST)) {
			GLog.w("You can't read your tome now.");
			return;
		}
		if (SpellKind.tier(h, spell) == 0 || !tome.canCast(h, spell)) {
			GLog.w(Messages.get(HolyTome.class, "no_spell"));
			return;
		}
		tome.execute(h, ACTION + spell.getClass().getSimpleName()); // does nothing, but it is the tome that is being used now
		tome.targetingSpell = spell;
		if (Trinities.is(spell)) Trinities.quick(tome, h, spell);
		else spell.onCast(tome, h);
	}

	@Override
	public void execute(Hero hero) {
		HolyTome tome = tome(hero);
		if (tome == null) GLog.w("You don't have your tome.");
		else if (!HeroControls.get().cast(tome, spell)) cast(tome, hero, spell);
	}

	@Override public void execute(Hero hero, String action) { execute(hero); }
	@Override public ArrayList<String> actions(Hero hero) { return new ArrayList<>(List.of(ACTION)); }
	@Override public String actionName(String action, Hero hero) { return "CAST"; }
	@Override public int targetingPos(Hero user, int dst) { return usesTargeting ? new Ballistica(user.pos, dst, spell.targetingFlags()).collisionPos : dst; }
	@Override public String name() { return spell.name(); }
	@Override public String desc() { return spell.desc(); }
	@Override public String info() { return spell.desc(); }
	@Override public boolean isUpgradable() { return false; }
	@Override public boolean isIdentified() { return true; }
	@Override public boolean isSimilar(Item item) { return item == this; }
	/** With none left there is none: a slot greys out by the tome. */
	@Override public Item virtual() { return null; }

	/** The charges of the tome, or that of the armor for a form that has something assigned. */
	@Override
	public String status() {
		if (Trinities.held(Dungeon.hero, spell) != null) return Dungeon.hero.belongings.armor() instanceof ClassArmor a ? a.status() : null;
		HolyTome tome = tome(Dungeon.hero);
		return tome == null ? null : tome.status();
	}

	@Override
	public boolean keptThroughLostInventory() {
		HolyTome tome = tome(Dungeon.hero);
		return tome != null && tome.keptThroughLostInventory();
	}
}
