package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Wandmaker;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CorpseDust;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Embers;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.ImpStatue;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Rotberry;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSadGhost;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndWandmaker;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import spdcoop.realtime.QuestLog;
import spdcoop.realtime.RtHero;
import spdcoop.server.headless.Stage;

/**
 * A quest is done once, by whoever does it, and then every hero of the run chooses a reward of their own. What the
 * Wandmaker asks for is an exception if it is good for something else as well: embers and the Rotberry seed. Everyone
 * is left one of those, and hands it in for a wand or keeps it. Corpse dust counts for all.
 *
 * <p> * Two may choose the same thing: each gets one. The Wandmaker and the Ghost stay until everyone here has
 * chosen, the blacksmith keeps an account of his favour for each hero, and the Imp's vault stays open to
 * those who have not brought anything out of it.
 *
 * <p>Who has had what belongs to the run, like the quests themselves, and is saved and forgotten with them.
 */
public class QuestRewards implements QuestLog.Party {
	private static final String NODE = "spdcoop_rewards", PAID = "paid", WANDS = "wands", GHOST = "ghost", VAULT = "vault", STATUE = "statue", BASE = "smith", SMITHS = "smiths", HANDED = "handed";

	/** The ids of the heroes who have had their reward. */
	private static final Set<Integer> wands = new HashSet<>(), ghost = new HashSet<>(), vault = new HashSet<>();
	/** Those who were left embers or a seed of their own to bring to the Wandmaker. */
	private static final Set<Integer> handed = new HashSet<>();
	/** Somebody has brought the Wandmaker what he wanted, and it counts for all; somebody has brought the Imp's statue out. */
	private static boolean paid, statue;
	/** What the blacksmith owes each hero to begin with, once his quest is done, and what he still owes those who have been to him. */
	private static Account base;
	private static final Map<Integer, Account> accounts = new HashMap<>();
	/** Whose account the blacksmith goes by right now. */
	private Hero customer;

	private final Lobby lobby;
	private final BiConsumer<Hero, String> tell;

	/** {@code tell} says something to the player of one hero, on whichever floor. */
	QuestRewards(Lobby lobby, BiConsumer<Hero, String> tell) {
		this.lobby = lobby;
		this.tell = tell;
	}

	/** The heroes of the run, on whichever floor. */
	@Override public List<Hero> heroes() {
		List<Hero> all = new ArrayList<>();
		for (Lobby.Slot slot : lobby.slots()) all.addAll(slot.heroes());
		return all;
	}

	/** How many heroes the run has. */
	public int party() { return heroes().size(); }

	// ---- the Wandmaker and the Ghost

	/** Whether what the Wandmaker asks for is good for something else as well, so that everyone may do with theirs as they please. */
	private static boolean useful(Item i) { return i instanceof Embers || i instanceof Rotberry.Seed; }

	/** These heroes are each left one of these. */
	public static void handed(Item i, List<Hero> to) { if (useful(i)) for (Hero h : to) handed.add(h.id()); }

	/** Who came to the run after the others were left theirs has nothing to bring, and gets a wand all the same. */
	@Override public boolean excused(Hero h) { return !handed.isEmpty() && !handed.contains(h.id()); }

	/** Whether this takes the place of what the Wandmaker would say: this hero has chosen, or has nothing to bring any more. */
	public boolean wandmaker(Hero h) {
		if (wands.contains(h.id())) had(h);
		else if (!paid && !excused(h)) return false;
		else GameScene.show(new RewardChoice("Your party has already brought me what I needed. Choose a wand, as thanks.",
				List.of(Wandmaker.Quest.wand1, Wandmaker.Quest.wand2), i -> serve(h, i)));
		return true;
	}

	/** Whether the Ghost has nothing more for this hero. */
	public boolean ghost(Hero h) {
		if (!ghost.contains(h.id())) return false;
		had(h);
		return true;
	}

	private void had(Hero h) { tell.accept(h, GLog.WARNING + "You have your reward. The others can still choose theirs."); }

