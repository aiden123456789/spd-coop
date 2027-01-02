package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.RectF;

/** What the pages behind the title screen's buttons say about Pixel Dungeon Together. All of the words are here. */
public final class Pages {
	private static final String SUPPORT = "Pixel Dungeon Together is built on top of _Shattered Pixel Dungeon_ by Evan Debenham. "
			+ "It downloads the newest version of Shattered that our mods work with, straight from Evan's release page, and adds the mods to it. When he releases a new version, we will try to get our mods ready for it.\n\n"
			+ "Without his game there would be no ours, so _supporting Evan supports this project as well!_ If you enjoy playing, please consider his Patreon.\n\n"
			+ "If you also want to support Pixel Dungeon Together itself, thank you, we really appreciate it! We will have a Patreon of our own later.\n\n"
			+ "_- Aiden and Brandon_\n\n"
			+ "Evan is not part of this project, so please tell us and not him about its bugs.";
	private static final String ABOUT = "Made by _Aiden_ and _Brandon_\nBuilt on top of Shattered Pixel Dungeon";
	private static final String AIDEN = "Soundtrack, sound effects, title and game development";
	private static final String BRANDON = "Multiplayer and servers, controllers, splitscreen, launcher and mod loader";
	private static final String HOW = "Our mods are added to the original game, which is downloaded from Evan's release page. "
			+ "It was made by Evan and everybody below, who are not part of this project.";
	private static final int OURS = 0x8FBF7F, BUTTON = 22, GAP = 2;

	private Pages() {}

	/** The page with the one button there is so far, which goes to Evan. */
	public static void support(PixelScene s) {
		RectF in = frame(s, Icons.GOLD, "Support the Game");
		int width = PixelScene.landscape() ? 202 : 120;
		Note note = new Note(SUPPORT);
		note.setSize(width, 0);
		s.add(note);
		StyledButton evan = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Evan's Patreon") {
			@Override protected void onClick() { ShatteredPixelDungeon.platform.openURI("https://www.patreon.com/ShatteredPixel"); }
		};
		evan.icon(Icons.get(Icons.GOLD));
		evan.textColor(Window.TITLE_COLOR);
		evan.setSize(width, BUTTON);
		s.add(evan);
		note.setPos(in.left + (in.width() - width) / 2f, middle(in, note.height() + GAP + BUTTON));
		PixelScene.align(note);
		evan.setPos(note.left(), note.bottom() + GAP);
		PixelScene.align(evan);
	}

	public static void news(PixelScene s) { empty(s, Icons.NEWS, "Game News", "There is no news yet."); }

	public static void changes(PixelScene s) { empty(s, Icons.CHANGES, "Change History", "There are no changes yet."); }

	private static void empty(PixelScene s, Icons icon, String title, String text) {
		RectF in = frame(s, icon, title);
		Note note = new Note(text);
		note.setSize(120, 0);
		note.setPos(in.left + (in.width() - 120) / 2f, middle(in, note.height()));
		PixelScene.align(note);
		s.add(note);
	}

	/** Below the title, in the middle of what is left. */
	private static float middle(RectF in, float height) { return in.top + 20 + Math.max(0, (in.height() - 20 - height) / 2f); }

	/** Background, title and the way back. Returns where there is room. */
	private static RectF frame(PixelScene s, Icons icon, String name) {
		int w = Camera.main.width, h = Camera.main.height;
		PixelScene.uiCamera.visible = false;
		s.add(new TitleBackground(w, h));
		RectF cut = s.getCommonInsets();
		RectF in = new RectF(cut.left, cut.top, w - cut.right, h - cut.bottom);
		ExitButton exit = new ExitButton();
		exit.setPos(in.right - exit.width(), in.top);
		s.add(exit);
		IconTitle title = new IconTitle(icon.get(), name);
		title.setSize(200, 0);
		title.setPos(in.left + (in.width() - title.reqWidth()) / 2f, in.top + (20 - title.height()) / 2f);
		PixelScene.align(title);
		s.add(title);
		return in;
	}

	/** Text on a grey plate, as high as it needs to be. */
	private static final class Note extends Component {
		private final NinePatch plate = Chrome.get(Chrome.Type.GREY_BUTTON_TR);
		private final RenderedTextBlock text;

		Note(String words) {
			add(plate);
			text = PixelScene.renderTextBlock(words, 6);
			add(text);
		}

		@Override protected void layout() {
			plate.x = x;
			plate.y = y;
			text.maxWidth((int) width - plate.marginHor());
			text.setPos(x + plate.marginLeft(), y + plate.marginTop() + 1);
			height = text.bottom() + 2 + plate.marginBottom() - y;
			plate.size(width, height);
		}
	}

	/** Who made Pixel Dungeon Together, above all the credits of the game, which stay as they are. */
	public static final class About extends Component {
		private final RenderedTextBlock name = text("Pixel Dungeon Together", 8), made = text(ABOUT, 6);
		private final RenderedTextBlock aidenName = text("Aiden:", 6), aiden = text(AIDEN, 6), brandonName = text("Brandon:", 6), brandon = text(BRANDON, 6);
		private final RenderedTextBlock how = text(HOW, 6);
		private final ColorBlock line = new ColorBlock(Camera.main.width, 1, 0xFF333333);

		public About() {
			for (RenderedTextBlock t : new RenderedTextBlock[] {name, aidenName, brandonName}) t.hardlight(OURS);
			made.setHightlighting(true, OURS);
			for (RenderedTextBlock t : new RenderedTextBlock[] {made, how}) t.align(RenderedTextBlock.CENTER_ALIGN);
			add(line);
		}

		private RenderedTextBlock text(String words, int size) {
			RenderedTextBlock t = PixelScene.renderTextBlock(words, size);
			add(t);
			return t;
		}

		@Override protected void layout() {
			float mid = x + width / 2f, half = width / 2f - 3;
			float at = middle(name, mid, y, width) + 4;
			at = middle(made, mid, at, width) + 6;
			float names = at;
			at = Math.max(under(aidenName, aiden, x, names, half), under(brandonName, brandon, mid + 3, names, half)) + 6;
			at = middle(how, mid, at, width) + 6;
			line.x = 0;
			line.y = at;
			height = at + 1 - y;
		}

		private static float middle(RenderedTextBlock t, float mid, float top, float width) {
			t.maxWidth((int) width);
			t.setPos(mid - t.width() / 2f, top);
			PixelScene.align(t);
			return t.bottom();
		}

		private static float under(RenderedTextBlock head, RenderedTextBlock t, float left, float top, float width) {
			head.setPos(left, top);
			t.maxWidth((int) width);
			t.setPos(left, head.bottom() + 2);
			PixelScene.align(head);
			PixelScene.align(t);
			return t.bottom();
		}
	}
}
