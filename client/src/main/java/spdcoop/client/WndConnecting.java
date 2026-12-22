package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.watabou.noosa.Game;
import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import spdcoop.net.Codec;
import spdcoop.net.Message;
import spdcoop.net.Messages;
import spdcoop.net.Protocol;
import spdcoop.server.ws.WsConnection;

/**
 * Connects in the background and waits for the host's first snapshot, then hands the connection to
 * {@link NetGame}. Closing the window gives up.
 */
final class WndConnecting extends Window {
	interface Connector { WsConnection connect() throws IOException; }

	private static final int WIDTH = 120;
	private static final long ANSWER_MS = 15_000;

	private final HeroClass cls;
	private final List<String> greetings;
	private final Thread worker;
	private boolean done;
	private int playerId, heroId;
	private boolean welcomed;
	private long since;
	/** Written by the worker, read by the drawing thread. */
	private volatile WsConnection conn;
	private volatile String failed;
	private volatile boolean givenUp;

	WndConnecting(String message, Connector how, String name, String password, HeroClass cls, List<String> greetings) {
		this.cls = cls;
		this.greetings = greetings;
		RenderedTextBlock text = PixelScene.renderTextBlock(message, 8);
		text.setPos((WIDTH - text.width()) / 2, 4);
		add(text);
		RedButton cancel = new RedButton("Cancel") {
			@Override protected void onClick() { onBackPressed(); }
		};
		cancel.setRect(0, text.bottom() + 6, WIDTH, 16);
		add(cancel);
		resize(WIDTH, (int) cancel.bottom());

		String token = Identity.token();
		worker = new Thread(() -> {
			try {
				WsConnection c = how.connect();
				c.send(Codec.encode(new Messages.Hello(Protocol.VERSION, Game.version, name, password, cls.name(), token)));
				conn = c;
				if (givenUp) c.close(1000, "cancelled");
			} catch (IOException e) {
				failed = explain(e);
			}
		}, "net-connect");
		worker.setDaemon(true);
		worker.start();
	}

	private static String explain(IOException e) {
		if (e instanceof UnknownHostException) return "There is no computer with that address.";
		if (e instanceof ConnectException) return "No game is running at that address.";
		if (e instanceof SocketTimeoutException) return "The host did not answer.";
		return e.getMessage() == null ? "Could not connect." : e.getMessage();
	}

	@Override
	public synchronized void update() {
		super.update();
		if (done) return;
		if (failed != null) {
			fail(failed);
			return;
		}
		WsConnection c = conn;
		if (c == null) return;
		if (since == 0) since = System.currentTimeMillis();
		boolean closed = c.closed();
		try {
			// One at a time: what follows the snapshot belongs to the game.
			for (byte[] b; (b = c.poll()) != null; ) {
				Message m = Codec.decode(b);
				if (m instanceof Messages.Refuse r) {
					fail(r.reason());
					return;
				}
				if (m instanceof Messages.Welcome w) {
					heroId = w.heroId();
					playerId = w.playerId();
					welcomed = true;
				} else if (m instanceof Messages.Snapshot s && welcomed) {
					done = true;
					NetGame.start(c, playerId, heroId, s, cls, new ArrayList<>(greetings));
					return;
				}
			}
		} catch (IOException | RuntimeException e) {
			Game.reportException(e);
			fail("The host's game could not be loaded.");
			return;
		}
		if (closed) fail(c.closeReason().isEmpty() ? "The host closed the connection." : c.closeReason());
		else if (System.currentTimeMillis() - since > ANSWER_MS) fail("The host did not answer.");
	}

	private void fail(String why) {
		giveUp();
		hide();
		ShatteredPixelDungeon.scene().addToFront(new WndMessage(why));
	}

	private void giveUp() {
		done = true;
		givenUp = true;
		worker.interrupt();
		if (conn != null) conn.close(1000, "cancelled");
		HostProcess.stop();
	}

	@Override
	public void onBackPressed() {
		if (!done) giveUp();
		super.onBackPressed();
	}
}
