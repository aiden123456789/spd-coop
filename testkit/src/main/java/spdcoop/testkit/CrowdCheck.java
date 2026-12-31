package spdcoop.testkit;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.watabou.utils.Reflection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeSet;
import spdcoop.api.SpellSlot;
import spdcoop.net.Messages;
import spdcoop.realtime.RtActor;
import spdcoop.realtime.RtMob;
import spdcoop.server.Carried;
import spdcoop.server.DebugRoom;
import spdcoop.server.Room;

/** Every class with every subclass and hero ability, in a crowd and with a friend beside them, using everything at random. Nobody may get stuck over it, and no rule may break. */
final class CrowdCheck {
	private static final String[][] CROWD = {{"Sewers", "Gnoll"}, {"Prison", "Skel"}, {"Caves", "Crazed"}, {"City", "Golem"}, {"Halls", "Rip"}};
	private static final Map<HeroClass, String> NAMES = Map.of(HeroClass.WARRIOR, "Warrior", HeroClass.MAGE, "Mage", HeroClass.ROGUE, "Rogue",
			HeroClass.HUNTRESS, "Huntress", HeroClass.DUELIST, "Duelist", HeroClass.CLERIC, "Cleric");

	private final FallCheck f;
	private final Random dice = new Random(Long.getLong("spdcoop.seed", System.nanoTime()));
	private final TreeSet<String> stuck = new TreeSet<>();
	private final Map<Object, float[]> since = new HashMap<>();
	private NetCheck.Client ann, bob;
	private String doing = "";
	private int used;

	private CrowdCheck(FallCheck f) { this.f = f; }

	static void run(NetCheck.Check check) {
		DebugRoom.on = true;
		try {
			FallCheck.run(check, f -> new CrowdCheck(f).all());
		} finally {
			DebugRoom.on = false;
		}
	}

	private void all() throws Exception {
		ann = f.join("ann", "WARRIOR");
		bob = f.join("bob", "WARRIOR");
		menu(ann, "Cheats", "Cannot Fall");
		for (HeroClass c : HeroClass.values()) {
			Hero was = hero(ann);
			if (was.heroClass != c) {
				menu(ann, "Change Character", NAMES.get(c));
				f.until(400, () -> hero(ann) != null && hero(ann) != was);
			}
			HeroSubClass[] subs = c.subClasses();
			ArmorAbility[] all = c.armorAbilities();
			for (int i = 0; i < all.length; i++) {
				Hero h = hero(ann);
				doing = c + " " + subs[i % subs.length] + " " + all[i].getClass().getSimpleName();
				int broke = f.failures(), before = used;
				menu(ann, "My Hero", "Subclass", com.shatteredpixel.shatteredpixeldungeon.messages.Messages.titleCase(subs[i % subs.length].title()));
				menu(ann, "My Hero", "Armor Ability", com.shatteredpixel.shatteredpixeldungeon.messages.Messages.titleCase(all[i].name()));
				menu(ann, "My Hero", "Max All");
				crowd();
				for (int n = 0; n < 160 && hero(ann) != null && hero(bob) != null; n++) {
					if (n % 20 == 0) f.until(80, () -> false); // long enough that the players say they are still there
					step();
				}
				if (f.failures() > broke) stuck.add(doing + " broke " + (f.failures() - broke) + " rules");
				if (used == before) stuck.add(doing + " did nothing");
				if (ann.conn.closed() || bob.conn.closed()) {
					stuck.add(doing + " ended the connection");
					break;
				}
			}
		}
		f.check("every class can use all it has in a crowd, and nobody gets stuck", stuck.isEmpty(), used + " uses. " + String.join("; ", stuck));
	}

	/** Their hero, who is another one after they have changed character. */
	private Hero hero(NetCheck.Client c) {
		Room r = c.own == null ? null : f.room(c.own.id());
		if (r != null) for (Hero h : r.heroes()) if (h.id() == c.own.id()) return h;
		return null;
	}

