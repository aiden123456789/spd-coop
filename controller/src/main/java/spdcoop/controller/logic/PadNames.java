package spdcoop.controller.logic;

import java.util.Locale;

/** What is printed on a controller's buttons, and how to tell which controller it is. */
public final class PadNames {
	/** Kinds of controller that have different things printed on them. */
	public enum Family {
		XBOX("Xbox"), XBOX_360("Xbox 360"), PS3("PlayStation 3"), PS4("PlayStation 4"), PS5("PlayStation 5"), NINTENDO("Nintendo");

		public final String title;
		Family(String title) { this.title = title; }

		public boolean playStation() { return this == PS3 || this == PS4 || this == PS5; }
	}

	private static final int SONY = 0x054C, MICROSOFT = 0x045E, NINTENDO_CO = 0x057E;

	private static final String[] XBOX_FACE = {"A", "B", "X", "Y"}, NINTENDO_FACE = {"B", "A", "Y", "X"};
	private static final String[] PLAYSTATION_FACE = {"Cross", "Circle", "Square", "Triangle"};
	private static final String[] REST = {"D-pad up", "D-pad down", "D-pad left", "D-pad right", "Extra",
			"R paddle 1", "L paddle 1", "R paddle 2", "L paddle 2", "Touchpad", "Extra 2", "Extra 3", "Extra 4", "Extra 5", "Extra 6"};

	private PadNames() {}

	/** {@code known}: SDL knows the controller, so numbers have names. */
	public static String of(String input, Family family, boolean known) {
		if (input == null || input.isEmpty()) return "-";
		char kind = input.charAt(0), end = input.charAt(input.length() - 1);
		if (kind == 'h') return "Hat " + (end == 'u' ? "up" : end == 'd' ? "down" : end == 'l' ? "left" : "right");
		int n = number(input);
		if (kind == 'a') {
			if (!known) return "Axis " + (n + 1) + end;
			if (n >= 4) return trigger(n == 4, family);
			return (n < 2 ? "L stick " : "R stick ") + (n % 2 == 0 ? end == '-' ? "left" : "right" : end == '-' ? "up" : "down");
		}
		if (!known) return "Button " + (n + 1);
		if (n < 4) return (family.playStation() ? PLAYSTATION_FACE : family == Family.NINTENDO ? NINTENDO_FACE : XBOX_FACE)[n];
		if (n > 10) return n - 11 < REST.length ? REST[n - 11] : "Button " + (n + 1);
		return switch (n) {
			case 4 -> switch (family) {
				case XBOX -> "View";
				case XBOX_360 -> "Back";
				case PS3 -> "Select";
				case PS4 -> "Share";
				case PS5 -> "Create";
				case NINTENDO -> "Minus";
			};
			case 5 -> family.playStation() ? "PS" : family == Family.NINTENDO ? "Home" : "Guide";
			case 6 -> switch (family) {
				case XBOX -> "Menu";
				case XBOX_360, PS3 -> "Start";
				case PS4, PS5 -> "Options";
				case NINTENDO -> "Plus";
			};
			case 7, 8 -> (n == 7 ? "L" : "R") + (family.playStation() ? "3" : " stick click");
			default -> (n == 9 ? "L" : "R") + (family.playStation() ? "1" : family == Family.NINTENDO ? "" : "B");
		};
	}

	/** The number in an input's name. */
	static int number(String input) {
		int end = input.length();
		while (!Character.isDigit(input.charAt(end - 1))) end--;
		return Integer.parseInt(input.substring(1, end));
	}

	static String trigger(boolean left, Family f) {
		String side = left ? "L" : "R";
		return f.playStation() ? side + "2" : f == Family.NINTENDO ? "Z" + side : side + "T";
	}

	/**
	 * Which controller this is.
	 *
	 * @param type   SDL's gamepad type, from 0 (unknown) and 1 (some standard controller) up
	 * @param real   the same for the device itself, whatever a button mapping says
	 * @param vendor the maker's USB number
	 * @param label  what SDL thinks is printed on the bottom button: 1 A, 2 B, 5 Cross
	 */
	public static Family detect(int type, int real, int vendor, String name, int label) {
		Family f = ofType(type);
		if (f == null) f = ofType(real);
		if (f != null) return f;
		String n = name == null ? "" : name.toLowerCase(Locale.ROOT);
		if (n.contains("dualsense") || n.contains("ps5") || n.contains("playstation 5")) return Family.PS5;
		if (n.contains("ps3") || n.contains("playstation(r)3") || n.contains("playstation 3") || n.contains("sixaxis")) return Family.PS3;
		if (vendor == SONY || n.contains("dualshock") || n.contains("ps4") || n.contains("playstation")) return Family.PS4;
		if (vendor == NINTENDO_CO || n.contains("nintendo") || n.contains("switch") || n.contains("joy-con")) return Family.NINTENDO;
		if (n.contains("360")) return Family.XBOX_360;
		if (vendor == MICROSOFT || n.contains("xbox")) return Family.XBOX;
		// Nobody we know. Most others are printed like an Xbox 360 controller.
		return label == 5 ? Family.PS4 : label == 2 ? Family.NINTENDO : Family.XBOX_360;
	}

	private static Family ofType(int type) {
		return switch (type) {
			case 2 -> Family.XBOX_360;
			case 3 -> Family.XBOX;
			case 4 -> Family.PS3;
			case 5 -> Family.PS4;
			case 6 -> Family.PS5;
			case 7, 8, 9, 10 -> Family.NINTENDO;
			default -> null;
		};
	}
}
