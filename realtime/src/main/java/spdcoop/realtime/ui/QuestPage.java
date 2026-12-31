package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndHero;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTabbed;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import java.util.List;
import spdcoop.realtime.QuestLog;

/** The quest page of the hero window: the latest quest at the top, each with its steps from the first to the last. */
public final class QuestPage extends Component {
	private static final int GAP = 3, BETWEEN = 8;

	/** Whether the window was on this page when it was last open. The game remembers that of its own pages, and does not know this one. */
	private static boolean last;

	private ScrollPane pane;
	private List<QuestLog.Quest> shows;

	@Override
	protected void createChildren() {
		add(pane = new ScrollPane(new Component()));
	}

	@Override
	protected void layout() {
		pane.setRect(x, y, width, height);
		if (shows == null) fill();
	}

	/** The window has moved, and what scrolls has a place of its own on the screen. */
	public void place() { layout(); }

	/** What happens while the page is open shows at once. */
	@Override
	public synchronized void update() {
		super.update();
		if (visible && width > 0 && !QuestLog.shown().equals(shows)) fill();
	}

	private void fill() {
		shows = QuestLog.shown();
		Component content = pane.content();
		content.clear();
		float pos = 0;
		if (shows.isEmpty()) pos = line(content, "You have not started any quests yet.", 6, 0, 0, 0xFFFFFF);
		for (QuestLog.Quest q : shows) {
			if (pos > 0) pos += BETWEEN;
			pos = line(content, q.title(), 9, 0, pos, Window.TITLE_COLOR) + GAP;
			for (QuestLog.Step s : q.steps()) {
				Image box = CheckBoxArt.box(s.state() == QuestLog.DONE);
				box.x = 0;
				box.y = PixelScene.align(pos - 1);
				content.add(box);
				if (s.state() == QuestLog.OVER) box.alpha(0.4f);
				pos = line(content, s.text(), 6, CheckBoxArt.WIDTH + GAP, pos, s.state() == QuestLog.OPEN ? 0xFFFFFF : 0x999999) + GAP;
			}
		}
		content.setSize(width, pos);
		pane.scrollTo(0, 0);
	}

	/** Returns where the text ends. */
	private float line(Component content, String words, int size, float left, float top, int color) {
		RenderedTextBlock t = PixelScene.renderTextBlock(size);
		t.maxWidth((int) (width - left - 4)); // the bar for scrolling is at the right
		t.text(words);
		t.hardlight(color);
		t.setPos(left, top);
		PixelScene.align(t);
		content.add(t);
		return t.bottom();
	}

	/** Whether the window should open on this page. The game asks for its talents when there are points to give out. */
	public static boolean opens() { return last && WndHero.lastIdx == 0; }

	/** Makes the tab that opens the page. Only a class that is such a window itself may do that. */
	public abstract static class Tabs extends WndTabbed {
		private Tabs() {}

		public static Tab of(WndTabbed w, QuestPage page) {
			return w.new IconTab(CheckBoxArt.box(true)) {
				@Override
				protected void select(boolean value) {
					super.select(value);
					last = value;
					if (value) WndHero.lastIdx = 0;
					page.visible = page.active = value;
				}
			};
		}
	}
}
