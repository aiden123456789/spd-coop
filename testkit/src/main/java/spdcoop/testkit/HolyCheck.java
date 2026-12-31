package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.GuidingLight;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWard;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWeapon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.RecallInscription;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Brimstone;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.UnstableSpellbook;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Lucky;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.watabou.utils.Bundle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import spdcoop.realtime.HolyShare;
import spdcoop.server.Room;
import spdcoop.server.Server;
import spdcoop.server.Stands;

/** What a cleric's holy weapon, holy ward and guiding light do for the heroes beside them. */
final class HolyCheck {
	private final NetCheck.Check check;
	private final Server server = new Server();
	private final Room room;
	private final Hero cleric, friend;
	private final HolyTome tome = new HolyTome();
	private Rat rat;

	static void run(NetCheck.Check check) {
		HolyCheck c = new HolyCheck(check);
		c.lent();
		c.light();
		c.book();
	}

	private HolyCheck(NetCheck.Check check) {
		this.check = check;
		server.start(4242);
		room = server.open(1, 0, HeroClass.CLERIC, new Stands.Recording());
		cleric = room.hero();
		friend = room.addHero(HeroClass.WARRIOR);
		room.withGlobals(() -> {
			for (Mob m : new ArrayList<>(room.level().mobs)) Actor.remove(m);
			room.level().mobs.clear();
			for (Hero h : room.heroes()) {
				h.HP = h.HT = 100_000;
				h.STR = 14;
			}
		});
	}

	/** What is being used right now, which only items know. */
	private static final class InHand extends Item {
		static Item now() { return curItem; }
	}

	/** What the Unstable Spellbook reads out counts as a used scroll, and Recall Inscription brings back the last one. */
	private void book() {
		cleric.talents.get(1).put(Talent.RECALL_INSCRIPTION, 2);
		UnstableSpellbook book = new UnstableSpellbook();
		List<String> read = new ArrayList<>();
		boolean[] last = {true};
		int[] left = {0};
		Class<?>[] recalled = {null, null};
		room.withHero(cleric, () -> {
			book.collect();
			cleric.belongings.artifact = book;
			// Three that ask nothing. What it reads is chance.
			for (int i = 0; i < 300 && read.size() < 3; i++) {
				RecallInscription.UsedItemTracker before = cleric.buff(RecallInscription.UsedItemTracker.class);
				if (before != null) before.detach();
				book.charge(cleric, 1000);
				book.doReadEffect(cleric);
				cleric.HP = cleric.HT;
				RecallInscription.UsedItemTracker t = cleric.buff(RecallInscription.UsedItemTracker.class);
				if (t == null) continue;
				last[0] &= InHand.now().getClass() == t.item;
				read.add(t.item.getSimpleName());
			}
			RecallInscription.UsedItemTracker t = cleric.buff(RecallInscription.UsedItemTracker.class);
			if (t == null) return;
			recalled[0] = t.item;
			left[0] = Math.round(t.visualcooldown());
			boolean can = RecallInscription.INSTANCE.chargeUse(cleric) > 0 && cleric.hasTalent(Talent.RECALL_INSCRIPTION);
			RecallInscription.INSTANCE.onCast(tome, cleric);
			recalled[1] = can && cleric.buff(RecallInscription.UsedItemTracker.class) == null ? InHand.now().getClass() : null;
		});
		check.check("a scroll read from the spellbook counts as used, and can be recalled once", read.size() == 3 && last[0] && left[0] >= 299 && recalled[0] == recalled[1],
				"read " + read + ", for " + left[0] + " turns, recalled " + recalled[1]);
	}

	/** Puts the friend this many tiles from the cleric, wherever that is, and lets a moment pass. */
	private void apart(int tiles) {
		int w = room.level().width();
		for (int cell = 0; cell < room.level().length(); cell++)
			if (cell % w > 0 && room.level().distance(cleric.pos, cell) == tiles && room.level().passable[cell]) friend.pos = cell;
		server.step();
	}

	private boolean has(Class<? extends Buff> what) { return friend.buff(what) instanceof HolyShare.Lent b && b.spdcoop$lent(); }
	private boolean both() { return has(HolyWeapon.HolyWepBuff.class) && has(HolyWard.HolyArmBuff.class); }

