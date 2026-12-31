package spdcoop.controller;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfMindVision;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCombo;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndJournal;
import com.watabou.input.ControllerHandler;
import com.watabou.noosa.Game;
import java.util.List;
import spdcoop.api.HeroControls;
import spdcoop.api.ComboTag;
import spdcoop.api.AbilityChoice;
import spdcoop.api.Buttons.What;
import spdcoop.api.RealTimeToggle;
import spdcoop.api.RealTimeToggles;
import spdcoop.api.tutorial.GuidePage;
import spdcoop.api.tutorial.Lesson;
import spdcoop.api.tutorial.Room;
import spdcoop.api.tutorial.Tip;
import spdcoop.api.tutorial.TutorialPart;
import spdcoop.controller.logic.PadAction;
import spdcoop.controller.logic.PadNames;
import spdcoop.controller.sdl.PadDevice;

/** Teaches the controller, beginning with a picture of it. All of it is only for whoever has one connected. */
public final class ControllerTutorial implements TutorialPart {
	@Override public String name() { return "Controller Support"; }

	@Override
	public String news() {
		return there() ? "Everything can be done with your controller." : "Everything can be done with a controller. Connect one, and you will be asked again.";
	}

	@Override public int order() { return 20; }
	@Override public boolean asks() { return true; }
	/** Without a controller there is little to learn, so connecting one later asks again. */
	@Override public List<String> topics() { return there() ? List.of("controller", "controller-pad") : List.of("controller"); }

	private static boolean there() { return Pads.device() != null; }

	// ---- names

	private static String called(PadAction a) {
		PadDevice d = Pads.device();
		return PadNames.of(Pads.input(a), Pads.family(d), d == null || d.known());
	}

	private static String press(PadAction a) { return "_" + called(a) + "_"; }
	/** What to do for it, like "Hold _X_". */
	private static String toDo(PadAction a) { return (Pads.map().kind(a) == PadAction.Kind.PRESS ? "Press" : Pads.map().kind(a).title) + " " + press(a); }
	private static String toDo(PadAction a, String what) { return has(a) ? toDo(a) + " " + what + ". " : ""; }
	/** The same within a sentence. */
	private static String does(PadAction a) { return Character.toLowerCase(toDo(a).charAt(0)) + toDo(a).substring(1); }
	private static boolean has(PadAction a) { return !Pads.input(a).isEmpty(); }

	private static String stick(PadAction a) {
		String in = Pads.input(a);
		return in.startsWith("a0") || in.startsWith("a1") ? "left stick" : in.startsWith("a2") || in.startsWith("a3") ? "right stick" : "D-pad";
	}

	/** For the texts of the other mods, see {@link spdcoop.api.Buttons#pad}. */
	static String name(What what) {
		if (!there() || !ControllerHandler.controllerActive) return null;
		return switch (what) {
			case MOVE -> stick(PadAction.MOVE_LEFT);
			case CURSOR -> stick(PadAction.CURSOR_LEFT);
			case SELECT -> Pads.how(PadAction.SELECT);
			case BACK -> Pads.how(PadAction.BACK);
			case ATTACK -> Pads.how(PadAction.ATTACK);
			case HEAL -> Pads.how(PadAction.HEAL);
			case RANGED -> Pads.how(PadAction.RANGED);
			case INVENTORY -> Pads.how(PadAction.INVENTORY);
			case PAUSE -> Pads.how(PadAction.PAUSE);
			case MODE -> Pads.how(PadAction.AUTO);
			case ABILITY -> Pads.how(PadAction.MODE);
			case JOURNAL -> Pads.how(PadAction.JOURNAL);
			case WAIT -> Pads.how(PadAction.WAITING);
			case CHAT -> Pads.how(PadAction.CHAT);
			case QUICK_MENU -> Pads.how(PadAction.QUICK);
			case QUICKSLOT -> has(PadAction.SLOT_LEFT) && has(PadAction.SLOT_RIGHT) ? called(PadAction.SLOT_LEFT) + " and " + called(PadAction.SLOT_RIGHT) : "";
		};
	}

	private static boolean real() {
		RealTimeToggle t = RealTimeToggles.get();
		return t != null;
	}

	// ---- lessons

	@Override
	public List<Lesson> lessons() { return List.of(new Picture(), new PickUp(), new Fight(), new Ability(), new Slot(), new QuickMenu(), new Journal()); }

	/** Only with a controller, and only if the button it is about has not been taken away. */
	private abstract static class PadLesson extends Lesson {
		private final PadAction needs;

		PadLesson(int order, String id, String title, PadAction needs) {
			super(order, id, title);
			this.needs = needs;
		}

		@Override public boolean offered() { return there() && has(needs); }
	}

	private static final class Picture extends PadLesson {
		private boolean open;
		Picture() { super(10, "controller-picture", "Your Controller", PadAction.SELECT); }

		@Override public String text() { return "Press any button to see what it does. Hold " + press(PadAction.BACK) + " to go on."; }

