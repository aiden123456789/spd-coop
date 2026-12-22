package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.items.Amulet;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Image;
import java.util.List;

/** The run is won: by whom, how, and everyone who was there. Counts down to the next run. */
final class WndEnded extends Window {
	private static final int WIDTH = 150, GAP = 4, SEAT = 28;

	private final long at;
	private final RenderedTextBlock next;

	WndEnded(spdcoop.net.Messages.Ended how, List<spdcoop.net.Messages.Party.Member> party) {
		at = System.currentTimeMillis() + how.nextMs();
		Image amulet = new ItemSprite(ItemSpriteSheet.AMULET);
		amulet.x = (WIDTH - amulet.width()) / 2;
		PixelScene.align(amulet);
		add(amulet);
		float y = line("Victory!", 9, TITLE_COLOR, amulet.height() + GAP).bottom() + GAP;
		String prize = "the " + Messages.titleCase(Messages.get(Amulet.class, "name"));
		y = line(how.surface() ? how.name() + " has carried " + prize + " to the surface. The run is won!"
				: how.name() + " has claimed " + prize + ". The run is won!", 6, 0xFFFFFF, y).bottom() + 2 * GAP;

		int columns = Math.min(party.size(), WIDTH / SEAT);
		for (int i = 0; i < party.size(); i++) {
			spdcoop.net.Messages.Party.Member m = party.get(i);
			int row = i / columns, inRow = Math.min(columns, party.size() - row * columns);
			float middle = WIDTH / 2f + (i % columns - (inRow - 1) / 2f) * SEAT, top = y + row * 34;
			Image face = PartyPortraits.Portrait.face(m);
			face.x = middle - face.width() / 2;
			face.y = top;
			PixelScene.align(face);
			add(face);
			RenderedTextBlock name = PixelScene.renderTextBlock(m.name(), 5);
			name.setPos(middle - Math.min(SEAT, name.width()) / 2, top + 17);
			PixelScene.align(name);
			add(name);
			RenderedTextBlock level = PixelScene.renderTextBlock("lv. " + m.level(), 5);
			level.hardlight(0xCCCCCC);
			level.setPos(middle - level.width() / 2, top + 24);
			PixelScene.align(level);
			add(level);
		}
		if (columns > 0) y += (party.size() + columns - 1) / columns * 34;
		next = line("The next run starts in 00 seconds.", 6, 0xCCCCCC, y);
		RedButton close = new RedButton("Close") {
			@Override protected void onClick() { hide(); }
		};
		close.setRect(0, next.bottom() + GAP, WIDTH, 16);
		add(close);
		resize(WIDTH, (int) close.bottom());
	}

	private RenderedTextBlock line(String words, int size, int colour, float y) {
		RenderedTextBlock t = PixelScene.renderTextBlock(size);
		t.align(RenderedTextBlock.CENTER_ALIGN);
		t.text(words, WIDTH);
		t.hardlight(colour);
		t.setPos((WIDTH - t.width()) / 2, y);
		PixelScene.align(t);
		add(t);
		return t;
	}

	@Override
	public synchronized void update() {
		super.update();
		String now = "The next run starts in " + Math.max(0, (at - System.currentTimeMillis() + 999) / 1000) + " seconds.";
		if (!now.equals(next.text())) next.text(now);
	}
}
