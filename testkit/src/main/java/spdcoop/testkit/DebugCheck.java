package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.TengusMask;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.PathFinder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import spdcoop.net.Messages;
import spdcoop.server.DebugLevel;
import spdcoop.server.DebugRoom;
import spdcoop.server.Room;

/** The debug room, played over a connection with nothing but the buttons a player has. */
final class DebugCheck {
	private final FallCheck f;

	private DebugCheck(FallCheck f) { this.f = f; }

	static void run(NetCheck.Check check) {
		DebugRoom.on = true;
		try {
			FallCheck.run(check, f -> new DebugCheck(f).all());
		} finally {
			DebugRoom.on = false;
		}
	}

	private Hero hero(NetCheck.Client c) {
		Room r = f.room(c.own.id());
		if (r != null) for (Hero h : r.heroes()) if (h.id() == c.own.id()) return h;
		return null;
	}

	private Room room(NetCheck.Client c) { return f.room(c.own.id()); }

	/** Opens the menu and presses these buttons one after the other, each by how it begins. Returns the first that was not there, or "". */
	private String press(NetCheck.Client c, String... labels) throws Exception {
		c.question = null;
		c.send(new Messages.Order(Messages.Order.DEBUG, DebugRoom.MENU));
		return go(c, labels);
	}

	private String go(NetCheck.Client c, String... labels) throws Exception {
		for (String label : labels) {
			f.until(200, () -> c.question != null);
			Messages.Question q = c.question;
			if (q == null) return label + ", with no window";
			int at = -1;
			for (int i = 0; i < q.choices().size(); i++) if (q.choices().get(i).startsWith(label) && (at < 0 || q.choices().get(i).equals(label))) at = i;
			if (at < 0) return label + " in " + q.choices();
			c.question = null;
			c.send(new Messages.Choose(q.questionId(), at));
		}
		f.until(12, () -> false);
		return "";
	}

	private static List<Mob> foes(Room r) {
		List<Mob> out = new ArrayList<>();
		for (Mob m : r.level().mobs) if (m.alignment == Char.Alignment.ENEMY) out.add(m);
		return out;
	}

