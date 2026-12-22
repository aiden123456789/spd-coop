package spdcoop.client;

import spdcoop.server.RunSave;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTextInput;
import com.watabou.utils.GameSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import spdcoop.api.Difficulty;
import spdcoop.net.Protocol;
import spdcoop.realtime.Settings;
import spdcoop.server.ServerMain;
import spdcoop.server.ws.WsConnection;

/** Everything needed to host or join, on one window of plain buttons, so a pad can use it too. */
public final class WndMultiplayer extends Window {
	private static final int WIDTH = 130, ROW = 16, GAP = 2;
	private static final String NAME = "spdcoop_name", CLASS = "spdcoop_class", ADDRESS = "spdcoop_address",
			PORT = "spdcoop_port", OPEN = "spdcoop_open", LISTED = "spdcoop_listed";
	/** Kept while the game runs, never written to disk. */
	private static String password = "";

	private float y;

	public WndMultiplayer() {
		RenderedTextBlock title = PixelScene.renderTextBlock("Multiplayer", 9);
		title.hardlight(TITLE_COLOR);
		title.setPos((WIDTH - title.width()) / 2, 2);
		add(title);
		y = title.bottom() + 2 * GAP;

		text("Name", WndMultiplayer::name, Protocol.NAME_MAX, v -> GameSettings.put(NAME, v));
		row(() -> "Hero: " + heroClass().title(), b -> {
			HeroClass[] all = HeroClass.values();
			GameSettings.put(CLASS, all[(heroClass().ordinal() + 1) % all.length].name());
		});
		text("Password", () -> password, 64, v -> password = v);
		y += GAP;
		text("Port", () -> Integer.toString(port()), 5, v -> {
			try {
				int p = Integer.parseInt(v);
				if (p >= 1024 && p <= 65535) GameSettings.put(PORT, p);
			} catch (NumberFormatException e) {
				// keep the old one
			}
		});
		row(() -> "Players: " + (!open() ? "this computer only" : listed() ? "any computer, listed" : "any computer"), b -> {
			boolean open = open(), listed = listed();
			GameSettings.put(OPEN, !open || !listed);
			GameSettings.put(LISTED, open && !listed);
		});
		row(() -> "Difficulty: " + (Settings.chosenDifficulty() == Difficulty.EASY ? "easy" : "normal"), b ->
				Settings.chooseDifficulty(Settings.chosenDifficulty() == Difficulty.EASY ? Difficulty.NORMAL : Difficulty.EASY));
		row(() -> "Host game", b -> chooseRun());
		y += GAP;
		text("Address", WndMultiplayer::address, 100, v -> GameSettings.put(ADDRESS, v));
		RedButton join = new RedButton("Join game", 7) {
			@Override protected void onClick() { join(); }
		};
		join.setRect(0, y, (WIDTH - GAP) / 2, ROW);
		add(join);
		RedButton look = new RedButton("List games", 7) {
			@Override protected void onClick() { look(); }
		};
		look.setRect(join.right() + GAP, y, WIDTH - join.right() - GAP, ROW);
		add(look);
		y += ROW + GAP;
		resize(WIDTH, (int) (y - GAP));
	}

	private void row(Supplier<String> label, Consumer<RedButton> action) {
		RedButton b = new RedButton(label.get(), 7) {
			@Override protected void onClick() {
				action.accept(this);
				if (WndMultiplayer.this.parent != null) text(label.get()); // Host and Join close the window
			}
		};
		b.setRect(0, y, WIDTH, ROW);
		add(b);
		y += ROW + GAP;
	}

	private void text(String what, Supplier<String> value, int max, Consumer<String> set) {
		Supplier<String> label = () -> {
			String v = value.get();
			return what + ": " + (v.isEmpty() ? "(none)" : what.equals("Password") ? "*".repeat(Math.min(8, v.length())) : v);
		};
		row(label, b -> ShatteredPixelDungeon.scene().addToFront(new WndTextInput(what, null, value.get(), max, false, "OK", "Cancel") {
			@Override public void onSelect(boolean ok, String text) {
				if (!ok) return;
				set.accept(text.strip());
				b.text(label.get());
			}
		}));
	}

