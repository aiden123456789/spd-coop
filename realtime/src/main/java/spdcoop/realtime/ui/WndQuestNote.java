package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndJournalItem;
import com.watabou.noosa.Image;
import spdcoop.realtime.QuestLog;

/** What the adventuring notes say about somebody with a quest: who that is, as in the game, and below it how far the quest is. */
public final class WndQuestNote extends WndJournalItem {
	private static final int GAP = 3, BEFORE = 6;

	public WndQuestNote(Notes.Record note, QuestLog.Quest quest) {
		super(note.icon(), quest.title(), note.desc());
		float pos = line("Quest progress", 0, height + BEFORE, Window.TITLE_COLOR) + GAP;
		for (QuestLog.Step s : quest.steps()) {
			Image box = CheckBoxArt.box(s.state() == QuestLog.DONE);
			box.y = PixelScene.align(pos - 1);
			if (s.state() == QuestLog.OVER) box.alpha(0.4f);
			add(box);
			pos = line(s.text(), CheckBoxArt.WIDTH + GAP, pos, s.state() == QuestLog.OPEN ? 0xFFFFFF : 0x999999) + GAP;
		}
		resize(width, (int) Math.ceil(pos));
	}

	/** Returns where the text ends. */
	private float line(String words, float left, float top, int color) {
		RenderedTextBlock t = PixelScene.renderTextBlock(6);
		t.maxWidth((int) (width - left));
		t.text(words);
		t.hardlight(color);
		t.setPos(left, top);
		PixelScene.align(t);
		add(t);
		return t.bottom();
	}
}
