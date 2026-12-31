package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.PowerOfMany;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.BlessSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.GuidingLight;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWard;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.LayOnHands;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Stasis;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RotHeart;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Wandmaker;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClericArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CeremonialCandle;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CorpseDust;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.ImpStatue;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfTransfusion;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.HealingDart;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.plants.Rotberry;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.PathFinder;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import spdcoop.api.Friends;
import spdcoop.api.SpellKind;
import spdcoop.api.SpellSlot;
import spdcoop.net.Messages;
import spdcoop.realtime.QuestLog;
import spdcoop.server.Carried;
import spdcoop.server.Fx;
import spdcoop.server.QuestRewards;
import spdcoop.server.Room;
import spdcoop.server.Spellbook;
import spdcoop.server.headless.Stage;

/** What a party shares: a clean start after a fall, quest rewards, the way down in a fight, and a blessing. */
final class PartyCheck {
	private final FallCheck f;
	private NetCheck.Client a, b;
	private Hero ha, hb;
	private Room room;

	static void run(FallCheck f) throws Exception { new PartyCheck(f).play(); }

	private PartyCheck(FallCheck f) { this.f = f; }

	private void join() throws Exception {
		a = f.join("ann", "WARRIOR");
		b = f.join("bob", "CLERIC");
		ha = f.hero(a);
		hb = f.hero(b);
		room = f.room(ha.id());
	}

	private void play() throws Exception {
		join();
		StairsCheck.calm(room);
		poison();
		bless();
		hands();
		pain();
		altar();
		helps();
		spells();
		thrown();
		crystals();
		wands();
		gifts();
		ghost();
		smith();
		mine();
		stairs();
		vault();
		quests();
		f.check("nothing broke on the way", f.failures() == 0, f.failures() + " failures");
	}

	private static String names(List<Char> all) { return all.stream().map(c -> c == null ? "nobody" : c.getClass().getSimpleName() + " " + c.id()).toList().toString(); }

	private void wait(int beats) throws Exception { f.until(beats, () -> false); }

	/** Both heroes side by side in the open, as far from the stairs as it goes. */
	private void together() {
		Level l = room.level();
		room.withHero(ha, () -> {
			PathFinder.buildDistanceMap(l.entrance(), l.passable);
			int[] far = PathFinder.distance.clone();
			int best = -1;
			for (int c = 0; c < far.length; c++) {
				if (far[c] == Integer.MAX_VALUE || l.heaps.get(c) != null || l.getTransition(c) != null || !l.insideMap(c)) continue;
				int free = 0;
				for (int n : PathFinder.NEIGHBOURS8) if (l.passable[c + n] && !l.avoid[c + n] && l.heaps.get(c + n) == null && l.getTransition(c + n) == null && l.traps.get(c + n) == null) free++;
				if (free == 8 && (best < 0 || far[c] < far[best])) best = c;
			}
			ha.pos = best;
			hb.pos = best + 1;
			for (Hero h : List.of(ha, hb)) {
				h.HP = h.HT;
				h.curAction = null;
			}
			Dungeon.observe();
		});
		room.withHero(hb, Dungeon::observe);
	}

	private void poison() throws Exception {
		together();
		wait(20);
		int fell = ha.pos;
		room.withHero(ha, () -> {
			Buff.affect(ha, Poison.class).set(30);
			ha.damage(5000, new Gold());
			Buff.affect(ha, Poison.class).set(30); // as a poison dart does, after its damage
		});
		boolean down = f.until(100, () -> !ha.isAlive());
		int was = a.floors;
		b.send(new Messages.Act(fell % room.level().width(), fell / room.level().width()));
		boolean up = f.until(600, () -> a.floors > was && ha.isAlive());
		boolean clean = ha.buff(Poison.class) == null;
		int hp = ha.HP;
		wait(200);
		f.check("nobody gets up still poisoned", down && up && clean && ha.HP >= hp, "down " + down + ", up " + up + ", clean " + clean + ", health " + hp + " then " + ha.HP);
	}

	private void bless() throws Exception {
		together();
		HolyTome tome = new HolyTome();
		Rat rat = new Rat();
		MirrorImage image = new MirrorImage();
		List<List<Char>> seen = new ArrayList<>();
		room.withHero(hb, () -> {
			hb.talents.get(1).put(Talent.BLESS, 1);
			int w = room.level().width();
			rat.pos = hb.pos + w;
			rat.state = rat.PASSIVE;
			image.pos = hb.pos - w;
			GameScene.add(rat);
			GameScene.add(image);
			Dungeon.observe();
			CellSelector.Listener l = new CellSelector.Listener() {
				@Override public void onSelect(Integer cell) {}
				@Override public String prompt() { return "?"; }
			};
			Friends.ask(l);
			List<Char> order = new ArrayList<>(List.of(Friends.target()));
			for (int i = 0; i < 3; i++) order.add(Friends.next(1));
			seen.add(order);
			// By direction: ann is to the west of bob, the image north of him.
			List<Char> ways = new ArrayList<>();
			ways.add(Friends.toward(-1, 0));
			ways.add(Friends.toward(1, 0));
			ways.add(Friends.toward(0, -1));
			ways.add(Friends.toward(0, 1));
			seen.add(ways);
			BlessSpell.INSTANCE.onCast(tome, hb);
		});
		boolean asked = f.until(100, () -> b.question != null);
		boolean friend = asked && b.question.kind() == Messages.Question.KIND_CELL && b.question.usable().equals(List.of(1));
		if (asked) b.answer(ha.pos);
		boolean blessed = f.until(100, () -> ha.buff(Bless.class) != null);
		wait(60);
		room.withHero(hb, () -> GuidingLight.INSTANCE.onCast(tome, hb));
		boolean foe = f.until(100, () -> b.question != null) && b.question.usable().isEmpty();
		if (b.question != null) b.answer(-1);
		wait(20);
		room.withHero(hb, () -> {
			for (Mob m : List.of(rat, image)) {
				m.destroy();
			}
		});
		f.check("a blessing begins with the other players, then goes to allies and then to the cleric, and back", seen.get(0).equals(List.of(ha, image, hb, ha)), names(seen.get(0)));
		f.check("it can be sent any way from there", seen.get(1).equals(java.util.Arrays.asList(null, hb, image, hb)), names(seen.get(1)));
		f.check("a player is told that a blessing is for friends, and a light is not", friend && blessed && foe, friend + " " + blessed + " " + foe);
	}

