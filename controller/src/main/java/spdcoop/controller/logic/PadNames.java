package spdcoop.controller.logic;

/** What is printed on the button, by kind of controller. */
public final class PadNames {
	public enum Family { XBOX, PLAYSTATION, NINTENDO, OTHER }

	private static final String[] XBOX = {"A", "B", "X", "Y", "View", "Guide", "Menu", "L stick", "R stick", "LB", "RB"};
	private static final String[] PLAYSTATION = {"Cross", "Circle", "Square", "Triangle", "Share", "PS", "Options", "L3", "R3", "L1", "R1"};
	private static final String[] NINTENDO = {"B", "A", "Y", "X", "Minus", "Home", "Plus", "L stick", "R stick", "L", "R"};
	private static final String[] OTHER = {"Bottom", "Right", "Left", "Top", "Back", "Guide", "Start", "L stick", "R stick", "L1", "R1"};
	private static final String[] REST = {"D-pad up", "D-pad down", "D-pad left", "D-pad right", "Extra",
			"R paddle 1", "L paddle 1", "R paddle 2", "L paddle 2", "Touchpad", "Extra 2", "Extra 3", "Extra 4", "Extra 5", "Extra 6"};

	private PadNames() {}

	/** {@code known}: SDL knows the controller, so numbers have names. */
	public static String of(String input, Family family, boolean known) {
		if (input == null || input.isEmpty()) return "-";
		char kind = input.charAt(0), end = input.charAt(input.length() - 1);
		if (kind == 'h') return "Hat " + (end == 'u' ? "up" : end == 'd' ? "down" : end == 'l' ? "left" : "right");
		int n = Integer.parseInt(input.substring(1, kind == 'a' ? input.length() - 1 : input.length()));
		if (kind == 'a') {
			if (!known) return "Axis " + (n + 1) + end;
			if (n >= 4) return trigger(n == 4, family);
			return (n < 2 ? "L stick " : "R stick ") + (n % 2 == 0 ? end == '-' ? "left" : "right" : end == '-' ? "up" : "down");
		}
		if (!known) return "Button " + (n + 1);
		String[] first = switch (family) {
			case XBOX -> XBOX;
			case PLAYSTATION -> PLAYSTATION;
			case NINTENDO -> NINTENDO;
			case OTHER -> OTHER;
		};
		if (n == 7 || n == 8) return family == Family.PLAYSTATION ? first[n] : first[n] + " click";
		if (n < first.length) return first[n];
		return n - first.length < REST.length ? REST[n - first.length] : "Button " + (n + 1);
	}

	private static String trigger(boolean left, Family f) {
		String side = left ? "L" : "R";
		return switch (f) {
			case XBOX -> side + "T";
			case NINTENDO -> "Z" + side;
			case PLAYSTATION, OTHER -> side + "2";
		};
	}

	/** SDL's gamepad type number. */
	public static Family family(int sdlType) {
		return switch (sdlType) {
			case 2, 3 -> Family.XBOX;
			case 4, 5, 6 -> Family.PLAYSTATION;
			case 7, 8, 9, 10 -> Family.NINTENDO;
			default -> Family.OTHER;
		};
	}
}
