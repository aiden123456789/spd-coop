package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.LiquidMetal;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.AlchemistsToolkit;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TrinketCatalyst;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.AlchemyScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndEnergizeItem;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.audio.Sample;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Alchemy for one player, as a window that says what is in the pot and offers what can be made of it.
 * The original has a screen of its own for this, which would take the player out of a dungeon that goes
 * on without them. Nothing leaves the pack before the brewing itself, so a player who is
 * interrupted loses nothing.
 */
final class Kettle {
	private static final int ROOM = 3;

	private final Hero hero = Dungeon.hero;
	private final int pos = hero.pos;
	/** The toolkit that is brewed with, or null at a pot on the floor. */
	private final AlchemistsToolkit kit;
	/** What is to go in. The same stack may be there more than once. */
	private final List<Item> pot = new ArrayList<>();
	private String said = "";

	private Kettle(AlchemistsToolkit kit) { this.kit = kit; }

	/** The rules want to show the current hero the alchemy screen. */
	static void open() {
		TrinketCatalyst begun = Dungeon.hero.belongings.getItem(TrinketCatalyst.class);
		if (begun != null && begun.hasRolledTrinkets()) GameScene.show(new TrinketCatalyst.WndTrinket(begun));
		else new Kettle(kit()).show();
	}