	/** Laying on hands is aimed like a blessing, but only reaches who stands beside the cleric. */
	private void hands() throws Exception {
		together();
		HolyTome tome = new HolyTome();
		List<List<Char>> reach = new ArrayList<>();
		room.withHero(hb, () -> {
			hb.talents.get(1).put(Talent.LAY_ON_HANDS, 1);
			ha.HP = 1;
			LayOnHands.INSTANCE.onCast(tome, hb);
			reach.add(Friends.all());
			int was = ha.pos;
			ha.pos = was - 1;
			Dungeon.observe();
			reach.add(Friends.all());
			ha.pos = was;
		});
		boolean asked = f.until(100, () -> b.question != null);
		boolean beside = asked && b.question.usable().equals(List.of(2));
		if (asked) b.answer(ha.pos);
		boolean healed = f.until(100, () -> ha.HP > 5);
		wait(40);
		f.check("laying on hands goes to friends, and only to those beside the cleric", reach.get(0).equals(List.of(ha, hb)) && reach.get(1).equals(List.of(hb)), names(reach.get(0)) + " and " + names(reach.get(1)));
		f.check("a player is told so, and it heals the friend", beside && healed, beside + " " + healed);
	}

	private static long warnings(NetCheck.Client c) { return c.sounds.stream().filter(x -> x.equals(Assets.Sounds.HEALTH_WARN) || x.equals(Assets.Sounds.HEALTH_CRITICAL)).count(); }

	private static long flashes(NetCheck.Client c) { return c.effects.stream().filter(x -> x.name().equals(Fx.FLASH)).count(); }

	/** Whoever is hurt badly sees red and hears it. The others don't. */
	private void pain() throws Exception {
		together();
		wait(10);
		long[] was = {flashes(a), warnings(a), flashes(b), warnings(b)};
		int hp = ha.HP;
		room.withHero(hb, () -> ha.damage(ha.HP * 4 / 5, new Rat()));
		wait(20);
		boolean whose = !a.effects.isEmpty() && a.effects.stream().filter(x -> x.name().equals(Fx.FLASH)).allMatch(x -> x.actorId() == ha.id());
		f.check("only who is hurt badly sees red and hears it", ha.HP < hp && flashes(a) == was[0] + 1 && warnings(a) == was[1] + 1 && whose && flashes(b) == was[2] && warnings(b) == was[3],
				ha.HP + " of " + hp + ", flashes " + flashes(a) + " and " + flashes(b) + ", sounds " + warnings(a) + " and " + warnings(b));
		room.withHero(ha, () -> ha.HP = ha.HT);
	}

	/** A window that takes a slain creature away must not feed it to its own copy of the sacrificial fire. */
	private void altar() {
		int[] left = {0, 0};
		boolean[] lies = {true};
		room.withHero(hb, () -> {
			Level l = room.level();
			int cell = hb.pos + l.width();
			SacrificialFire fire = Blob.seed(cell, 1, SacrificialFire.class, l);
			Rat rat = new Rat();
			rat.pos = cell;
			GameScene.add(rat);
			Buff.affect(rat, SacrificialFire.Marked.class, 5);
			left[0] = fire.volume;
			rat.HP = 0;
			Carried.strip(rat);
			l.mobs.remove(rat);
			Actor.remove(rat);
			left[1] = fire.volume;
			lies[0] = l.heaps.get(cell) != null;
			fire.fullyClear();
			l.blobs.remove(SacrificialFire.class);
		});
		f.check("no window finishes a sacrifice by itself", left[0] == 1 && left[1] == 1 && !lies[0], left[0] + " then " + left[1] + (lies[0] ? ", with a prize" : ""));
	}