		@Override
		public void begin(Room room) {
			GameScene.show(new WndPadLayout());
			open = true;
		}

		@Override public boolean done(Room room) { return open && !WndPadLayout.isOpen(); }
	}

	private static final class PickUp extends PadLesson {
		PickUp() { super(25, "controller-pickup", "Picking Things Up", PadAction.SELECT); }

		/** In real time the hero takes things while walking. */
		@Override public String text() {
			String walk = "Walk onto the food with the _" + stick(PadAction.MOVE_LEFT) + "_";
			return real() ? walk + " to pick it up. " + press(PadAction.SELECT) + " is for chests, things for sale and people to talk to."
					: walk + " and press " + press(PadAction.SELECT) + " to pick it up. The same button opens chests and talks to people.";
		}

		@Override public void begin(Room room) { room.leave(new SmallRation(), 4); }
		@Override public boolean done(Room room) { return Dungeon.hero.belongings.getItem(SmallRation.class) != null; }
	}

	/** In real time that mod has its own lesson for this. */
	private static final class Fight extends PadLesson {
		private Char rat;
		Fight() { super(30, "controller-fight", "Fighting", PadAction.ATTACK); }

		@Override public boolean offered() { return super.offered() && !real(); }
		@Override public String text() { return "Go up to the rat and " + does(PadAction.ATTACK) + " to strike."; }
		@Override public void begin(Room room) { rat = room.rat(4, 12, false); }
		@Override public boolean done(Room room) { return !rat.isAlive(); }
	}

	/** A move of the combo was made, see {@code ComboMixin}. */
	public static boolean usedAbility;

	private static final class Ability extends PadLesson {
		/** Enough for the first two moves. */
		private static final int HITS = 4;
		private Char rat;
		Ability() { super(50, "controller-ability", "Your Class Ability", PadAction.MODE); }


		@Override
		public String text() {
			if (PadDriver.topWindow(Game.scene()) instanceof WndCombo) return "These are the moves of your combo. Pick one that is lit with " + press(PadAction.SELECT) + ".";
			if (HeroControls.get() != null && HeroControls.get().readied()) return "The move is readied. Now " + does(PadAction.ATTACK) + " to strike the rat, and it takes the place of your attack.";
			if (PadDriver.aiming()) return "Now press " + press(PadAction.SELECT) + " to use it on the rat.";
			if (!Dungeon.level.adjacent(Dungeon.hero.pos, rat.pos)) return "Go back to the rat first.";
			return "Later on your class gets an ability, and its symbol shows when it is ready. For now you are a gladiator with a combo: " + does(PadAction.MODE) + ", and use a move on the rat.";
		}

		@Override
		public void begin(Room room) {
			Dungeon.hero.subClass = HeroSubClass.GLADIATOR;
			rat = room.rat(1, 500, true);
			usedAbility = false;
		}

		/** The combo does not run out while the player is still reading. */
		@Override
		public void frame(Room room) {
			if (GameScene.showingWindow()) return;
			Combo c = Buff.affect(Dungeon.hero, Combo.class);
			if (ActionIndicator.action == null || ComboTag.idle()) for (int i = c.getComboCount(); i < HITS; i++) c.hit(rat);
			else c.addTime(Game.elapsed);
		}

		@Override public boolean done(Room room) { return usedAbility && !GameScene.showingWindow(); }

		@Override
		public void end() {
			Combo c = Dungeon.hero == null ? null : Dungeon.hero.buff(Combo.class);
			if (c != null) c.detach();
			if (Dungeon.hero != null) Dungeon.hero.subClass = HeroSubClass.NONE;
			ActionIndicator.clearAction();
		}
	}

	private static final class Slot extends PadLesson {
		private Item item;
		Slot() { super(80, "controller-quickslot", "Quickslots", PadAction.QUICKSWAP); }

		@Override public boolean offered() { return super.offered() && has(PadAction.INVENTORY); }

		@Override
		public String text() {
			return "You were given a potion of mind vision. " + toDo(PadAction.INVENTORY) + " to open the inventory, go to the potion and " + does(PadAction.QUICKSWAP) + " to put it in a quickslot.";
		}

		@Override
		public void begin(Room room) {
			room.give(item = new PotionOfMindVision());
			for (int i = 0; i < Dungeon.quickslot.SIZE; i++) if (Dungeon.quickslot.getItem(i) == mine()) Dungeon.quickslot.clearSlot(i);
			Item.updateQuickslot();
		}

		/** It may have joined others of its kind in the bag. */
		private Item mine() {
			Item its = Dungeon.hero.belongings.getSimilar(item);
			return its != null ? its : item;
		}

		@Override public boolean done(Room room) { return Dungeon.quickslot.contains(mine()); }
	}

	private static final class QuickMenu extends PadLesson {
		private boolean seen;
		QuickMenu() { super(90, "controller-wheel", "The Quick Menu", PadAction.QUICK); }

		@Override
		public String text() {
			return toDo(PadAction.QUICK) + " for a wheel with your quickslots. Point at one with a stick and let go to use it, or press "
					+ press(PadAction.BACK) + " to close it.";
		}

