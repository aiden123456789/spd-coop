package spdcoop.realtime.logic;

/** The name of a key, short enough for the corner of a quickslot. */
public final class KeyLabel {
	private static final int MOST = 3;

	private KeyLabel() {}

	public static String of(String name) {
		if (name == null || name.equals("None")) return "";
		String s = name.replace("Numpad ", "").replace("Mouse ", "M");
		StringBuilder out = new StringBuilder();
		// The small font has no more than these.
		for (int i = 0; i < s.length() && out.length() < MOST; i++) if (s.charAt(i) > ' ' && s.charAt(i) < 127) out.append(s.charAt(i));
		return out.toString();
	}
}