	/** Gives the hero who chose it one of what the Wandmaker or the Ghost has on offer. Anything else comes from an old window, and nothing happens. */
	public void serve(Hero h, Item reward) {
		if (h == null || reward == null) return;
		boolean wand = reward == Wandmaker.Quest.wand1 || reward == Wandmaker.Quest.wand2;
		if (!wand && reward != Ghost.Quest.weapon && reward != Ghost.Quest.armor) return;
		Set<Integer> had = wand ? wands : ghost;
		if (had.contains(h.id())) return;
		if (wand) {
			Item quest = questItem(h);
			boolean free = paid || excused(h);
			if (quest == null && !free) return;
			if (!free) {
				quest.detach(h.belongings.backpack);
				if (!useful(quest) || handed.isEmpty()) paid = true; // older runs had one seed for all
			}
		}
		had.add(h.id());
		Item own = reward.duplicate();
		if (own instanceof Weapon w && Ghost.Quest.enchant != null) w.enchant(Ghost.Quest.enchant);
		else if (own instanceof Armor a && Ghost.Quest.glyph != null) a.inscribe(Ghost.Quest.glyph);
		own.identify(false);
		if (own.doPickUp(h)) GLog.i(Messages.capitalize(Messages.get(h, "you_now_have", own.name())));
		else Dungeon.level.drop(own, h.pos).sprite.drop();
		if (wand) wandsLeft(h);
		else ghostLeft();
	}

	/** Reminds everyone who has not chosen yet. False if there is nobody. */
	private boolean waiting(Set<Integer> had, String who) {
		boolean any = false;
		for (Hero x : heroes()) {
			if (had.contains(x.id())) continue;
			any = true;
			tell.accept(x, GLog.POSITIVE + who + " has a reward for you too. Go and choose one on floor " + Dungeon.depth + ".");
		}
		return any;
	}

	private void wandsLeft(Hero last) {
		if (paid ? waiting(wands, "The Wandmaker") : !heroes().stream().allMatch(h -> wands.contains(h.id()))) return;
		Wandmaker npc = here(Wandmaker.class);
		if (npc != null) {
			npc.yell(Messages.get(WndWandmaker.class, "farewell", Messages.titleCase(last.name())));
			npc.destroy();
			npc.sprite.die();
		}
		Wandmaker.Quest.complete();
	}

	private void ghostLeft() {
		if (waiting(ghost, "The sad ghost")) return;
		Ghost npc = here(Ghost.class);
		if (npc != null) {
			npc.yell(Messages.get(WndSadGhost.class, "farewell"));
			npc.die(null);
		}
		Ghost.Quest.complete();
	}

	/** The offering the hero carries, whichever of the three the quest takes. */
	private static Item questItem(Hero h) {
		Item quest = h.belongings.getItem(CorpseDust.class);
		if (quest == null) quest = h.belongings.getItem(Embers.class);
		return quest != null ? quest : h.belongings.getItem(Rotberry.Seed.class);
	}

	private static <T> T here(Class<T> npc) {
		for (var m : Dungeon.level.mobs) if (npc.isInstance(m)) return npc.cast(m);
		return null;
	}

	// ---- the blacksmith

	/** What he owes one hero: the points, how often each service was bought, and the things to choose from. */
	private static final class Account {
		int favor, reforges, hardens, upgrades, smiths;
		ArrayList<Item> rewards;
		/** The pickaxe this hero gave back. */
		Item pickaxe;
		boolean free;
		Weapon.Enchantment enchant;
		Armor.Glyph glyph;

		/** What the game's own fields say now. */
		static Account current() {
			Account a = new Account();
			a.favor = Blacksmith.Quest.favor;
			a.reforges = Blacksmith.Quest.reforges;
			a.hardens = Blacksmith.Quest.hardens;
			a.upgrades = Blacksmith.Quest.upgrades;
			a.smiths = Blacksmith.Quest.smiths;
			a.rewards = Blacksmith.Quest.smithRewards;
			a.pickaxe = Blacksmith.Quest.pickaxe;
			a.free = Blacksmith.Quest.freePickaxe;
			a.enchant = Blacksmith.Quest.smithEnchant;
			a.glyph = Blacksmith.Quest.smithGlyph;
			return a;
		}

		void use() {
			Blacksmith.Quest.favor = favor;
			Blacksmith.Quest.reforges = reforges;
			Blacksmith.Quest.hardens = hardens;
			Blacksmith.Quest.upgrades = upgrades;
			Blacksmith.Quest.smiths = smiths;
			Blacksmith.Quest.smithRewards = rewards;
			Blacksmith.Quest.pickaxe = pickaxe;
			Blacksmith.Quest.freePickaxe = free;
			Blacksmith.Quest.smithEnchant = enchant;
			Blacksmith.Quest.smithGlyph = glyph;
		}

		/** The same, with things of its own. */
		Account copy() { return read(write()); }

		Bundle write() {
			Bundle b = new Bundle();
			b.put("counts", new int[] {favor, reforges, hardens, upgrades, smiths});
			if (rewards != null) b.put("rewards", rewards);
			if (pickaxe != null) b.put("pickaxe", pickaxe);
			b.put("free", free);
			if (enchant != null) b.put("enchant", enchant);
			if (glyph != null) b.put("glyph", glyph);
			return b;
		}