	/** What helps an ally locks on to friends, and works on them. */
	private void helps() throws Exception {
		together();
		HealingDart dart = new HealingDart();
		WandOfTransfusion wand = new WandOfTransfusion();
		Rat rat = new Rat();
		room.withHero(hb, () -> {
			dart.collect();
			wand.identify().collect();
			rat.pos = hb.pos + room.level().width();
			rat.HP = rat.HT = 500;
			rat.state = rat.PASSIVE;
			GameScene.add(rat);
			Dungeon.observe();
			ha.HP = 1;
			dart.execute(hb, Item.AC_THROW);
		});
		boolean asked = f.until(100, () -> b.question != null) && b.question.usable().equals(List.of(Friends.Aim.OTHERS.code()));
		if (b.question != null) b.answer(ha.pos);
		boolean healed = f.until(200, () -> ha.HP > 3);
		f.check("a healing dart is for friends, and heals one", asked && healed, asked + " " + ha.HP);
		wait(60);

		List<Char> aims = new ArrayList<>();
		room.withHero(hb, () -> {
			for (Buff x : ha.buffs(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing.class)) x.detach();
			ha.HP = 1;
			wand.execute(hb, Wand.AC_ZAP);
			aims.add(Friends.target());
			ha.HP = ha.HT;
			aims.add(Friends.target());
			ha.HP = 1;
		});
		boolean both = f.until(100, () -> b.question != null) && b.question.usable().equals(List.of(Friends.Aim.HURT_OR_FOE.code()));
		if (b.question != null) b.answer(ha.pos);
		boolean fed = f.until(200, () -> ha.HP > 1);
		f.check("transfusion goes to a friend who is hurt, or else to an enemy, and heals a player", both && fed && aims.equals(List.of(ha, rat)), both + " " + ha.HP + " " + names(aims));
		wait(60);
		room.withHero(hb, () -> new WandOfFrost().identify().execute(hb, Wand.AC_ZAP));
		boolean plain = f.until(100, () -> b.question != null) && b.question.usable().isEmpty();
		if (b.question != null) b.answer(-1);
		wait(20);

		List<Char> many = new ArrayList<>();
		boolean[] can = {true, false};
		room.withHero(hb, () -> {
			hb.talents.get(3).put(Talent.STASIS, 1);
			new PowerOfMany().use(null, hb);
			many.addAll(Friends.all());
			Buff.affect(ha, PowerOfMany.PowerBuff.class, 5);
			can[0] = Stasis.INSTANCE.canCast(hb);
			Buff.detach(ha, PowerOfMany.PowerBuff.class);
			hb.talents.get(3).remove(Talent.STASIS);
			rat.destroy();
			ha.HP = ha.HT;
		});
		boolean power = f.until(100, () -> b.question != null) && b.question.usable().equals(List.of(Friends.Aim.OTHERS_OR_PLACE.code()));
		if (b.question != null) b.answer(-1);
		wait(20);
		f.check("the wand after it is for enemies again, and the power of many is for others only", plain && power && many.equals(List.of(ha)), plain + " " + power + " " + names(many));
		f.check("a player cannot be put into stasis", !can[0], "");
		summons();
	}

	/** An empty tile makes an ally of light, which then goes where it is sent. */
	private void summons() throws Exception {
		ClassArmor armor = new ClericArmor();
		int[] place = {-1};
		room.withHero(hb, () -> {
			armor.charge = 100;
			Dungeon.observe();
			new PowerOfMany().use(armor, hb);
			place[0] = Friends.place();
		});
		boolean asked = f.until(100, () -> b.question != null);
		if (asked) b.answer(place[0]);
		Char[] made = {null};
		boolean there = f.until(100, () -> {
			room.withHero(hb, () -> made[0] = PowerOfMany.getPoweredAlly());
			return made[0] instanceof PowerOfMany.LightAlly && a.world.get(made[0].id()) != null && b.world.get(made[0].id()) != null;
		});
		f.check("the power of many summons an ally on an empty tile, and both players see it", asked && there && armor.charge < 100, place[0] + " " + made[0] + " " + armor.charge);
		if (!there) return;
		wait(60);

		float charge = armor.charge;
		Rat rat = new Rat();
		List<Char> aims = new ArrayList<>();
		room.withHero(hb, () -> {
			for (int c : PathFinder.NEIGHBOURS8) if (room.level().passable[made[0].pos + c] && Actor.findChar(made[0].pos + c) == null) rat.pos = made[0].pos + c;
			rat.HP = rat.HT = 500;
			rat.state = rat.PASSIVE;
			GameScene.add(rat);
			Dungeon.observe();
			new PowerOfMany().use(armor, hb);
			aims.addAll(Friends.all());
		});
		boolean sends = f.until(100, () -> b.question != null) && b.question.usable().equals(List.of(Friends.Aim.SEND.code()));
		if (b.question != null) b.answer(rat.pos);
		boolean bitten = f.until(300, () -> rat.HP < 500);
		f.check("it is sent at an enemy for nothing", sends && bitten && armor.charge >= charge && aims.equals(List.of(rat, hb)), sends + " " + rat.HP + " " + names(aims));
		room.withHero(hb, () -> {
			rat.destroy();
			Buff.detach(made[0], PowerOfMany.PowerBuff.class);
			((PowerOfMany.LightAlly) made[0]).destroy();
		});
		wait(90); // long enough that the players say they are still there
	}

	/** The book says which spells it has, and a spell can be cast from outside it. */
	private void spells() throws Exception {
		List<String> lost = new ArrayList<>();
		for (ClericSpell s : ClericSpell.getAllSpells()) if (!SpellKind.knows(s)) lost.add(s.name());
		f.check("every spell has its place in the book", lost.isEmpty(), lost.toString());
		together();
		HolyTome tome = hb.belongings.getItem(HolyTome.class);
		room.withHero(hb, () -> {
			tome.directCharge(9);
			tome.execute(hb, HolyTome.AC_CAST);
		});
		boolean open = f.until(100, () -> b.question != null);
		List<String> names = open ? Spellbook.read(b.question.prompt()) : List.of();
		int ward = names == null ? -1 : names.indexOf("HolyWard");
		boolean same = ward >= 0 && names.size() == b.question.choices().size() && b.question.choices().get(ward).toLowerCase().contains("ward");
		if (open) b.answer(Spellbook.QUICK + Math.max(0, ward));
		wait(20);
		boolean[] quick = {false};
		room.withHero(hb, () -> {
			var bundle = new com.watabou.utils.Bundle();
			tome.storeInBundle(bundle);
			quick[0] = bundle.toString().contains("HolyWard");
		});
		f.check("a player's window learns which spells are in the book, and can make one the quick one", same && quick[0] && hb.buff(HolyWard.HolyArmBuff.class) == null, names + " " + same + " " + quick[0]);
		b.send(new Messages.UseItem(Carried.id(tome), SpellSlot.ACTION + "HolyWard", 0));
		boolean cast = f.until(200, () -> hb.buff(HolyWard.HolyArmBuff.class) != null);
		b.send(new Messages.UseItem(Carried.id(tome), SpellSlot.ACTION + "Judgement", 0));
		b.send(new Messages.UseItem(Carried.id(tome), SpellSlot.ACTION + "Nonsense", 0));
		wait(40);
		f.check("a spell from a quickslot is cast by the host", cast, "");
	}