	private void lent() {
		Sword sword = new Sword();
		LeatherArmor armor = new LeatherArmor();
		sword.enchant(new Lucky());
		armor.inscribe(new Brimstone());
		friend.belongings.weapon = sword;
		friend.belongings.armor = armor;
		apart(5);
		boolean none = friend.buff(HolyWeapon.HolyWepBuff.class) == null;
		room.withHero(cleric, () -> {
			HolyWeapon.INSTANCE.onCast(tome, cleric);
			HolyWard.INSTANCE.onCast(tome, cleric);
		});
		server.step();
		boolean near = both();
		apart(6);
		boolean far = friend.buff(HolyWeapon.HolyWepBuff.class) == null && friend.buff(HolyWard.HolyArmBuff.class) == null;
		apart(5);
		boolean back = both();
		int[] weak = blow(sword, armor);
		boolean stays = room(() -> sword.hasEnchant(Lucky.class, friend) && armor.hasGlyph(Brimstone.class, friend));
		cleric.subClass = HeroSubClass.PALADIN;
		server.step();
		int[] strong = blow(sword, armor);
		cleric.buff(HolyWeapon.HolyWepBuff.class).extend(30);
		server.step();
		float theirs = friend.buff(HolyWeapon.HolyWepBuff.class).cooldown(), own = cleric.buff(HolyWeapon.HolyWepBuff.class).cooldown();
		Bundle b = new Bundle();
		friend.buff(HolyWeapon.HolyWepBuff.class).storeInBundle(b);
		HolyWeapon.HolyWepBuff read = new HolyWeapon.HolyWepBuff();
		read.restoreFromBundle(b);
		boolean kept = ((HolyShare.Lent) read).spdcoop$lent() && ((HolyShare.Lent) read).spdcoop$strong();
		check.check("a cleric's holy weapon and ward are on everyone within 5 tiles", none && near && far && back, none + " " + near + " " + far + " " + back);
		check.check("they are as strong as the cleric's own, and leave enchantments alone",
				Arrays.equals(weak, new int[] {2, 9}) && Arrays.equals(strong, new int[] {6, 7}) && stays && kept, Arrays.toString(weak) + " " + Arrays.toString(strong) + " " + stays + " " + kept);
		check.check("they last as long, also when a paladin makes them longer", own > 70 && Math.abs(own - theirs) < 0.2f, theirs + " of " + own);
		friend.heroClass = HeroClass.CLERIC;
		room.withHero(friend, () -> HolyWeapon.INSTANCE.onCast(tome, friend));
		float mine = friend.buff(HolyWeapon.HolyWepBuff.class).cooldown();
		check.check("another cleric's own spell takes the place of what was lent", !has(HolyWeapon.HolyWepBuff.class) && mine > 49 && mine < 52, "" + mine);
		friend.heroClass = HeroClass.WARRIOR;
		for (Hero h : room.heroes()) room.withHero(h, () -> {
			for (Buff x : h.buffs()) if (x instanceof HolyShare.Lent) x.detach();
		});
		cleric.subClass = HeroSubClass.NONE;
		server.step();
		check.check("they end when the cleric's do", friend.buff(HolyWeapon.HolyWepBuff.class) == null && friend.buff(HolyWard.HolyArmBuff.class) == null, "");
	}

	/** What a blow of the friend's deals on top, and what is left of 10 points on the friend. */
	private int[] blow(Sword sword, LeatherArmor armor) {
		int[] out = new int[2];
		room.withHero(friend, () -> {
			rat();
			int before = rat.HP;
			sword.enchantment = null;
			armor.glyph = null;
			sword.proc(friend, rat, 0);
			out[0] = before - rat.HP;
			out[1] = armor.proc(rat, friend, 10);
			sword.enchant(new Lucky());
			armor.inscribe(new Brimstone());
			clear();
		});
		return out;
	}

	private void light() {
		friend.belongings.weapon = new Sword();
		boolean[] ok = new boolean[5];
		int[] dealt = new int[4];
		rat();
		room.withHero(friend, () -> ok[0] = rat.defenseSkill(friend) > 0);
		lit();
		room.withHero(friend, () -> {
			ok[1] = rat.defenseSkill(friend) == 0;
			friend.belongings.weapon = new Greatsword(); // too heavy
			ok[2] = rat.defenseSkill(friend) > 0;
			friend.belongings.weapon = new Sword();
			dealt[0] = strike();
			ok[3] = rat.buff(GuidingLight.Illuminated.class) == null && rat.defenseSkill(friend) > 0;
		});
		cleric.upgradeTalent(Talent.SEARING_LIGHT);
		cleric.upgradeTalent(Talent.SEARING_LIGHT);
		lit();
		room.withHero(friend, () -> dealt[1] = strike());
		cleric.subClass = HeroSubClass.PRIEST;
		cleric.lvl = 7;
		lit();
		room.withHero(friend, () -> dealt[2] = strike());
		lit();
		room.withHero(friend, () -> {
			int before = rat.HP;
			Artifact.artifactProc(rat, 1, 1);
			dealt[3] = before - rat.HP;
			ok[4] = rat.buff(GuidingLight.Illuminated.class) == null;
		});
		check.check("whoever strikes an enemy that a cleric has lit hits it, unless the weapon is too heavy", ok[0] && ok[1] && ok[2] && ok[3], Arrays.toString(ok));
		// The blow itself deals nothing here, and a rat's hide takes up to 1.
		check.check("a friend's blow has the cleric's searing light and the priest's flare",
				dealt[0] == 0 && dealt[1] >= 4 && dealt[1] <= 5 && dealt[2] >= 16 && dealt[2] <= 17 && dealt[3] == 12 && ok[4], Arrays.toString(dealt));
		// The cleric alone is as before: their own blow does not set off their flare.
		lit();
		int[] own = {0};
		cleric.belongings.weapon = new Sword();
		room.withHero(cleric, () -> own[0] = strike());
		check.check("a priest's own blow has no flare, as before", own[0] >= 4 && own[0] <= 5, "" + own[0]);
	}

	private int strike() {
		int before = rat.HP;
		if (!friend.isAlive()) return -1;
		(com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero).attack(rat, 0, 0, 1);
		return before - rat.HP;
	}

	private void lit() { room.withHero(cleric, () -> Buff.affect(rat, GuidingLight.Illuminated.class)); }

	private void rat() {
		room.withGlobals(() -> {
			rat = new Rat() {
				@Override public boolean surprisedBy(com.shatteredpixel.shatteredpixeldungeon.actors.Char enemy, boolean attacking) { return false; }
			};
			rat.HP = rat.HT = 100_000;
			rat.pos = friend.pos + 1;
			com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(rat);
		});
	}

	private void clear() {
		Actor.remove(rat);
		room.level().mobs.remove(rat);
	}

	private boolean room(java.util.function.BooleanSupplier what) {
		boolean[] is = new boolean[1];
		room.withHero(friend, () -> is[0] = what.getAsBoolean());
		return is[0];
	}
}