		static Account read(Bundle b) {
			Account a = new Account();
			int[] n = b.getIntArray("counts");
			a.favor = n[0];
			a.reforges = n[1];
			a.hardens = n[2];
			a.upgrades = n[3];
			a.smiths = n[4];
			if (b.contains("rewards")) {
				a.rewards = new ArrayList<>();
				for (Bundlable i : b.getCollection("rewards")) a.rewards.add((Item) i);
			}
			if (b.contains("pickaxe")) a.pickaxe = (Item) b.get("pickaxe");
			a.free = b.getBoolean("free");
			if (b.contains("enchant")) a.enchant = (Weapon.Enchantment) b.get("enchant");
			if (b.contains("glyph")) a.glyph = (Armor.Glyph) b.get("glyph");
			return a;
		}

		boolean open() { return favor > 0 || rewards != null && smiths > 0 || pickaxe != null && free; }
	}

	/** Runs this with the blacksmith going by the account of this hero. */
	public void smith(Hero h, Runnable what) {
		if (!enter(h)) {
			boolean asked = Blacksmith.Quest.given();
			what.run();
			if (!asked && Blacksmith.Quest.given()) pickaxes(h);
			return;
		}
		try {
			what.run();
		} finally {
			leave();
		}
	}

	/** He has just handed one pickaxe to the hero who asked. The others find theirs there. */
	private void pickaxes(Hero h) {
		for (int i = party() - 1; i > 0; i--) Dungeon.level.drop(new Pickaxe().identify(false), h.pos).sprite.drop();
	}

	/** This hero gets what he owes now, with the pickaxe they gave back, and everybody else as much. */
	private static void openAccounts(Hero h) {
		base = Account.current().copy();
		base.pickaxe = null;
		accounts.put(h.id(), Account.current());
	}

	/** With this much favour the game gives the pickaxe back for nothing. */
	private static final int FREE = 2500;

	/** How much of the dark gold is this hero's own, while the quest ends. */
	private int ownGold;

	/**
	 * This hero leaves the mine. False if somebody else is still down there: then the quest goes on, and the
	 * way down stays open. The last one out ends it, for everyone.
	 */
	public boolean leavesMine(Hero h) {
		// Who lies there or is away cannot come along, and can still go up once it is done.
		if (Stage.party != null) for (Hero x : Stage.party.get()) if (x != h && x.isAlive() && !((RtHero) x).spdcoop$afk()) {
			tell.accept(h, GLog.WARNING + "The others are still in the mine. The quest is done when the last of you comes out.");
			return false;
		}
		ownGold = gold(h);
		return true;
	}

	/** Nobody gets out of the mine without a pickaxe, so whoever has none, and sees none lying about, is given one. */
	public void wayOut(Hero h) {
		if (party() < 2 || Blacksmith.Quest.completed() || h.belongings.getItem(Pickaxe.class) != null) return;
		for (Heap heap : Dungeon.level.heaps.valueList()) for (Item i : heap.items) if (i instanceof Pickaxe) return;
		Item pickaxe = new Pickaxe().identify(false);
		if (!pickaxe.collect(h.belongings.backpack)) Dungeon.level.drop(pickaxe, h.pos).sprite.drop();
	}

	private static int gold(Hero h) {
		DarkGold g = h.belongings.getItem(DarkGold.class);
		return g == null ? 0 : g.quantity();
	}

	/** The quest is done, paid for what this hero carried. The others' gold counts too, up to as much as he ever pays. He wants every pickaxe back, and each hero can buy their own, at the game's price. */
	public void mined(Hero h) {
		int all = ownGold;
		for (Hero x : heroes()) {
			if (x == h) continue;
			all += gold(x);
			for (DarkGold g; (g = x.belongings.getItem(DarkGold.class)) != null; ) g.detachAll(x.belongings.backpack);
		}
		int more = Math.min(2000, all * 50) - Math.min(2000, ownGold * 50);
		Blacksmith.Quest.favor += more;
		Statistics.questScores[2] += more;
		if (Blacksmith.Quest.favor >= FREE) Blacksmith.Quest.freePickaxe = true;
		takePickaxe(h); // the game has taken one, and somebody may carry a friend's as well
		openAccounts(h);
		for (Hero x : heroes()) {
			if (x == h) continue;
			Account a = base.copy();
			a.pickaxe = takePickaxe(x);
			accounts.put(x.id(), a);
			if (a.pickaxe != null) tell.accept(x, "The blacksmith has taken his pickaxe back.");
		}
	}

