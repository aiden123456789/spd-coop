package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.watabou.utils.Bundle;
import com.watabou.utils.Reflection;

/**
 * The notes that players write into the journal themselves. A run has one journal, which the host keeps and sends to everybody with
 * their bags. A window tells it what its player has written, changed or thrown away.
 */
public final class CustomNotes {
	/** How many there can be for everybody together. Alone there are 5. */
	public static final int MOST = 20;
	private static final int TITLE = 100, BODY = 1000;
	private static final char GONE = '-', WRITTEN = '+';

	private CustomNotes() {}

	/** What a window says of a note that was written or changed. */
	public static String written(Notes.CustomRecord r) {
		Bundle b = new Bundle();
		r.storeInBundle(b);
		String item = b.contains("item_class") ? b.getString("item_class") : "";
		return WRITTEN + String.join("\n", "" + r.ID(), b.getString("type"), "" + b.getInt("depth"), item, line(r.title()), r.desc());
	}

	public static String gone(Notes.CustomRecord r) { return GONE + "" + r.ID(); }

	private static String line(String s) { return s.replace('\n', ' '); }

	/** On the host: does what a window has said. Whatever makes no sense is left out. */
	static void hear(String what) {
		if (what.isEmpty()) return;
		try {
			String[] p = what.substring(1).split("\n", 6);
			int id = Integer.parseInt(p[0]);
			Notes.CustomRecord old = Notes.findCustomRecord(id);
			if (what.charAt(0) == GONE) {
				if (old != null) Notes.remove(old);
				return;
			}
			if (what.charAt(0) != WRITTEN || id < 0 || p.length < 6 || p[4].isBlank() || p[4].length() > TITLE || p[5].length() > BODY) return;
			if (old != null) {
				old.editText(p[4], p[5]);
				return;
			}
			if (Notes.getRecords(Notes.CustomRecord.class).size() >= MOST) return;
			Bundle b = new Bundle();
			b.put("depth", Integer.parseInt(p[2]));
			b.put("type", Notes.CustomType.valueOf(p[1]));
			b.put("id_number", id);
			b.put("title", p[4]);
			b.put("body", p[5]);
			if (!p[3].isEmpty()) {
				Class<?> c = Reflection.forName(p[3]);
				if (c == null || !Item.class.isAssignableFrom(c)) return;
				b.put("item_class", c);
			} else if (p[1].endsWith("ITEM_TYPE") || p[1].endsWith("SPECIFIC_ITEM")) return;
			Notes.CustomRecord r = new Notes.CustomRecord();
			r.restoreFromBundle(b);
			Notes.add(r);
		} catch (IllegalArgumentException e) {
			// not a note
		}
	}
}