	private void all() throws Exception {
		NetCheck.Client a = f.join("ann", "WARRIOR");
		Hero ha = hero(a);
		Room room = room(a);
		int[] way = new int[1];
		room.withGlobals(() -> {
			PathFinder.buildDistanceMap(ha.pos, com.watabou.utils.BArray.or(room.level().passable, room.level().secret, null));
			for (int c = 0; c < room.level().length(); c++) if (room.level().heaps.get(c) != null && PathFinder.distance[c] == Integer.MAX_VALUE) way[0]++;
		});
		int lying = room.level().heaps.valueList().size();
		f.check("the debug room has every item, all within reach, and a plant of every kind", room.level() instanceof DebugLevel && lying > 200 && way[0] == 0 && room.level().plants.valueList().size() >= 11,
				lying + " heaps, " + way[0] + " out of reach, " + room.level().plants.valueList().size() + " plants");
		f.check("a hero there is level 30 with twice the health, a mask and a crown", ha.lvl == 30 && ha.HT == 330 && ha.HP == 330 && ha.belongings.getItem(TengusMask.class) != null && ha.belongings.getItem(KingsCrown.class) != null && ha.talentPointsAvailable(1) > 0,
				"level " + ha.lvl + ", " + ha.HP + " of " + ha.HT);

		String no = press(a, "Enemies", "How Many", "How Many", "Add Enemies", "Sewers", "Gnoll");
		List<Mob> three = foes(room);
		f.check("the menu puts three gnolls into the arena", no.isEmpty() && three.size() == 3, no + three.size());
		int home = ha.pos;
		Mob nearby = three.get(0);
		for (Mob m : three) m.HP = m.HT = 100_000;
		no = press(a, "Enemies", "Mode: Normal");
		room.withHero(ha, () -> {
			for (int by : PathFinder.NEIGHBOURS8) if (room.level().passable[nearby.pos + by] && Actor.findChar(nearby.pos + by) == null) ha.pos = nearby.pos + by;
			com.shatteredpixel.shatteredpixeldungeon.Dungeon.observe();
		});
		Map<Mob, Integer> before = new LinkedHashMap<>();
		for (Mob m : three) before.put(m, m.pos);
		f.until(400, () -> false);
		f.check("in the mode Attack they stay where they are and fight", no.isEmpty() && nearby.state == nearby.HUNTING && before.entrySet().stream().allMatch(e -> e.getKey().pos == e.getValue()), no + nearby.state.getClass().getSimpleName());
		no = press(a, "Enemies", "Mode: Attack");
		f.until(4, () -> false);
		ha.HP = ha.HT;
		boolean hunted = f.until(400, () -> three.stream().anyMatch(m -> m.state == m.HUNTING));
		f.check("in the mode Passive they walk about and go after nobody", no.isEmpty() && !hunted && ha.HP == ha.HT && before.entrySet().stream().anyMatch(e -> e.getKey().pos != e.getValue()), no + hunted + " " + ha.HP);
		no = press(a, "Enemies", "Mode: Passive");
		Map<Mob, Integer> stood = new LinkedHashMap<>();
		f.until(40, () -> false);
		for (Mob m : three) stood.put(m, m.pos);
		ha.HP = ha.HT;
		f.until(400, () -> false);
		room.withHero(ha, () -> ha.pos = home);
		f.check("in the mode Frozen they do nothing", no.isEmpty() && stood.entrySet().stream().allMatch(e -> e.getKey().pos == e.getValue()) && ha.HP == ha.HT, no + ha.HP);
		no = press(a, "Enemies", "Remove All");
		f.check("and they can be removed", no.isEmpty() && foes(room).isEmpty(), no + foes(room).size());

		// Every kind of enemy there is, standing still and then not.
		StringBuilder broke = new StringBuilder();
		int kinds = 0;
		for (String region : List.of("Sewers", "Prison", "Caves", "City", "Halls", "Special")) {
			press(a, "Enemies", "Add Enemies", region);
			f.until(100, () -> a.question != null);
			List<String> names = new ArrayList<>(a.question.choices());
			names.remove("Back");
			for (String n : names) {
				int was = foes(room).size() + all(room); 
				no = press(a, "Enemies", "Add Enemies", region, n);
				if (!no.isEmpty() || foes(room).size() + all(room) <= was) broke.append(n).append(no).append("; ");
				kinds++;
			}
		}
		int failed = f.failures();
		press(a, "Cheats", "Cannot Fall");
		f.until(200, () -> false);
		press(a, "Enemies", "Mode: Frozen");
		List<String> none = new ArrayList<>();
		for (Mob m : room.level().mobs) if (m.HP <= 0 || m.HT <= 0) none.add(m.name());
		f.until(1200, () -> false);
		press(a, "Enemies", "Mode: Normal");
		f.until(400, () -> false);
		press(a, "Enemies", "Mode: Attack");
		f.until(400, () -> false);
		press(a, "Enemies", "Mode: Passive");
		press(a, "Enemies", "Mode: Frozen");
		f.check("every enemy of the menu can be put there", broke.isEmpty() && none.isEmpty() && kinds > 45 && f.failures() == failed && !a.conn.closed(), kinds + ", but " + broke + none + f.failures());
		no = press(a, "Enemies", "Remove All");
		press(a, "Cheats", "Cannot Fall");

		no = press(a, "My Hero", "Subclass", "Gladiator") + press(a, "My Hero", "Armor Ability", "Endure") + press(a, "My Hero", "Max All");
		int points = 0, most = 0;
		for (LinkedHashMap<Talent, Integer> tier : ha.talents) for (Talent t : tier.keySet()) {
			points += tier.get(t);
			most += t.maxPoints();
		}
		f.check("subclass, ability and all talents can be set from the menu", no.isEmpty() && ha.subClass == HeroSubClass.GLADIATOR && ha.armorAbility != null && points == most && most > 40, no + ha.subClass + " " + points + " of " + most);

		no = press(a, "Items", "Wands", "Wand of Frost") + press(a, "Items", "Enchant Weapon", "Blazing") + press(a, "Effects", "Poison");
		f.check("items, enchantments and effects come from the menu", no.isEmpty() && ha.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost.class) != null
				&& ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon) ha.belongings.weapon).enchantment != null && ha.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison.class) != null, no);

		no = "";
		for (Class<?> kind : com.shatteredpixel.shatteredpixeldungeon.journal.Catalog.ARTIFACTS.items()) {
			Artifact it = (Artifact) com.watabou.utils.Reflection.newInstance(kind);
			it.identify();
			room.withHero(ha, () -> it.collect(ha.belongings.backpack));
			f.until(4, () -> false);
			int full = charge(it, null);
			if (full == 0) continue; // the chalice has none
			charge(it, 0);
			f.until(4, () -> false);
			if (charge(it, null) != full) no += kind.getSimpleName() + " " + charge(it, null) + " of " + full + "; ";
			room.withHero(ha, () -> it.detachAll(ha.belongings.backpack));
		}
		f.check("every artifact is full again at once", no.isEmpty(), no);

		// By its own button, as a player does it.
		ClassArmor armor = (ClassArmor) ha.belongings.armor;
		float[] left = new float[1];
		room.withHero(ha, () -> {
			armor.execute(ha, "ABILITY");
			left[0] = armor.charge;
		});
		f.until(4, () -> false);
		boolean worn = left[0] < 100 && armor.charge == 100;
		no = press(a, "Change Character", "Duelist");
		f.until(400, () -> hero(a) != null && hero(a).heroClass == HeroClass.DUELIST);
		Hero duelist = hero(a);
		MeleeWeapon.Charger blade = duelist.buff(MeleeWeapon.Charger.class);
		if (blade != null) blade.charges = 0;
		no += press(a, "My Hero", "Subclass", "Monk");
		MonkEnergy monk = duelist.buff(MonkEnergy.class);
		if (monk != null) monk.energy = 1;
		f.until(4, () -> false);
		f.check("hero armor, a duelist's weapon and a monk's energy are full again at once", no.isEmpty() && worn && blade != null && blade.charges == blade.chargeCap() && monk != null && monk.energy == monk.energyCap(),
				no + "armor " + left[0] + " then " + armor.charge + ", blade " + (blade == null ? "none" : blade.charges) + ", monk " + (monk == null ? "none" : monk.energy));
		no = press(a, "Enemies", "Remove All") + press(a, "Enemies", "Add Enemies", "Sewers", "Gnoll");
		f.until(100, () -> false);
		int gnolls = foes(room).size();
		Mob foe = foes(room).get(0);
		foe.HP = foe.HT = 100_000;
		room.withHero(duelist, () -> {
			for (int next : PathFinder.NEIGHBOURS8) if (room.level().passable[foe.pos + next] && Actor.findChar(foe.pos + next) == null) duelist.pos = foe.pos + next;
			com.shatteredpixel.shatteredpixeldungeon.Dungeon.observe();
			DuelCheck.activate(duelist, foe.pos);
		});
		boolean went = f.until(40, () -> room(a) != room);
		f.until(150, () -> false);
		int during = foes(room).size(), taken = foes(room(a)).size();
		boolean back = f.until(1200, () -> room(a) == room);
		f.until(60, () -> false);
		f.check("a duel in the debug room leaves the others there, and nobody comes in the enemy's place", no.isEmpty() && went && back && gnolls > 1 && during == gnolls - 1 && taken == 1 && foes(room).size() == gnolls,
				no + went + " " + back + " " + gnolls + ", then " + during + " and " + taken + ", then " + foes(room).size());
		press(a, "Enemies", "Remove All");
		no = press(a, "Change Character", "Warrior");
		f.until(400, () -> hero(a) != null && hero(a).heroClass == HeroClass.WARRIOR);
		Hero hw = hero(a);
		press(a, "My Hero", "Subclass", "Gladiator");

		CloakOfShadows cloak = new CloakOfShadows();
		cloak.identify();
		room.withHero(hw, () -> {
			hw.belongings.artifact = cloak;
			cloak.activate(hw);
			cloak.execute(hw, CloakOfShadows.AC_STEALTH);
		});
		boolean hid = f.until(200, () -> hw.invisible > 0);
		boolean ended = f.until(6000, () -> hw.invisible == 0);
		f.until(4, () -> false);
		f.check("a cloak still runs out, and is full after that", hid && ended && charge(cloak, null) >= 3, hid + " " + ended + " " + charge(cloak, null));

		NetCheck.Client b = f.join("bob", "MAGE");
		f.check("a friend can join at any time, as strong", hero(b) != null && room(b) == room && hero(b).lvl == 30 && hero(b).HT == 330, "");

		// The room is made anew around both of them.
		int door = -1;
		for (int c = 0; c < room.level().length(); c++) if (room.level().map[c] == Terrain.HIGH_GRASS) door = c;
		int grass = door;
		room.withGlobals(() -> com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(grass, Terrain.EMBERS));
		a.send(new Messages.Order(Messages.Order.DEBUG, DebugRoom.RESET));
		boolean anew = f.until(400, () -> room(a) != null && room(a) != room && room(b) == room(a));
		f.until(80, () -> false);
		f.check("a reset makes the room new and keeps the heroes", anew && room(a).level().map[grass] == Terrain.HIGH_GRASS && hero(a) == hw && hw.subClass == HeroSubClass.GLADIATOR && room(a).level().heaps.valueList().size() >= lying && !a.conn.closed() && !b.conn.closed(), "");

		// Falling, and back as somebody else.
		Room now = room(a);
		now.withHero(hw, () -> hw.damage(100_000, new Goo()));
		boolean asked = f.until(200, () -> a.question != null && a.question.prompt().startsWith("You Have Fallen"));
		no = asked ? go(a, "As Cleric") : "not asked";
		boolean other = f.until(400, () -> hero(a) != null && hero(a) != hw && hero(a).heroClass == HeroClass.CLERIC);
		f.check("whoever falls can come back as another character with everything", no.isEmpty() && other && hero(a).lvl == 30 && hero(a).HP == 330 && room(a) == now, no);
		Hero again = hero(a);
		now.withHero(again, () -> again.damage(100_000, new Goo()));
		f.until(200, () -> a.question != null && a.question.prompt().startsWith("You Have Fallen"));
		no = go(a, "Respawn");
		f.check("or as the same one", no.isEmpty() && f.until(400, () -> hero(a) != null && hero(a) != again && hero(a).heroClass == HeroClass.CLERIC), no);

		// A boss on its own floor, and back again.
		for (String floor : List.of("5: Goo", "10: Tengu", "15: DM", "20: Dwarf", "25: Yog", "Floor 2")) {
			no = press(a, "Go to a Floor", floor);
			int depth = floor.equals("Floor 2") ? 2 : Integer.parseInt(floor.substring(0, floor.indexOf(':')));
			boolean there = f.until(800, () -> room(a) != null && room(a).depth() == depth);
			f.until(40, () -> false);
			if (!no.isEmpty() || !there) f.check("the menu leads to " + floor, false, no);
		}
		no = press(b, "Go to a Floor", "Bring");
		f.check("the menu leads to the bosses' floors, and brings everyone together again", no.isEmpty() && f.until(800, () -> room(a) != null && room(a) == room(b)) && room(a).depth() == 1, no);
		f.check("nothing went wrong on the way", f.failures() == failed && !a.conn.closed() && !b.conn.closed(), f.failures() + " errors");
	}

	/** What an artifact holds, after setting it if there is something to set. */
	private static int charge(Artifact a, Integer to) {
		try {
			java.lang.reflect.Field field = Artifact.class.getDeclaredField("charge");
			field.setAccessible(true);
			if (to != null) field.set(a, to);
			return (Integer) field.get(a);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Mimics look like chests, and are nobody's enemy yet. */
	private static int all(Room r) {
		int n = 0;
		for (Mob m : r.level().mobs) if (m.alignment != Char.Alignment.ENEMY) n++;
		return n;
	}
}
