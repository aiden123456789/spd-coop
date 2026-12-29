package spdcoop.controller.logic;

import java.util.List;

/** Select and Back where every controller is read by itself: whatever the player has set for them, and not whatever is at that place. */
public final class PadMeant {
	private static final String SELECT = "b0", BACK = "b1";

	private PadMeant() {}

	/** What this button stands for. All but Select and Back stay what they are, unless they took the place of one of these. */
	public static String of(PadMap map, boolean known, PadNames.Family family, String button) {
		if (plain(map, known, family, PadAction.SELECT).contains(button)) return SELECT;
		if (plain(map, known, family, PadAction.BACK).contains(button)) return BACK;
		return button.equals(SELECT) || button.equals(BACK) ? "" : button;
	}

	/** The other way round: the button that this is on. */
	public static String button(PadMap map, boolean known, PadNames.Family family, String meant) {
		if (!meant.equals(SELECT) && !meant.equals(BACK)) return meant;
		return plain(map, known, family, meant.equals(SELECT) ? PadAction.SELECT : PadAction.BACK).get(0);
	}

	private static List<String> plain(PadMap map, boolean known, PadNames.Family family, PadAction a) {
		return map.inputs(a).stream().map(in -> PadWords.plain(in, known, family)).toList();
	}
}