	/** Whoever is knocked back is there for the host too, not only on the screens. */
	private void thrown() throws Exception {
		together();
		Rat rat = new Rat();
		room.withHero(ha, () -> {
			rat.pos = ha.pos + room.level().width();
			rat.HP = rat.HT = 500;
			rat.state = rat.PASSIVE;
			GameScene.add(rat);
		});
		wait(10);
		int from = rat.pos, w = room.level().width();
		a.effects.clear();
		room.withHero(ha, () -> {
			Ballistica way = new Ballistica(ha.pos, rat.pos, Ballistica.STOP_TARGET);
			way = new Ballistica(way.collisionPos, way.path.get(way.path.size() - 1), Ballistica.PROJECTILE);
			WandOfBlastWave.throwChar(rat, way, 1, true, false, this);
		});
		wait(10);
		int[] seen = a.world.get(rat.id());
		int shown = a.effects.stream().filter(x -> x.name().equals(Fx.PUSH)).mapToInt(x -> x.args().get(2)).findFirst().orElse(-1);
		int at = seen == null ? -1 : seen[0] + seen[1] * w;
		f.check("whoever is knocked back is there on the host and on every screen", rat.pos != from && rat.pos == shown && at == rat.pos, "from " + from + " to " + rat.pos + ", shown to " + shown + ", told " + at);
		room.withHero(ha, rat::destroy);
	}

