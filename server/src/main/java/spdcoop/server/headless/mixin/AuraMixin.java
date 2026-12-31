package spdcoop.server.headless.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.api.Players;
import spdcoop.realtime.Owners;

/** What a blow does to a friend or an ally goes by their own hero, and the aura of protection by the paladin, not by whoever is nearest to the enemy. */
@Mixin(Char.class)
abstract class AuraMixin {
	/** A blow: less of it, and then the paladin's glyph, as for the allies the game knows of. */
	@WrapOperation(method = "attack(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;FFF)Z", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;defenseProc(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;I)I"))
	private int spdcoop$blow(Char hit, Char by, int damage, Operation<Integer> proc) {
		Hero paladin = Owners.aura(hit), self = Owners.behind(hit);
		int[] left = {Owners.lessened(Owners.beaming(damage, by, hit), hit)};
		if (self == null) left[0] = proc.call(hit, by, left[0]);
		else Players.as.accept(self, () -> left[0] = proc.call(hit, by, left[0]));
		// For an ally the rules may have seen to the glyph just now. For a hero they never do.
		boolean had = paladin == null || hit == paladin || hit instanceof PrismaticImage || !(hit instanceof Hero) && Owners.seen(self != null ? self : Dungeon.hero, hit);
		if (!had && left[0] >= 0 && paladin.belongings.armor() != null && !spdcoop$same(hit, paladin))
			Players.as.accept(paladin, () -> left[0] = paladin.belongings.armor().proc(by, hit, left[0]));
		return left[0];
	}

	/** An ally dodges with the talents of its own hero, and not of the one nearest to the enemy. */
	@WrapOperation(method = "hit(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;FZ)Z", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;defenseSkill(Lcom/shatteredpixel/shatteredpixeldungeon/actors/Char;)I"))
	private static int spdcoop$dodge(Char hit, Char by, Operation<Integer> skill) {
		Hero self = hit instanceof Hero ? null : Owners.behind(hit);
		if (self == null) return skill.call(hit, by);
		int[] is = new int[1];
		Players.as.accept(self, () -> is[0] = skill.call(hit, by));
		return is[0];
	}

	/** One glyph does not work twice on the same blow. */
	@Unique
	private static boolean spdcoop$same(Char hit, Hero paladin) {
		Armor own = hit instanceof Hero h ? h.belongings.armor() : null, theirs = paladin.belongings.armor();
		return own != null && own.glyph != null && theirs.glyph != null && own.glyph.getClass() == theirs.glyph.getClass();
	}

	/** Anything else that hurts. */
	@ModifyVariable(method = "damage", at = @At("HEAD"), argsOnly = true)
	private int spdcoop$harm(int damage, int same, Object src) { return src instanceof Char || damage < 0 ? damage : Owners.lessened(damage, (Char) (Object) this); }

	/** Life Link protects an empowered friend by the talent of the cleric, whoever's turn it is. */
	@WrapOperation(method = "damage", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;pointsInTalent(Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Talent;)I"))
	private int spdcoop$linked(Hero h, Talent t, Operation<Integer> points) {
		Hero cleric = t == Talent.LIFE_LINK ? Owners.empowers((Char) (Object) this) : null;
		return points.call(cleric != null ? cleric : h, t);
	}

	/** The glyphs that work in other ways than when being hit. */
	@Inject(method = "glyphLevel", at = @At("RETURN"), cancellable = true)
	private void spdcoop$glyph(Class<? extends Armor.Glyph> glyph, CallbackInfoReturnable<Integer> cir) {
		if (cir.getReturnValueI() >= 0) return;
		Hero paladin = Owners.aura((Char) (Object) this);
		if (paladin == null || (Object) this == paladin || paladin.belongings.armor() == null) return;
		if (paladin.belongings.armor().hasGlyph(glyph, paladin)) cir.setReturnValue(paladin.belongings.armor().buffedLvl());
	}
}
