package spdcoop.client.split;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.input.ControllerHandler;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.audio.Music;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import org.lwjgl.openal.AL10;
import spdcoop.api.LocalPads;
import spdcoop.client.NetGame;
import spdcoop.client.mixin.MembersAccess;

/** The window of a second, third or fourth player on this computer: goes straight into the game, and closes when its player leaves it. */
public final class Guest {
	private static final CountDownLatch JOIN = new CountDownLatch(1);
	private static volatile LocalPads.Pad pad;
	private static volatile boolean front = true;
	private static volatile Panes.Pane pane;
	private static boolean focused, listening, begun;
	private static boolean silent;

	private Guest() {}

	private static String told(String what) {
		String s = System.getenv(what);
		return s == null ? "" : s;
	}

	public static String name() { return told(Splitscreen.NAME); }
	public static String password() { return told(Splitscreen.PASSWORD); }
	public static HeroClass hero() { return HeroClass.valueOf(told(Splitscreen.HERO)); }
	public static String host() { return told(Splitscreen.HOST).substring(0, told(Splitscreen.HOST).lastIndexOf(':')); }
	public static int port() { return Integer.parseInt(told(Splitscreen.HOST).substring(told(Splitscreen.HOST).lastIndexOf(':') + 1)); }

	/** Before the game looks for controllers. */
	public static void prepare() {
		if (listening) return;
		listening = true;
		LocalPads.handed = () -> pad;
		LocalPads.front = () -> front;
		LocalPads.shake = (id, strength, ms) -> tell(Splitscreen.SHAKE + strength + " " + ms);
		pane = Panes.Pane.read(System.getProperty(Splitscreen.PROPERTY));
		SplitWindow.in(Long.getLong(Splitscreen.INSIDE, 0));
		Thread t = new Thread(Guest::listen, "split-input");
		t.setDaemon(true);
		t.start();
	}

	private static void listen() {
		try (BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
			for (String line; (line = in.readLine()) != null; ) {
				if (line.equals(Splitscreen.JOIN)) JOIN.countDown();
				else if (line.startsWith(Splitscreen.PAD)) pad = PadLine.read(line.substring(Splitscreen.PAD.length()));
				else if (line.startsWith(Splitscreen.PANE)) pane = Panes.Pane.read(line.substring(Splitscreen.PANE.length()));
				else if (line.startsWith(Splitscreen.FRONT)) front = line.endsWith("1");
			}
		} catch (IOException | RuntimeException e) {
			e.printStackTrace();
		}
		// The first player's window has closed, or wants this one gone. Settings are written as they change, so nothing is lost.
		Runtime.getRuntime().halt(0);
	}

	/** Blocks until the first player is in the lobby. */
	public static void awaitFirst() throws IOException {
		try {
			JOIN.await();
		} catch (InterruptedException e) {
			throw new IOException("Cancelled");
		}
	}

	/** This window's game plays a sound, which the first window does for it. */
	public static void sound(Object id, float left, float right, float pitch) {
		if (id instanceof String s) tell(Splitscreen.SOUND + left + " " + right + " " + pitch + " " + s);
	}

	private static void tell(String what) { System.out.println(Splitscreen.TOLD + what); }

	/** Whether the title screen is to go on into the game. Only the first time. */
	public static boolean begins() {
		boolean first = !begun;
		begun = true;
		return first;
	}

	private static final int AGAIN = 30;
	private static int drawn;
	private static Panes.Pane placed;
	private static LocalPads.Pad seen;

	/** Called on every frame. */
	public static void frame() {
		if (pane != placed) {
			SplitWindow.place(placed = pane);
		}
		if (drawn < AGAIN && (++drawn == 3 || drawn == AGAIN)) SplitWindow.again();
		SplitWindow.front(front);
		if (SplitWindow.focused() != focused) tell(Splitscreen.FOCUS + ((focused = !focused) ? 1 : 0));
		// The player has nothing but the controller, so its buttons and frames show from the beginning.
		LocalPads.Pad now = pad;
		if (now != null && seen == null) ControllerHandler.controllerActive = true;
		seen = now;
		if (Music.INSTANCE.isEnabled()) Music.INSTANCE.enable(false);
		// Whatever does not go through sound() is not to be heard either.
		if (!silent) AL10.alListenerf(AL10.AL_GAIN, 0);
		silent = true;
		if (begun && !Game.switchingScene() && !NetGame.active() && Game.scene() instanceof TitleScene t && !anyWindow(t)) Gdx.app.exit();
	}

	private static boolean anyWindow(TitleScene t) {
		for (Gizmo g : ((MembersAccess) t).spdcoop$all()) if (g instanceof Window) return true;
		return false;
	}
}
