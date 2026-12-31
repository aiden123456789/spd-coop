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
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.UnstableSpellbook;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import spdcoop.server.Room;
import spdcoop.server.Server;
import spdcoop.server.Stands;

/** What a cleric's guiding light does for the heroes beside them, and what holy weapon and holy ward do not. */
final class HolyCheck {
	private final NetCheck.Check check;
	private final Server server = new Server();
	private final Room room;
	private final Hero cleric, friend;
	private final HolyTome tome = new HolyTome();
	private Rat rat;

	static void run(NetCheck.Check check) {
		HolyCheck c = new HolyCheck(check);
		c.own();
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

	/** Holy Weapon and Holy Ward say they are for the cleric, so a friend right beside them has nothing of it. */
	private void own() {
		room.withHero(cleric, () -> {
			friend.pos = cleric.pos + 1;
			HolyWeapon.INSTANCE.onCast(tome, cleric);
			HolyWard.INSTANCE.onCast(tome, cleric);
		});
		for (int i = 0; i < 10; i++) server.step();
		check.check("a cleric's holy weapon and holy ward are theirs alone",
				cleric.buff(HolyWeapon.HolyWepBuff.class) != null && cleric.buff(HolyWard.HolyArmBuff.class) != null
						&& friend.buff(HolyWeapon.HolyWepBuff.class) == null && friend.buff(HolyWard.HolyArmBuff.class) == null, friend.buffs().toString());
		room.withHero(cleric, () -> {
			Buff.detach(cleric, HolyWeapon.HolyWepBuff.class);
			Buff.detach(cleric, HolyWard.HolyArmBuff.class);
		});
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
}