	/** Presses these buttons of the debug menu one after the other. */
	private void menu(NetCheck.Client c, String... labels) throws Exception {
		quiet(c);
		c.question = null;
		c.send(new Messages.Order(Messages.Order.DEBUG, DebugRoom.MENU));
		for (String label : labels) {
			f.until(200, () -> c.question != null);
			Messages.Question q = c.question;
			if (q == null) return;
			for (int i = 0; i < q.choices().size(); i++) {
				if (!q.choices().get(i).startsWith(label)) continue;
				c.question = null;
				c.send(new Messages.Choose(q.questionId(), i));
				break;
			}
		}
		f.until(12, () -> false);
		quiet(c); // or the hero would go on with that menu
	}

	/** Closes whatever is open. */
	private void quiet(NetCheck.Client c) throws Exception {
		for (int i = 0; i < 6 && c.question != null; i++) {
			Messages.Question q = c.question;
			c.question = null;
			c.send(new Messages.Choose(q.questionId(), -1));
			f.until(6, () -> false);
		}
	}

	private void crowd() throws Exception {
		Room room = f.room(hero(ann).id());
		int[] n = {0};
		room.withGlobals(() -> { for (Mob m : room.level().mobs) if (m.alignment == Char.Alignment.ENEMY) n[0]++; });
		if (n[0] < 12) for (String[] kind : CROWD) menu(ann, "Enemies", "Add Enemies", kind[0], kind[1]);
		since.clear();
	}

	private void step() throws Exception {
		Hero h = hero(ann);
		Room room = f.room(h.id());
		if (ann.question != null) answer(room, h);
		else switch (dice.nextInt(8)) {
			case 0 -> use(room, h, h.belongings.armor instanceof ClassArmor a ? a : null, "ABILITY");
			case 1 -> {
				for (Buff b : new ArrayList<>(h.buffs())) if (b instanceof ActionIndicator.Action && !(b instanceof HolyTome.TomeRecharge)) { // that one has no button without a quick spell
					ann.send(new Messages.Order(Messages.Order.ABILITY, b.getClass().getName()));
					used++;
					break;
				}
			}
			case 2 -> gear(room, h);
			case 3 -> ann.send(new Messages.Move(dice.nextInt(3) - 1, dice.nextInt(3) - 1));
			case 4, 5 -> strike(ann, room, h);
			case 6 -> strike(bob, f.room(hero(bob).id()), hero(bob));
			default -> { }
		}
		f.until(12, () -> false);
		watch();
	}

	private void use(Room room, Hero h, Item i, String action) throws Exception {
		if (i == null) return;
		int[] id = {0};
		room.withHero(h, () -> id[0] = i.actions(h).contains(action) ? Carried.id(i) : 0);
		if (id[0] == 0) return;
		ann.send(new Messages.UseItem(id[0], action, 0));
		used++;
	}

	/** What the class itself has: a weapon with an ability, a spell, or any artifact or staff. */
	private void gear(Room room, Hero h) throws Exception {
		if (h.heroClass == HeroClass.DUELIST) {
			if (dice.nextInt(4) == 0) {
				List<Class<?>> all = new ArrayList<>(Catalog.MELEE_WEAPONS.items());
				all.remove(MagesStaff.class);
				MeleeWeapon w = (MeleeWeapon) Reflection.newInstance(all.get(dice.nextInt(all.size())));
				h.STR = 30;
				room.withHero(h, () -> {
					h.belongings.weapon = w;
					w.identify();
					w.activate(h);
				});
			}
			use(room, h, h.belongings.weapon, "ABILITY");
		} else if (h.heroClass == HeroClass.CLERIC) {
			HolyTome tome = h.belongings.getItem(HolyTome.class);
			List<ClericSpell> spells = new ArrayList<>();
			room.withHero(h, () -> { for (int tier = 1; tier <= 4; tier++) spells.addAll(ClericSpell.getSpellList(h, tier)); });
			if (tome == null || spells.isEmpty()) return;
			ann.send(new Messages.UseItem(Carried.id(tome), SpellSlot.ACTION + spells.get(dice.nextInt(spells.size())).getClass().getSimpleName(), 0));
			used++;
		} else {
			if (h.subClass == HeroSubClass.GLADIATOR && h.buff(Combo.class) != null) {
				ann.send(new Messages.Order(Messages.Order.ABILITY, Messages.Order.COMBO + Combo.ComboMove.values()[dice.nextInt(5)].name()));
				used++;
				return;
			}
			for (Item i : h.belongings) if (i != null && i.defaultAction() != null && (i == h.belongings.weapon || i == h.belongings.artifact)) {
				use(room, h, i, i.defaultAction());
				return;
			}
		}
	}

