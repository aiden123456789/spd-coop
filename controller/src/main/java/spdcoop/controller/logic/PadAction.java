package spdcoop.controller.logic;

import java.util.Arrays;
import java.util.List;

/**
 * Everything a controller can do, with what does it to begin with. An input is one button ({@code b0}),
 * one half of an axis ({@code a1-}) or one side of a hat ({@code h0u}). For controllers SDL knows, the
 * numbers are SDL's gamepad buttons and axes, which go by place and not by what is printed on them.
 */
public enum PadAction {
	MOVE_UP("Move up", Page.STICKS, "a1-,b11", "a1-,h0u"),
	MOVE_DOWN("Move down", Page.STICKS, "a1+,b12", "a1+,h0d"),
	MOVE_LEFT("Move left", Page.STICKS, "a0-,b13", "a0-,h0l"),
	MOVE_RIGHT("Move right", Page.STICKS, "a0+,b14", "a0+,h0r"),
	CURSOR_UP("Cursor up", Page.STICKS, "a3-", "a3-"),
	CURSOR_DOWN("Cursor down", Page.STICKS, "a3+", "a3+"),
	CURSOR_LEFT("Cursor left", Page.STICKS, "a2-", "a2-"),
	CURSOR_RIGHT("Cursor right", Page.STICKS, "a2+", "a2+"),

	SELECT("Select", Page.BUTTONS, "b0", "b0"),
	BACK("Back", Page.BUTTONS, "b1", "b1"),
	PAUSE("Pause", Page.BUTTONS, "b6", "b9"),
	AUTO("Auto / manual", Page.BUTTONS, Kind.HOLD),
	SLOT_LEFT("Quickslot / bag left", Page.BUTTONS, "b9", "b4"),
	SLOT_RIGHT("Quickslot / bag right", Page.BUTTONS, "b10", "b5"),
	INVENTORY("Inventory", Page.BUTTONS, "b3", "b3"),
	QUICK("Quick menu", Page.BUTTONS, Kind.HOLD),
	BAG_LEFT("Previous section", Page.BUTTONS, "a4+", "b6"),
	BAG_RIGHT("Next section", Page.BUTTONS, "a5+", "b7"),
	QUICKSWAP("Quick slot on/off", Page.BUTTONS, "b2", "b2"),
	WAITING("Wait, in inventory", Page.BUTTONS, "b8", "b11"),
	RESTING("Rest, in inventory", Page.BUTTONS, Kind.HOLD),
	HERO("Hero", Page.BUTTONS, "b4,b19", "b8"),
	SEARCH("Search", Page.BUTTONS, "b7,b16", "b10"),

	ATTACK("Attack", Page.MORE, "b2", "b2"),
	HEAL("Heal", Page.MORE, "a4+", "b6"),
	CHOOSE_HEAL("Choose healing item", Page.MORE, Kind.HOLD),
	RANGED("Ranged", Page.MORE, "a5+", "b7"),
	CHOOSE_RANGED("Choose ranged item", Page.MORE, Kind.HOLD),
	AIM_RANGED("Auto-aim ranged", Page.MORE, Kind.DOUBLE),
	MODE("Ability", Page.MORE, "b8", "b11"),
	CHOOSE_ABILITY("Choose ability item", Page.MORE, Kind.HOLD),
	AIM_ABILITY("Auto-aim ability", Page.MORE, Kind.DOUBLE),
	/** Each extra ability has an item of the player's choice, a way to choose it and one to aim it. There is always one more than are in use; see {@link PadMap#shown}. */
	EXTRA_1(1, Kind.PRESS), ITEM_1(1, Kind.HOLD), AIM_1(1, Kind.DOUBLE), EXTRA_2(2, Kind.PRESS), ITEM_2(2, Kind.HOLD), AIM_2(2, Kind.DOUBLE),
	EXTRA_3(3, Kind.PRESS), ITEM_3(3, Kind.HOLD), AIM_3(3, Kind.DOUBLE), EXTRA_4(4, Kind.PRESS), ITEM_4(4, Kind.HOLD), AIM_4(4, Kind.DOUBLE),
	EXTRA_5(5, Kind.PRESS), ITEM_5(5, Kind.HOLD), AIM_5(5, Kind.DOUBLE), EXTRA_6(6, Kind.PRESS), ITEM_6(6, Kind.HOLD), AIM_6(6, Kind.DOUBLE),
	EXTRA_7(7, Kind.PRESS), ITEM_7(7, Kind.HOLD), AIM_7(7, Kind.DOUBLE), EXTRA_8(8, Kind.PRESS), ITEM_8(8, Kind.HOLD), AIM_8(8, Kind.DOUBLE),
	EXTRA_9(9, Kind.PRESS), ITEM_9(9, Kind.HOLD), AIM_9(9, Kind.DOUBLE), EXTRA_10(10, Kind.PRESS), ITEM_10(10, Kind.HOLD), AIM_10(10, Kind.DOUBLE),
	EXTRA_11(11, Kind.PRESS), ITEM_11(11, Kind.HOLD), AIM_11(11, Kind.DOUBLE), EXTRA_12(12, Kind.PRESS), ITEM_12(12, Kind.HOLD), AIM_12(12, Kind.DOUBLE),
	EXTRA_13(13, Kind.PRESS), ITEM_13(13, Kind.HOLD), AIM_13(13, Kind.DOUBLE), EXTRA_14(14, Kind.PRESS), ITEM_14(14, Kind.HOLD), AIM_14(14, Kind.DOUBLE),
	EXTRA_15(15, Kind.PRESS), ITEM_15(15, Kind.HOLD), AIM_15(15, Kind.DOUBLE), EXTRA_16(16, Kind.PRESS), ITEM_16(16, Kind.HOLD), AIM_16(16, Kind.DOUBLE),
	EXTRA_17(17, Kind.PRESS), ITEM_17(17, Kind.HOLD), AIM_17(17, Kind.DOUBLE), EXTRA_18(18, Kind.PRESS), ITEM_18(18, Kind.HOLD), AIM_18(18, Kind.DOUBLE),
	EXTRA_19(19, Kind.PRESS), ITEM_19(19, Kind.HOLD), AIM_19(19, Kind.DOUBLE), EXTRA_20(20, Kind.PRESS), ITEM_20(20, Kind.HOLD), AIM_20(20, Kind.DOUBLE),
	JOURNAL("Journal", Page.MORE, Kind.HOLD),
	CHAT("Chat", Page.MORE, Kind.HOLD),
	ZOOM_IN("Zoom in", Page.MORE, "", ""),
	ZOOM_OUT("Zoom out", Page.MORE, "", "");