	private static String name() { return GameSettings.getString(NAME, "Player"); }
	private static int port() { return GameSettings.getInt(PORT, ServerMain.DEFAULT_PORT); }
	private static boolean open() { return GameSettings.getBoolean(OPEN, false); }
	/** Whether a game that others can reach also tells them that it is there. */
	private static boolean listed() { return GameSettings.getBoolean(LISTED, false); }
	private static String address() { return GameSettings.getString(ADDRESS, "localhost"); }

	static HeroClass heroClass() {
		String saved = GameSettings.getString(CLASS, HeroClass.WARRIOR.name());
		for (HeroClass c : HeroClass.values()) if (c.name().equals(saved)) return c;
		return HeroClass.WARRIOR;
	}

	/** Hosting goes on with the last run or replaces it, and which of them is the player's choice. */
	private void chooseRun() {
		String saved = RunSave.summary(HostProcess.save());
		if (saved == null) {
			host(true);
			return;
		}
		ShatteredPixelDungeon.scene().addToFront(new WndOptions("Saved game", saved + "\n\nPlayers get their heroes back by joining under the same name. A new game replaces this one.",
				"Continue", "Start a new game", "Cancel") {
			@Override protected void onSelect(int i) {
				if (i < 2) host(i == 1);
			}
		});
	}

	private void host(boolean fresh) {
		int port = port();
		boolean open = open();
		String pass = password;
		String room = open && listed() ? name() + "'s game" : "";
		List<String> greetings = new ArrayList<>();
		if (open) {
			List<String> at = HostProcess.addresses();
			greetings.add(at.isEmpty() ? "Hosting on port " + port + "." : "Others can join at " + String.join(" or ", at) + ", port " + port + ".");
			if (pass.isEmpty()) greetings.add("No password is set: anyone who can reach this computer can join.");
		} else {
			greetings.add("Hosting for this computer only, port " + port + ".");
		}
		connect("Starting the game...", () -> WsConnection.connect("127.0.0.1", HostProcess.start(port, pass, open, room, fresh), 10_000), greetings);
	}

	private void join() {
		Address a = where();
		if (a != null) join(a.host, a.port);
	}

	private void join(String host, int port) {
		connect("Connecting...", () -> WsConnection.connect(host, port, 10_000), List.of());
	}

	/** Shows which games are at the address, and joins the one that is chosen. */
	private void look() {
		Address a = where();
		if (a != null) ShatteredPixelDungeon.scene().addToFront(new WndGames(a.host, a.port, g -> {
			if (!g.locked()) join(a.host, g.port());
			else ShatteredPixelDungeon.scene().addToFront(new WndTextInput("Password", null, password, 64, false, "Join", "Cancel") {
				@Override public void onSelect(boolean ok, String text) {
					if (!ok) return;
					password = text.strip();
					join(a.host, g.port());
				}
			});
		}));
	}

	private record Address(String host, int port) {}

	/** The address as it was typed in, or null after saying that it is none. */
	private static Address where() {
		String a = address();
		String host = a;
		int port = ServerMain.DEFAULT_PORT;
		int colon = a.lastIndexOf(':');
		if (colon > 0 && a.indexOf(':') == colon) {
			host = a.substring(0, colon);
			try {
				port = Integer.parseInt(a.substring(colon + 1));
			} catch (NumberFormatException e) {
				port = -1;
			}
		}
		if (host.isEmpty() || port < 1 || port > 65535) {
			ShatteredPixelDungeon.scene().addToFront(new WndMessage("Enter an address like 192.168.1.20 or 192.168.1.20:25570."));
			return null;
		}
		return new Address(host, port);
	}

	private void connect(String message, Arrival.Connector how, List<String> greetings) {
		hide();
		ShatteredPixelDungeon.scene().addToFront(new WndConnecting(message, new Arrival(how, name(), password, heroClass(), greetings)));
	}
}