		@Override public void begin(Room room) { seen = false; }
		@Override public void frame(Room room) { seen |= PadDriver.topWindow(Game.scene()) instanceof ItemWheel; }
		@Override public boolean done(Room room) { return seen && !GameScene.showingWindow(); }
	}

	private static final class Journal extends PadLesson {
		private boolean seen;
		Journal() { super(97, "controller-journal", "The Journal", PadAction.JOURNAL); }

		@Override public String text() { return toDo(PadAction.JOURNAL) + " to open the journal. Its _Guide_ has pages about all of this, below the game's own. " + toDo(PadAction.HERO, "for your hero and talents"); }
		@Override public void begin(Room room) { seen = false; }
		@Override public void frame(Room room) { seen |= PadDriver.topWindow(Game.scene()) instanceof WndJournal; }
		@Override public boolean done(Room room) { return seen && !GameScene.showingWindow(); }
	}

	// ---- pages and tips

	@Override
	public List<GuidePage> pages() {
		return List.of(
				new GuidePage("Your Controller", ItemSpriteSheet.KIT, () -> "_Show Controller_ in the _Control Settings_ shows your controller with what each button does, and lights up what you press. Click on a label there to change its button."),
				new GuidePage("Moving And Selecting", ItemSpriteSheet.ARTIFACT_BOOTS, () -> "Walk with the _" + stick(PadAction.MOVE_LEFT) + "_. " + press(PadAction.SELECT) + (real() ? " opens and attacks what is beside you. Things on the floor are picked up as you walk over them. " : " picks up, opens and attacks what is beside you. ")
						+ press(PadAction.BACK) + " goes back. The _" + stick(PadAction.CURSOR_LEFT) + "_ moves a cursor for everything further away.\n\n"
						+ toDo(PadAction.JOURNAL, "for the journal") + (real() ? toDo(PadAction.AUTO, "for Auto / Manual") : "") + toDo(PadAction.MODE, "for your class ability. While you have none, that uses the item of your class: the cloak, the holy tome, the staff or the bow")
						+ toDo(PadAction.CHOOSE_ABILITY, "to put any other item there, for this hero only, and pick the same item again to undo that. The ability of your subclass can go there as well: its symbol is beside the bag")
						+ "\n\nFor more buttons like that, give one to _Extra ability (1)_ in the _Control Settings_, under _More_. Each one you set adds another."),
				new GuidePage("Aiming", ItemSpriteSheet.THROWING_KNIFE, () -> "While something is aimed, the _" + stick(PadAction.MOVE_LEFT) + "_ goes from enemy to enemy and " + press(PadAction.SELECT) + " throws. "
						+ "To aim at any other place, move the cursor with the _" + stick(PadAction.CURSOR_LEFT) + "_. " + press(PadAction.BACK) + " cancels. " + toDo(PadAction.AIM_RANGED, "to take your ranged item and fire it at the nearest enemy at once")),
				new GuidePage("Inventory And Quick Menu", ItemSpriteSheet.BACKPACK, () -> toDo(PadAction.INVENTORY, "for the inventory") + toDo(PadAction.QUICK, "for the quick menu") + "In the inventory "
						+ press(PadAction.BAG_LEFT) + " and " + press(PadAction.BAG_RIGHT) + " go between its parts, " + press(PadAction.SLOT_LEFT) + " and " + press(PadAction.SLOT_RIGHT) + " between bags, and "
						+ press(PadAction.QUICKSWAP) + " puts an item in a quickslot or takes it out."));
	}

	@Override
	public List<Tip> tips() {
		return List.of(
				new Tip("controller-ability", () -> playing() && ActionIndicator.action != null && !ComboTag.idle() && has(ability()) && !AbilityChoice.made(Dungeon.hero), () -> champion() ? "Hold down the quickslot of your second weapon to make it your main one."
						: duelist() ? toDo(ability()) + " to put your new ability on the ability button. Its symbol is beside the bag." : "Your ability is ready. " + toDo(ability()) + " to use it."),
				new Tip("controller-wheel", () -> playing() && Dungeon.hero.lvl >= 2 && has(PadAction.QUICK), () -> toDo(PadAction.QUICK) + " for a wheel with your quickslots."),
				new Tip("controller-journal", () -> playing() && Dungeon.hero.lvl >= 3 && has(PadAction.JOURNAL), () -> toDo(PadAction.JOURNAL) + " for the journal."));
	}

	/** A duelist has the ability of her weapon on the button, and has to put that of her subclass there. */
	private static boolean duelist() { return Dungeon.hero != null && Dungeon.hero.heroClass == HeroClass.DUELIST; }
	private static boolean champion() { return Dungeon.hero != null && Dungeon.hero.subClass == HeroSubClass.CHAMPION; }
	private static PadAction ability() { return duelist() ? PadAction.CHOOSE_ABILITY : PadAction.MODE; }

	private static boolean playing() { return there() && ControllerHandler.controllerActive; }
}
