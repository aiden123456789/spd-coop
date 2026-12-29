package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndClericSpells;
import java.util.ArrayList;
import java.util.List;

/**
 * A cleric's spellbook, open at the host. A window is told of it as of any other, by its words and buttons. After the words
 * come the names of the spells behind those buttons, so that it can show the game's own spellbook instead of a list.
 */
public final class Spellbook {
	private static final char MARK = '\u0002';
	/** Added to the number of a button when its spell is to be the quick one, and is not cast. */
	public static final int QUICK = 1000;

	private Spellbook() {}

	/** What to put after the words of this window: nothing, unless it is the spellbook of the current hero. */
	static String names(Window w) {
		if (!(w instanceof WndClericSpells)) return "";
		StringBuilder out = new StringBuilder("\n\n").append(MARK);
		// In the order in which the game makes the buttons.
		for (int tier = 1; tier <= Talent.MAX_TALENT_TIERS; tier++)
			for (ClericSpell s : ClericSpell.getSpellList(Dungeon.hero, tier)) out.append(s.getClass().getSimpleName()).append(' ');
		return out.toString();
	}

	/** The spells named there, or null if this is another window. */
	public static List<String> read(String prompt) {
		int at = prompt.indexOf(MARK);
		return at < 0 ? null : new ArrayList<>(List.of(prompt.substring(at + 1).trim().split(" ")));
	}

	/** The words alone. */
	public static String words(String prompt) {
		int at = prompt.indexOf(MARK);
		return at < 0 ? prompt : prompt.substring(0, at).trim();
	}
}