	/** The rules leave it with the screen they are about to open. */
	private static AlchemistsToolkit kit() {
		try {
			Field f = AlchemyScene.class.getDeclaredField("toolkit");
			f.setAccessible(true);
			return (AlchemistsToolkit) f.get(null);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static String text(String key, Object... args) { return Messages.get(AlchemyScene.class, key, args); }

	private int energy() { return Dungeon.energy + (kit == null ? 0 : kit.availableEnergy()); }

	private void show() {
		if (!hero.isAlive()) return;
		if (kit == null && hero.pos != pos) return; // no longer at the pot
		List<String> offers = new ArrayList<>();
		List<Runnable> does = new ArrayList<>();
		List<Boolean> can = new ArrayList<>();
		ArrayList<Item> in = samples();
		for (Recipe r : in.isEmpty() ? List.<Recipe>of() : Recipe.findRecipes(in)) {
			int cost = r.cost(in);
			Item out = r.sampleOutput(in);
			offers.add(text("craft") + ": " + (r instanceof TrinketCatalyst.Recipe ? "a trinket" : Messages.titleCase(out.title())) + (cost > 0 ? " (" + text("energy") + " " + cost + ")" : ""));
			does.add(() -> brew(r));
			can.add(cost <= energy());
		}
		offers.add(text("add"));
		does.add(() -> pick(text("select"), this::fits, i -> { pot.add(i); return false; }));
		can.add(pot.size() < ROOM);
		offers.add(text("energize"));
		does.add(() -> pick(Messages.get(WndEnergizeItem.class, "prompt"), i -> i.energyVal() > 0 && !i.isEquipped(hero), i -> { energize(i); return true; }));
		can.add(true);
		if (!pot.isEmpty()) {
			offers.add(text("cancel"));
			does.add(() -> { pot.clear(); show(); });
			can.add(true);
		}
		StringBuilder words = new StringBuilder(said.isEmpty() ? text("text") : said);
		said = "";
		if (!in.isEmpty()) {
			words.append("\n\nIn the pot: ");
			for (int i = 0; i < in.size(); i++) words.append(i > 0 ? ", " : "").append(in.get(i).title());
		}
		words.append("\n\n").append(text("energy")).append(' ').append(Dungeon.energy);
		if (kit != null) words.append(" + ").append(kit.availableEnergy());
		GameScene.show(new WndOptions(text("title"), words.toString(), offers.toArray(new String[0])) {
			@Override protected boolean enabled(int i) { return can.get(i); }
			@Override protected void onSelect(int i) { does.get(i).run(); }
		});
	}

	/** True if it opens a window of its own next. */
	private interface Picked { boolean with(Item item); }

	/** The window comes back afterwards, whether something was picked or not. */
	private void pick(String prompt, Predicate<Item> which, Picked then) {
		GameScene.selectItem(new WndBag.ItemSelector() {
			@Override public String textPrompt() { return prompt; }
			@Override public boolean itemSelectable(Item item) {
				return which.test(item) && (!hero.belongings.lostInventory() || item.keptThroughLostInventory());
			}
			@Override public void onSelect(Item item) {
				if (item == null || !then.with(item)) show();
			}
		});
	}

	// ---- brewing ----

	/** These go in as a whole stack, everything else one at a time. */
	private static boolean whole(Item i) { return i instanceof LiquidMetal || i instanceof MissileWeapon; }

	private boolean fits(Item i) {
		if (!Recipe.usableInRecipe(i) || i.isEquipped(hero) || i instanceof Bag) return false;
		long used = pot.stream().filter(p -> p == i).count();
		return whole(i) ? used == 0 : used < i.quantity();
	}

	/** What the pot holds, as copies: the recipes only look at them. What is gone from the pack is left out. */
	private ArrayList<Item> samples() {
		pot.removeIf(i -> !hero.belongings.contains(i));
		ArrayList<Item> out = new ArrayList<>();
		for (Item i : pot) {
			Item one = i.duplicate();
			if (!whole(i)) one.quantity(1);
			out.add(one);
		}
		return out;
	}

	private void brew(Recipe chosen) {
		ArrayList<Item> in = new ArrayList<>();
		for (Item i : pot) {
			if (!hero.belongings.contains(i)) continue;
			Item part = whole(i) ? i.detachAll(hero.belongings.backpack) : i.detach(hero.belongings.backpack);
			if (part != null) in.add(part);
		}
		boolean all = in.size() == pot.size();
		pot.clear();
		// The pack may have changed since the window was drawn.
		Recipe recipe = null;
		if (all) for (Recipe r : Recipe.findRecipes(in)) if (r.getClass() == chosen.getClass() && r.cost(in) <= energy()) recipe = r;
		Item made = null;
		if (recipe != null) {
			int cost = recipe.cost(in);
			Dungeon.energy -= kit == null ? cost : kit.consumeEnergy(cost);
			made = recipe.brew(in);
		}
		for (Item left : in) if (left.quantity() > 0) keep(left);
		if (made == null) {
			if (!(recipe instanceof TrinketCatalyst.Recipe)) show(); // that one has opened a window of its own
			return;
		}
		said = "You made: " + Messages.titleCase(made.title());
		Statistics.itemsCrafted++;
		Sample.INSTANCE.play(Assets.Sounds.PUFF);
		keep(made);
		show();
	}

	private void keep(Item item) {
		if (!item.collect(hero.belongings.backpack)) Dungeon.level.drop(item, hero.pos);
	}

	// ---- turning things into energy ----

	private void energize(Item item) {
		int all = item.energyVal(), n = item.quantity();
		List<String> offers = new ArrayList<>();
		if (n > 1) offers.add(Messages.get(WndEnergizeItem.class, "energize_1", all / n));
		offers.add(Messages.get(WndEnergizeItem.class, n > 1 ? "energize_all" : "energize", all));
		String warning = item instanceof Trinket ? Messages.get(WndEnergizeItem.class, "trinket_warn") : item.info();
		GameScene.show(new WndOptions(Messages.titleCase(item.title()), warning, offers.toArray(new String[0])) {
			@Override protected void onSelect(int i) {
				if (hero.belongings.contains(item)) {
					Item part = n > 1 && i == 0 ? item.detach(hero.belongings.backpack) : item.detachAll(hero.belongings.backpack);
					Dungeon.energy += part.energyVal();
					part.identify();
					Sample.INSTANCE.play(Assets.Sounds.LIGHTNING);
				}
				show();
			}
			@Override public void onBackPressed() {
				super.onBackPressed();
				show();
			}
		});
	}
}
