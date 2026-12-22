package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;
import spdcoop.net.Messages.Games.Game;
import spdcoop.net.Protocol;
import spdcoop.server.Listing;

/** The games at one address that want to be seen. */
final class WndGames extends Window {
	private static final int WIDTH = 130, ROW = 16, GAP = 2, TIMEOUT_MS = 8_000;
	/** What fits in the window. A server has a handful. */
	private static final int MOST = 8;

	private final Consumer<Game> chosen;
	private final RenderedTextBlock text;
	private boolean shown;
	/** Written by the worker, read by the drawing thread. */
	private volatile List<Game> games;
	private volatile String failed;

	WndGames(String host, int port, Consumer<Game> chosen) {
		this.chosen = chosen;
		RenderedTextBlock title = PixelScene.renderTextBlock("Games", 9);
		title.hardlight(TITLE_COLOR);
		title.setPos((WIDTH - title.width()) / 2, 2);
		add(title);
		text = PixelScene.renderTextBlock(6);
		text.maxWidth(WIDTH);
		add(text);
		say("Asking " + host + "...", title.bottom() + 2 * GAP);
		Thread t = new Thread(() -> {
			try {
				games = Listing.ask(host, port, true, TIMEOUT_MS);
			} catch (IOException e) {
				failed = WndConnecting.explain(e);
			}
		}, "net-list");
		t.setDaemon(true);
		t.start();
	}

	private void say(String what, float y) {
		text.text(what);
		text.setPos(0, y);
		resize(WIDTH, (int) Math.ceil(text.bottom() + GAP));
	}

	@Override
	public synchronized void update() {
		super.update();
		if (shown || games == null && failed == null) return;
		shown = true;
		float y = text.top();
		if (failed != null) {
			say(failed, y);
			return;
		}
		if (games.isEmpty()) {
			say("No game there wants to be listed. A private one can be joined by its address and port.", y);
			return;
		}
		text.text("");
		for (Game g : games.subList(0, Math.min(MOST, games.size()))) {
			String name = g.name().replaceAll("\\p{Cntrl}|_|\\*", " ");
			if (name.length() > Protocol.NAME_MAX) name = name.substring(0, Protocol.NAME_MAX);
			RedButton b = new RedButton(name + "  " + g.players() + "/" + g.most() + (g.locked() ? "  (password)" : ""), 7) {
				@Override protected void onClick() {
					hide();
					chosen.accept(g);
				}
			};
			b.setRect(0, y, WIDTH, ROW);
			b.enable(g.players() < g.most() && g.port() > 0 && g.port() <= 65535);
			add(b);
			y += ROW + GAP;
		}
		resize(WIDTH, (int) (y - GAP));
	}
}