	/** What has to be done with a button. Every action goes by one of these. */
	public enum Kind {
		PRESS("Press", "", 2), HOLD("Hold", "hold ", 1), DOUBLE("Double tap", "double tap ", 1);

		public final String title;
		/** Goes before the name of a button. */
		public final String how;
		/** Most inputs that one action can have. */
		public final int inputs;

		Kind(String title, String how, int inputs) {
			this.title = title;
			this.how = how;
			this.inputs = inputs;
		}
	}

	public enum Page {
		STICKS("Move & cursor"), BUTTONS("Buttons"), MORE("More");

		public final String title;
		Page(String title) { this.title = title; }
	}

	/** What it is called. */
	public final String title;
	public final Page page;
	/** How it is done to begin with. */
	public final Kind usual;
	/** Which extra ability it belongs to, from 1, or 0. */
	private final int number;
	private final String gamepad, other;

	PadAction(String title, Page page, String gamepad, String other) { this(title, page, Kind.PRESS, 0, gamepad, other); }

	/** On the button of the action that it goes with. */
	PadAction(String title, Page page, Kind usual) { this(title, page, usual, 0, "", ""); }

	PadAction(int number, Kind usual) {
		// No switch: Java 17 looks up all the actions for the first one in here, and in a constructor there are none yet.
		this((usual == Kind.PRESS ? "Extra ability (" : usual == Kind.HOLD ? "Choose extra item (" : "Auto-aim extra (") + number + ")", Page.MORE, usual, number, "", "");
	}

	PadAction(String title, Page page, Kind usual, int number, String gamepad, String other) {
		this.title = title;
		this.page = page;
		this.usual = usual;
		this.number = number;
		this.gamepad = gamepad;
		this.other = other;
	}

	/** All the extra abilities, in order. */
	public static final List<PadAction> EXTRAS = Arrays.stream(values()).filter(PadAction::extra).toList();
	/** What goes with another action. */
	static final List<PadAction> SECOND = Arrays.stream(values()).filter(a -> a.with() != null).toList();

	public boolean extra() { return number > 0 && usual == Kind.PRESS; }
	/** For an extra ability: how its item is chosen, and how it is aimed by itself. */
	public PadAction chooses() { return values()[ordinal() + 1]; }
	public PadAction aims() { return values()[ordinal() + 2]; }

	/** The action whose button this one is on as well to begin with, or null. It moves along when that button is changed. */
	public PadAction with() {
		if (number > 0) return switch (usual) {
			case PRESS -> null;
			case HOLD -> values()[ordinal() - 1];
			case DOUBLE -> values()[ordinal() - 2];
		};
		return switch (this) {
			case AUTO -> PAUSE;
			case QUICK -> INVENTORY;
			case RESTING -> WAITING;
			case CHOOSE_HEAL -> HEAL;
			case CHOOSE_RANGED, AIM_RANGED -> RANGED;
			case CHOOSE_ABILITY, AIM_ABILITY -> MODE;
			case JOURNAL -> HERO;
			case CHAT -> BACK;
			default -> null;
		};
	}

	/** What the action starts with: on a controller SDL knows, or a guess for any other. */
	public List<String> defaults(boolean known) {
		if (usual != Kind.PRESS) return with().defaults(known).stream().limit(1).toList();
		String s = known ? gamepad : other;
		return s.isEmpty() ? List.of() : List.of(s.split(","));
	}

	/** Without these the player could not get back to the button settings. */
	public boolean essential() { return this == SELECT || this == BACK || page == Page.STICKS && ordinal() <= MOVE_RIGHT.ordinal(); }

	/** A direction. It goes by how far something is pushed, all the time. */
	public boolean direct() { return page == Page.STICKS; }

	/** Directions, Select and Back are needed at once in every menu, so they can only be pressed. */
	public boolean allows(Kind k) { return k == Kind.PRESS || !direct() && !essential(); }

	boolean inventoryOnly() { return this == BAG_LEFT || this == BAG_RIGHT || this == QUICKSWAP || this == WAITING || this == RESTING; }

	private boolean dungeonOnly() {
		return number > 0 || switch (this) {
			case ATTACK, HEAL, CHOOSE_HEAL, RANGED, CHOOSE_RANGED, AIM_RANGED, MODE, CHOOSE_ABILITY, AIM_ABILITY -> true;
			default -> false;
		};
	}

	/** Whether one input can do both in the same way, because the two are never wanted at the same time. */
	public boolean shares(PadAction o) {
		return this != o && (inventoryOnly() && o.dungeonOnly() || dungeonOnly() && o.inventoryOnly());
	}
}