	/** Rock beside crystals breaks them a moment later, and the hero goes on right after. */
	private void crystals() throws Exception {
		together();
		wait(60);
		Level l = room.level();
		int cell = ha.pos - 1, w = l.width();
		int[] was = {l.map[cell], l.map[cell - w]};
		boolean[] on = {false};
		room.withHero(ha, () -> {
			l.map[cell] = Terrain.MINE_BOULDER;
			l.map[cell - w] = Terrain.MINE_CRYSTAL;
			ha.curAction = new HeroAction.Mine(cell);
			try {
				var mine = Hero.class.getDeclaredMethod("actMine", HeroAction.Mine.class);
				mine.setAccessible(true);
				mine.invoke(ha, ha.curAction);
				on[0] = ha.ready;
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		});
		f.check("mining beside crystals breaks them, and does not hold the hero", on[0] && l.map[cell - w] != Terrain.MINE_CRYSTAL, on[0] + " " + l.map[cell - w]);
		room.withHero(ha, () -> {
			Level.set(cell, was[0]);
			Level.set(cell - w, was[1]);
		});
	}

	/** Puts this person beside both heroes. */
	private void place(NPC npc) throws Exception {
		together();
		room.withHero(ha, () -> {
			npc.pos = ha.pos + room.level().width();
			GameScene.add(npc);
		});
		wait(20);
	}

	private boolean there(Mob npc) {
		boolean[] out = {false};
		room.withGlobals(() -> out[0] = room.level().mobs.contains(npc));
		return out[0];
	}

	/** Talks to them and presses these, one after the other. False if one is not offered. */
	private boolean choose(NetCheck.Client c, Mob npc, String... words) throws Exception {
		int w = room.level().width();
		c.question = null;
		c.send(new Messages.Act(npc.pos % w, npc.pos / w));
		Messages.Question[] was = {null};
		for (String word : words) {
			if (!f.until(300, () -> c.question != null && c.question != was[0])) return false;
			was[0] = c.question;
			int at = -1;
			for (int i = 0; i < was[0].choices().size(); i++) if (was[0].usable().contains(i) && was[0].choices().get(i).toLowerCase().contains(word)) at = i;
			if (at < 0) return false;
			c.answer(at);
		}
		wait(80);
		return true;
	}

	private int has(Hero h, Class<? extends Item> kind) {
		int[] n = {0};
		room.withHero(h, () -> { for (Item i : h.belongings) if (i.getClass() == kind) n[0] += i.quantity(); });
		return n[0];
	}

	private static void set(Class<?> k, Object on, String field, Object value) {
		try {
			Field x = k.getDeclaredField(field);
			x.setAccessible(true);
			x.set(on, value);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	/** The host program ends, starts again, and both come back. */
	private void again() throws Exception {
		f.restart();
		join();
	}

	private <T extends Mob> T find(Class<T> kind) {
		for (Mob m : room.level().mobs) if (kind.isInstance(m)) return kind.cast(m);
		return null;
	}

	private void wands() throws Exception {
		Wandmaker npc = new Wandmaker();
		place(npc);
		for (String s : List.of("spawned", "given")) set(Wandmaker.Quest.class, null, s, true);
		set(Wandmaker.Quest.class, null, "type", 1);
		Wandmaker.Quest.wand1 = new WandOfFireblast();
		Wandmaker.Quest.wand2 = new WandOfFrost();
		boolean early = choose(b, npc, "fireblast");
		b.question = null;
		room.withHero(ha, () -> new CorpseDust().collect());
		boolean first = choose(a, npc, "fireblast", "confirm");
		boolean one = has(ha, WandOfFireblast.class) == 1 && has(ha, CorpseDust.class) == 0;
		boolean stays = there(npc), told = b.lines.stream().anyMatch(x -> x.contains("Wandmaker has a reward for you"));
		boolean twice = choose(a, npc, "frost");
		again();
		npc = find(Wandmaker.class);
		together();
		Wandmaker him = npc;
		room.withHero(ha, () -> him.pos = ha.pos + room.level().width());
		wait(20);
		boolean twiceToo = choose(a, npc, "frost");
		boolean second = choose(b, npc, "fireblast", "confirm");
		boolean other = has(hb, WandOfFireblast.class) == 1 && has(ha, WandOfFireblast.class) == 1;
		f.check("one hero brings the wandmaker what he wants, and everyone chooses a wand", !early && first && one && stays && told && second && other && !there(npc),
				"early " + early + ", first " + first + " " + one + ", stays " + stays + ", told " + told + ", second " + second + " " + other + ", gone " + !there(npc));
		f.check("nobody gets two, not even when the host starts again in between", !twice && !twiceToo && has(ha, WandOfFrost.class) == 0, twice + " " + twiceToo);
	}

	/** What this player's notes say of a quest: a letter for each step, and which quest comes first. */
	private static String log(NetCheck.Client c, String title) {
		StringBuilder s = new StringBuilder();
		for (QuestLog.Quest q : c.quests) if (q.title().contains(title)) for (QuestLog.Step x : q.steps()) s.append("ODX".charAt(x.state()));
		return s.toString();
	}

	private int lying(Hero h, Class<? extends Item> kind) {
		int[] n = {0};
		room.withHero(h, () -> { for (var heap : room.level().heaps.valueList()) for (Item i : heap.items) if (i.getClass() == kind) n[0] += i.quantity(); });
		return n[0];
	}

	private void take(Hero h, Class<? extends Item> kind) {
		room.withHero(h, () -> {
			for (var heap : room.level().heaps.valueList()) for (Item i : List.copyOf(heap.items)) if (i.getClass() == kind) {
				heap.remove(i);
				i.collect();
			}
		});
	}

	/** The Rotberry seed is good for a potion as well: everyone has one, for a wand or to keep. */
	private void gifts() throws Exception {
		QuestRewards.forget();
		QuestLog.forget();
		Statistics.questScores[1] = 0;
		Wandmaker npc = new Wandmaker();
		place(npc);
		for (String s : List.of("spawned", "given")) set(Wandmaker.Quest.class, null, s, true);
		set(Wandmaker.Quest.class, null, "type", 3);
		Wandmaker.Quest.wand1 = new WandOfFireblast();
		Wandmaker.Quest.wand2 = new WandOfFrost();
		int had = has(ha, WandOfFireblast.class), others = has(hb, WandOfFireblast.class);
		wait(20);
		String before = log(a, "Wandmaker");
		RotHeart heart = new RotHeart();
		room.withHero(ha, () -> {
			heart.pos = ha.pos - 2 * room.level().width();
			GameScene.add(heart);
			heart.die(null);
		});
		wait(20);
		boolean each = lying(ha, Rotberry.Seed.class) == 1 && lying(hb, Rotberry.Seed.class) == 1;
		String dead = log(a, "Wandmaker");
		take(ha, Rotberry.Seed.class);
		take(hb, Rotberry.Seed.class);
		wait(20);
		String found = log(b, "Wandmaker");
		boolean first = choose(a, npc, "fireblast", "confirm") && has(ha, WandOfFireblast.class) == had + 1 && has(ha, Rotberry.Seed.class) == 0;
		boolean keeps = has(hb, Rotberry.Seed.class) == 1 && there(npc), twice = choose(a, npc, "frost");
		f.check("a slain rot heart leaves everyone a seed, and handing one in is up to each", each && first && keeps && !twice,
				"each " + each + ", first " + first + ", keeps " + keeps + ", twice " + twice);
		again();
		npc = find(Wandmaker.class);
		together();
		Wandmaker him = npc;
		room.withHero(ha, () -> him.pos = ha.pos + room.level().width());
		wait(20);
		String done = log(a, "Wandmaker"), still = log(b, "Wandmaker");
		Item[] seed = {null};
		room.withHero(hb, () -> seed[0] = hb.belongings.getItem(Rotberry.Seed.class).detach(hb.belongings.backpack));
		wait(20);
		String used = log(b, "Wandmaker");
		boolean without = choose(b, npc, "fireblast");
		b.question = null;
		room.withHero(hb, () -> seed[0].collect());
		boolean second = choose(b, npc, "fireblast", "confirm") && has(hb, WandOfFireblast.class) == others + 1;
		f.check("without the seed there is no wand, and with it there still is one when the others have theirs", !without && second && !there(npc) && Wandmaker.Quest.wand1 == null,
				"without " + without + ", second " + second + ", gone " + !there(npc));
		f.check("the quest log ticks off the steps for each hero, also when the host starts again", before.equals("OOO") && dead.equals("DOO") && found.equals("DDO") && done.equals("DDD") && still.equals("DDO") && used.equals("DDX"),
				String.join(" ", before, dead, found, done, still, used));

		// Somebody who was not there when the seeds were left has nothing to bring.
		QuestRewards.forget();
		QuestRewards.handed(new Rotberry.Seed(), List.of(ha));
		Wandmaker.Quest.wand1 = new WandOfFireblast();
		Wandmaker.Quest.wand2 = new WandOfFrost();
		Wandmaker again = new Wandmaker();
		place(again);
		boolean late = choose(b, again, "frost", "confirm") && has(hb, WandOfFrost.class) > 0;
		boolean mustBring = !choose(a, again, "frost");
		f.check("who joined after that gets a wand all the same", late && mustBring, late + " " + mustBring);
		room.withHero(ha, () -> {
			for (var x : List.of(ha, hb)) for (Item i : List.copyOf(x.belongings.backpack.items)) if (i instanceof WandOfFrost) i.detachAll(x.belongings.backpack);
			again.destroy();
		});
		a.question = b.question = null;
	}

	/** What is good for the Wandmaker's quest only lies there once for all: the dust, and the four candles. */
	static void offerings(FallCheck f) throws Exception {
		for (int type = 1; type <= 2; type++) {
			Class<? extends Item> kind = type == 1 ? CorpseDust.class : CeremonialCandle.class;
			NetCheck.Client a = f.join(type == 1 ? "ann" : "cat", "WARRIOR"), b = f.join(type == 1 ? "bob" : "dan", "CLERIC");
			Hero ha = f.hero(a), hb = f.hero(b);
			set(Wandmaker.Quest.class, null, "spawned", false);
			set(Wandmaker.Quest.class, null, "type", type);
			int floor = 6 + type;
			FallCheck.send(f.room(ha.id()), ha, floor);
			f.until(400, () -> f.room(ha.id()) != null && f.room(ha.id()).depth() == floor);
			FallCheck.send(f.room(hb.id()), hb, floor);
			f.until(400, () -> f.room(hb.id()) == f.room(ha.id()));
			Room room = f.room(ha.id());
			List<List<Item>> found = new ArrayList<>();
			for (Hero h : List.of(ha, hb)) room.withHero(h, () -> {
				List<Item> all = new ArrayList<>();
				for (var heap : room.level().heaps.valueList()) for (Item i : heap.items) if (i.getClass() == kind) all.add(i);
				found.add(all);
			});
			boolean same = found.get(0).size() == (type == 1 ? 1 : 4) && found.get(1).size() == found.get(0).size();
			for (Item i : found.get(0)) same &= found.get(1).stream().anyMatch(x -> x == i);
			f.check("there is one " + kind.getSimpleName() + " find for the whole party", same, found.get(0).size() + " and " + found.get(1).size() + " on floor " + room.depth());
		}
	}

	/** After all of them, the latest is on top, everyone has had what there was, and whoever gave them is still in the notes. */
	private void quests() throws Exception {
		wait(20);
		List<String> titles = b.quests.stream().map(QuestLog.Quest::title).toList();
		f.check("the quest log has the latest quest on top", titles.equals(List.of("The Ambitious Imp", "The Troll Blacksmith", "The Sad Ghost", "The Old Wandmaker")) && log(b, "Ghost").equals("DD"),
				titles + "");
		int[] known = {0, 0};
		room.withHero(hb, () -> {
			for (QuestLog.Quest q : b.quests) {
				if (q.floor() == 0) continue; // nobody saw them in this check
				known[0]++;
				ArrayList<Notes.Record> notes = QuestLog.withDone(QuestLog.withDone(new ArrayList<>(), q.floor()), q.floor()); // nobody twice
				if (notes.stream().map(QuestLog::about).filter(x -> x != null && x.kind() == q.kind() && x.steps().equals(q.steps())).count() == 1) known[1]++;
			}
		});
		f.check("whoever gave a quest stays in the notes with it", known[0] >= 3 && known[1] == known[0], known[1] + " of " + known[0] + " " + b.quests);
	}

	private void ghost() throws Exception {
		Ghost npc = new Ghost();
		place(npc);
		for (String s : List.of("spawned", "given", "processed")) set(Ghost.Quest.class, null, s, true);
		set(Ghost.Quest.class, null, "type", 1);
		set(Ghost.Quest.class, null, "depth", room.depth());
		Ghost.Quest.weapon = new Sword();
		Ghost.Quest.armor = new LeatherArmor();
		int before = has(ha, LeatherArmor.class);
		npc.state = npc.PASSIVE;
		boolean first = choose(a, npc, "leather", "confirm");
		boolean stays = there(npc), twice = choose(a, npc, "sword");
		a.question = null;
		boolean second = choose(b, npc, "sword", "confirm");
		f.check("the ghost has a reward for everyone", first && has(ha, LeatherArmor.class) == before + 1 && stays && !twice && second && has(hb, Sword.class) == 1 && !there(npc),
				"first " + first + ", stays " + stays + ", twice " + twice + ", second " + second + ", gone " + !there(npc));
	}

	private void smith() throws Exception {
		Blacksmith npc = new Blacksmith();
		place(npc);
		for (String s : List.of("spawned", "given", "completed")) set(Blacksmith.Quest.class, null, s, true);
		set(Blacksmith.Quest.class, null, "type", 1);
		Blacksmith.Quest.favor = 2000;
		Blacksmith.Quest.pickaxe = new Pickaxe();
		Blacksmith.Quest.freePickaxe = false;
		Blacksmith.Quest.smithRewards = new ArrayList<>(List.of(new Sword(), new Greatsword(), new PlateArmor()));
		int gold = a.gold;
		boolean first = choose(a, npc, "cash", "give me");
		boolean paid = a.gold == gold + 2000, open = Blacksmith.Quest.rewardsAvailable();
		choose(a, npc, "cash");
		a.question = null;
		boolean second = choose(b, npc, "_smith", "warm", "greatsword", "confirm");
		boolean got = has(hb, Greatsword.class) == 1;
		f.check("the blacksmith owes everyone as much as the one who went to the mine", first && paid && open && second && got && !Blacksmith.Quest.rewardsAvailable() && a.gold == gold + 2000,
				"first " + first + " " + paid + ", open " + open + ", second " + second + " " + got + ", done " + !Blacksmith.Quest.rewardsAvailable());
	}

	/** The blacksmith's errand itself, for two. */
	private void mine() throws Exception {
		QuestRewards.forget();
		Blacksmith npc = new Blacksmith();
		place(npc);
		for (String s : List.of("given", "started", "bossBeaten", "completed")) set(Blacksmith.Quest.class, null, s, false);
		Blacksmith.Quest.favor = 0;
		Blacksmith.Quest.smithRewards = null;
		Blacksmith.Quest.pickaxe = new Pickaxe().identify(false);
		Blacksmith.Quest.freePickaxe = false;
		int w = room.level().width(), mine = has(ha, Pickaxe.class);
		a.question = null;
		a.send(new Messages.Act(npc.pos % w, npc.pos / w));
		if (f.until(300, () -> a.question != null)) a.answer(-1);
		wait(40);
		if (a.question != null) a.answer(-1);
		wait(20);
		int handed = has(ha, Pickaxe.class) - mine;
		List<Item> lie = new ArrayList<>();
		room.withHero(hb, () -> {
			for (var heap : room.level().heaps.valueList()) for (Item i : List.copyOf(heap.items)) if (i instanceof Pickaxe) {
				lie.add(i);
				heap.remove(i);
				i.collect();
			}
			new DarkGold().quantity(20).collect();
		});
		f.check("the blacksmith has a pickaxe for everyone", handed == 1 && lie.size() == 1, "handed over " + handed + ", on the floor " + lie.size());

		boolean[] done = {true, false};
		int[] favor = {0, 0};
		Item[] back = {null, null};
		boolean[] free = {false};
		room.withHero(ha, () -> {
			new DarkGold().quantity(10).collect();
			Blacksmith.Quest.complete(); // both are down there
			done[0] = Blacksmith.Quest.completed();
		});
		for (Item i : List.copyOf(hb.belongings.backpack.items)) if (i instanceof Pickaxe p) hb.belongings.secondWep = (Pickaxe) p.detachAll(hb.belongings.backpack);
		boolean kept = has(ha, DarkGold.class) == 10 && has(ha, Pickaxe.class) == mine + 1;
		room.withHero(ha, () -> {
			Stage.party = () -> List.of(ha); // bob has gone up
			Blacksmith.Quest.complete();
			done[1] = Blacksmith.Quest.completed();
			int i = 0;
			for (Hero h : List.of(ha, hb)) {
				Stage.rewards.enter(h);
				favor[i] = Blacksmith.Quest.favor;
				free[0] |= Blacksmith.Quest.freePickaxe;
				back[i++] = Blacksmith.Quest.pickaxe;
				Stage.rewards.leave();
			}
			npc.destroy();
		});
		int[] left = {has(ha, Pickaxe.class), has(hb, Pickaxe.class)};
		int[] given = {0, 0, 0};
		room.withHero(hb, () -> {
			set(Blacksmith.Quest.class, null, "completed", false);
			List<Item> own = new ArrayList<>();
			for (Pickaxe p; (p = hb.belongings.getItem(Pickaxe.class)) != null; ) own.add(p.detachAll(hb.belongings.backpack));
			Stage.rewards.wayOut(hb);
			given[0] = has(hb, Pickaxe.class);
			Stage.rewards.wayOut(hb);
			given[1] = has(hb, Pickaxe.class);
			Item one = hb.belongings.getItem(Pickaxe.class).detachAll(hb.belongings.backpack);
			var heap = room.level().drop(one, hb.pos);
			Stage.rewards.wayOut(hb);
			given[2] = has(hb, Pickaxe.class);
			heap.remove(one);
			for (Item p : own) p.collect(hb.belongings.backpack);
			set(Blacksmith.Quest.class, null, "completed", true);
		});
		f.check("nobody is stuck in the mine without a pickaxe, and nobody gets a second one", given[0] == 1 && given[1] == 1 && given[2] == 0, given[0] + " " + given[1] + " " + given[2]);
		f.check("the mine is done when the last one leaves it, and everyone's gold counts for everyone", !done[0] && kept && done[1] && favor[0] == 1500 && favor[1] == 1500
				&& has(ha, DarkGold.class) == 0 && has(hb, DarkGold.class) == 0, "early " + done[0] + ", kept " + kept + ", done " + done[1] + ", favor " + favor[0] + " and " + favor[1]);
		f.check("the blacksmith takes everyone's pickaxe, and each can buy their own back", left[0] == 0 && left[1] == 0 && back[0] != null && back[1] != null && back[0] != back[1] && !free[0],
				back[0] + " " + back[1] + ", left " + left[0] + " and " + left[1]);
	}

	private void stairs() throws Exception {
		Level l = room.level();
		int w = l.width();
		LevelTransition exit = l.getTransition(LevelTransition.Type.REGULAR_EXIT);
		Rat rat = new Rat();
		int[] from = {-1};
		java.util.Arrays.fill(l.mapped, true);
		room.withHero(ha, () -> {
			ha.HP = ha.HT = 1000;
			PathFinder.buildDistanceMap(exit.cell(), l.passable);
			for (int c = 0; c < l.length(); c++) if (PathFinder.distance[c] == 3 && l.traps.get(c) == null) from[0] = c;
			ha.pos = from[0];
			for (int n : PathFinder.NEIGHBOURS8) if (l.passable[from[0] + n] && PathFinder.distance[from[0] + n] == 4) rat.pos = from[0] + n;
			rat.HP = rat.HT = 1000;
			GameScene.add(rat);
			rat.aggro(ha);
			Dungeon.observe();
		});
		wait(80);
		boolean fight = ha.visibleEnemies() > 0;
		int stood = ha.pos;
		a.send(new Messages.Act(exit.cell() % w, exit.cell() / w));
		boolean down = f.until(400, () -> a.snapshot.depth() == 2 && f.room(ha.id()) != room);
		f.check("one click takes a hero down the stairs in the middle of a fight", fight && down, "enemy in sight " + fight + ", from " + stood + ", down " + down);

		// And back up, with another enemy there.
		Room below = f.room(ha.id());
		Level d = below.level();
		LevelTransition entry = d.getTransition(LevelTransition.Type.REGULAR_ENTRANCE);
		boolean[] near = {false};
		Rat other = new Rat();
		int[] den = {-1};
		StairsCheck.calm(below);
		java.util.Arrays.fill(d.mapped, true);
		below.withHero(ha, () -> {
			PathFinder.buildDistanceMap(entry.cell(), d.passable);
			for (int c = 0; c < d.length(); c++) if (PathFinder.distance[c] == 2 && d.traps.get(c) == null && d.getTransition(c) == null) ha.pos = c;
			for (int n : PathFinder.NEIGHBOURS8) if (d.passable[ha.pos + n] && ha.pos + n != entry.cell() && PathFinder.distance[ha.pos + n] >= 2) other.pos = ha.pos + n;
			other.HP = other.HT = 1000;
			den[0] = other.pos;
			GameScene.add(other);
			other.aggro(ha);
			Dungeon.observe();
		});
		wait(80);
		near[0] = ha.visibleEnemies() > 0;
		// Not while a boss has shut the floor.
		int start = ha.pos;
		d.locked = true;
		a.send(new Messages.Act(entry.cell() % d.width(), entry.cell() / d.width()));
		boolean shut = f.until(200, () -> ha.pos == entry.cell());
		wait(60);
		shut &= f.room(ha.id()) == below;
		d.locked = false;
		below.withHero(ha, () -> {
			ha.pos = start;
			other.pos = den[0]; // it has come after them, and stands in the way
			Dungeon.observe();
		});
		wait(20);
		f.check("nobody leaves by the stairs in the middle of a boss fight", shut, "stands on them at " + ha.pos + " of " + entry.cell());
		a.send(new Messages.Act(entry.cell() % d.width(), entry.cell() / d.width()));
		boolean back = f.until(400, () -> f.room(ha.id()) == room && a.snapshot.depth() == 1);
		wait(120);
		f.check("and one takes them back up, where they stay", near[0] && back && f.room(ha.id()) == room, "enemy in sight " + near[0] + ", up " + back);

		room.withHero(ha, () -> ha.pos = hb.pos - 1); // off the stairs again

		// A friend who fell on the stairs is helped up, not walked over.
		room.withHero(hb, () -> {
			hb.pos = exit.cell();
			hb.damage(5000, new Gold());
		});
		NetCheck.Client c = f.join("cat", "ROGUE");
		Hero hc = f.hero(c);
		boolean same = f.room(hc.id()) == room;
		room.withHero(hc, () -> {
			rat.destroy();
			hc.pos = from[0];
			Dungeon.observe();
		});
		wait(20);
		c.send(new Messages.Act(exit.cell() % w, exit.cell() / w));
		boolean up = f.until(400, () -> hb.isAlive());
		f.check("a friend who lies on the stairs is helped up there", same && up && f.room(hc.id()) == room, "same floor " + same + ", up " + up + ", stayed " + (f.room(hc.id()) == room));
	}

	private void vault() throws Exception {
		for (String s : List.of("spawned", "given")) set(Imp.Quest.class, null, s, true);
		set(Imp.Quest.class, null, "oldQuest", false);
		set(Imp.Quest.class, null, "completed", false);
		Imp.Quest.rewardOptions = new ArrayList<>(List.of(new Greatsword()));
		for (Hero h : List.of(ha, hb)) {
			f.room(h.id()).withHero(h, () -> {
				EscapeCrystal crystal = new EscapeCrystal();
				crystal.storeHeroBelongings(h);
				crystal.collect();
			});
			Room was = f.room(h.id());
			was.withHero(h, () -> {
				com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.mode = com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.Mode.RETURN;
				com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.returnDepth = 18;
				com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.returnBranch = 1;
				com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.returnPos = -1;
				com.watabou.noosa.Game.switchScene(com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.class);
			});
			f.until(400, () -> f.room(h.id()) != was);
		}
		room = f.room(ha.id());
		boolean in = room == f.room(hb.id()) && room.level() instanceof com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
		boolean first = in && leave(a, ha, new PlateArmor(), true);
		boolean out = f.until(300, () -> f.room(ha.id()) != room);
		room.withHero(hb, () -> {
			Level l = room.level();
			for (int c = 0; c < l.length(); c++) if (l.distance(c, hb.pos) == 3 && l.passable[c] && !l.avoid[c] && l.getTransition(c) == null && l.traps.get(c) == null) hb.pos = c;
			Dungeon.observe();
		});
		int cell = hb.pos;
		for (int n : PathFinder.NEIGHBOURS8) if (room.level().passable[hb.pos + n] && !room.level().avoid[hb.pos + n] && room.level().heaps.get(hb.pos + n) == null && room.level().getTransition(hb.pos + n) == null) cell = hb.pos + n;
		int w = room.level().width(), to = cell;
		b.send(new Messages.Act(to % w, to / w));
		boolean walked = f.until(200, () -> hb.pos == to);
		wait(60);
		boolean stays = f.room(hb.id()) == room;
		Room vault = room;
		boolean second = stays && leave(b, hb, new Greatsword(), false);
		boolean outToo = f.until(300, () -> f.room(hb.id()) != vault);
		room = f.room(ha.id());
		boolean armor = has(ha, PlateArmor.class) == 1;
		room = f.room(hb.id());
		boolean sword = has(hb, Greatsword.class) == 2; // and the blacksmith's
		f.check("everyone brings something of their own out of the imp's vault, with all they left behind", in && first && out && armor && walked && stays && second && outToo && sword,
				"in " + in + ", first " + first + " " + out + " " + armor + ", friend stays " + walked + " " + stays + ", second " + second + " " + outToo + " " + sword);
	}

	/** Uses the crystal and takes this along. */
	private boolean leave(NetCheck.Client c, Hero h, Item prize, boolean statue) throws Exception {
		int[] id = {0};
		room.withHero(h, () -> {
			if (statue) new ImpStatue().collect();
			prize.identify(false).level(3);
			prize.collect();
			c.question = null;
			h.belongings.getItem(EscapeCrystal.class).execute(h, EscapeCrystal.AC_USE);
		});
		if (!f.until(200, () -> c.question != null)) return false;
		Messages.Question q = c.question;
		c.answer(0);
		if (!f.until(200, () -> c.question != null && c.question != q && c.question.kind() == Messages.Question.KIND_ITEM)) return false;
		Messages.Question pick = c.question;
		room.withHero(h, () -> id[0] = spdcoop.server.Carried.id(prize));
		if (!pick.usable().contains(id[0])) return false;
		c.answer(id[0]);
		if (!f.until(200, () -> c.question != null && c.question != pick)) return false;
		c.answer(0);
		return true;
	}
}