	/** Takes all of this hero's pickaxes, also one in hand, wherever they are. Returns the best, or null. */
	private static Item takePickaxe(Hero h) {
		Pickaxe best = null;
		List<Item> all = new ArrayList<>(h.belongings.backpack.items);
		all.add(h.belongings.weapon);
		all.add(h.belongings.secondWep);
		for (Item i : all) {
			if (!(i instanceof Pickaxe p)) continue;
			if (h.belongings.weapon == p) h.belongings.weapon = null;
			else if (h.belongings.secondWep == p) h.belongings.secondWep = null;
			else p.detachAll(h.belongings.backpack);
			Room.purse(h).slots.clearItem(p);
			if (best == null || p.trueLevel() > best.trueLevel()) best = p;
		}
		return best;
	}

	/** From now on he goes by this hero's account, until {@link #leave}. False if he does so already, or has nothing to give yet. */
	public boolean enter(Hero h) {
		if (h == null || customer != null || !Blacksmith.Quest.completed()) return false;
		if (base == null) openAccounts(h); // a run from before he kept them
		customer = h;
		accounts.computeIfAbsent(h.id(), id -> base.copy()).use();
		return true;
	}

	public void leave() {
		if (customer == null) return;
		accounts.put(customer.id(), Account.current());
		customer = null;
		// Between two visits he is as the rules around him see him: done only once nobody has anything left.
		Account most = null;
		for (Hero x : heroes()) {
			Account a = accounts.getOrDefault(x.id(), base);
			if (most == null || a.open() && a.favor > most.favor || a.open() && !most.open()) most = a;
		}
		if (most != null) (most == base ? base.copy() : most).use();
	}

	// ---- the Imp's vault

	/** Whether this hero has been through the vault and brought out what they wanted. */
	public static boolean vaultDone(Hero h) { return vault.contains(h.id()); }

	/** This hero leaves the vault for good. */
	public void leavesVault(Hero h) {
		statue |= h.belongings.getItem(ImpStatue.class) != null;
		vault.add(h.id());
		waiting(vault, "The ambitious imp");
	}

	/** Whether anybody still has to go there. */
	public boolean vaultOpen() {
		for (Hero h : heroes()) if (!vaultDone(h)) return true;
		return false;
	}

	/** There is one statue, and whoever finds it finds it for everyone. */
	public static boolean statueFound() {
		if (statue) return true;
		if (Stage.party != null) for (Hero h : Stage.party.get()) if (h.belongings.getItem(ImpStatue.class) != null) return true;
		return false;
	}

	// ---- for the quest log

	@Override public boolean had(QuestLog.Kind quest, Hero h) {
		return switch (quest) {
			case GHOST -> ghost.contains(h.id()) || Ghost.Quest.completed();
			case WANDMAKER -> wands.contains(h.id()) || Wandmaker.Quest.wand1 == null;
			case SMITH -> {
				Account a = accounts.get(h.id());
				yield Blacksmith.Quest.completed() && base != null && a != null && (a.favor < base.favor || !a.open());
			}
			case IMP -> vaultDone(h);
		};
	}

	@Override public boolean paid() { return paid; }
	@Override public boolean statue() { return statueFound(); }

	// ---- with the run

	public static void forget() {
		wands.clear();
		ghost.clear();
		vault.clear();
		handed.clear();
		accounts.clear();
		paid = statue = false;
		base = null;
	}

	public static void store(Bundle quests) {
		Bundle b = new Bundle();
		b.put(PAID, paid);
		b.put(STATUE, statue);
		b.put(WANDS, ids(wands));
		b.put(GHOST, ids(ghost));
		b.put(VAULT, ids(vault));
		b.put(HANDED, ids(handed));
		if (base != null) {
			b.put(BASE, base.write());
			b.put(SMITHS, ids(accounts.keySet()));
			accounts.forEach((id, a) -> b.put(BASE + id, a.write()));
		}
		quests.put(NODE, b);
	}

	public static void restore(Bundle quests) {
		forget();
		if (!quests.contains(NODE)) return; // from before this was kept, or from a game played alone
		Bundle b = quests.getBundle(NODE);
		paid = b.getBoolean(PAID);
		statue = b.getBoolean(STATUE);
		for (int id : b.getIntArray(WANDS)) wands.add(id);
		for (int id : b.getIntArray(GHOST)) ghost.add(id);
		for (int id : b.getIntArray(VAULT)) vault.add(id);
		if (b.contains(HANDED)) for (int id : b.getIntArray(HANDED)) handed.add(id);
		if (!b.contains(BASE)) return;
		base = Account.read(b.getBundle(BASE));
		for (int id : b.getIntArray(SMITHS)) accounts.put(id, Account.read(b.getBundle(BASE + id)));
	}

	private static int[] ids(Set<Integer> all) { return all.stream().mapToInt(Integer::intValue).toArray(); }
}