	private void strike(NetCheck.Client c, Room room, Hero h) throws Exception {
		for (Mob m : new ArrayList<>(room.level().mobs)) {
			if (m.alignment != Char.Alignment.ENEMY || !room.level().adjacent(m.pos, h.pos)) continue;
			c.send(new Messages.Act(m.pos % room.level().width(), m.pos / room.level().width()));
			return;
		}
	}

	private void answer(Room room, Hero h) throws Exception {
		Messages.Question q = ann.question;
		ann.question = null;
		int pick = -1;
		if (q.kind() == Messages.Question.KIND_CELL) {
			List<Integer> cells = new ArrayList<>();
			room.withHero(h, () -> {
				for (int c = 0; c < room.level().length(); c++) {
					if (!room.level().heroFOV[c] || !room.level().passable[c] || room.level().distance(c, h.pos) > 5) continue;
					cells.add(c);
					if (Actor.findChar(c) != null) for (int i = 0; i < 12; i++) cells.add(c);
				}
			});
			if (!cells.isEmpty() && dice.nextInt(8) > 0) pick = cells.get(dice.nextInt(cells.size()));
		} else if (dice.nextInt(6) > 0) {
			List<Integer> can = q.usable();
			if (!can.isEmpty()) pick = can.get(dice.nextInt(can.size()));
		}
		ann.send(new Messages.Choose(q.questionId(), pick));
	}

	/** Seconds of the floor's clock. */
	private static final float LONG = 8;

	private void watch() {
		Hero h = hero(ann);
		if (h == null) return;
		Room room = f.room(h.id());
		float now = room.clock();
		room.withHero(h, () -> {
			for (Actor a : new ArrayList<>(Actor.all())) if (!Float.isFinite(a.cooldown()) || a.cooldown() > 500 && a instanceof Char) stuck.add(doing + ": " + a.getClass().getSimpleName() + " waits for ever");
			for (Mob m : room.level().mobs) {
				float g = ((RtMob) m).spdcoop$gate().readyAt();
				boolean could = m.alignment == Char.Alignment.ENEMY && m.isAlive() && m.state == m.HUNTING && Dungeon.level.adjacent(m.pos, h.pos) && h.invisible <= 0 && m.paralysed <= 0 && h.paralysed <= 0 && h.isAlive() && m.isTargeting(h);
				float[] was = since.get(m);
				if (!could || was == null || was[0] != g || was[1] > now) since.put(m, new float[] {g, now});
				else if (now - was[1] > LONG) stuck.add(doing + ": " + m.getClass().getSimpleName() + " does not strike");
			}
			boolean idle = h.ready || h.paralysed > 0 || !h.isAlive();
			float[] was = since.get(h);
			float turn = ((RtActor) h).spdcoop$rtTime();
			if (idle || was == null || was[1] > now || was[0] != turn) since.put(h, new float[] {turn, now});
			else if (now - was[1] > LONG) stuck.add(doing + ": the hero cannot act");
			int hidden = h.buffs(Invisibility.class).size();
			if (h.invisible > hidden + 1) stuck.add(doing + ": invisible for ever, " + h.invisible + " for " + hidden);
		});
	}
}
