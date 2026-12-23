package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTabbed;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTextInput;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.GameSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import spdcoop.api.Difficulty;
import spdcoop.net.Protocol;
import spdcoop.realtime.Settings;
import spdcoop.server.RunSave;
import spdcoop.server.ServerMain;
import spdcoop.server.ws.WsConnection;

/**
 * Hosting or joining a game, on two tabs. Join lists the games joined before, which one press joins
 * again, and a new address to type in. Host says who may join, at what difficulty, on what port and
 * password, and whether the game goes on or starts anew. Fields are typed into where they are shown,
 * and only one of them is ever being typed into.
 */
public final class WndMultiplayer extends WndTabbed {
	private static final int WIDTH = 200, GAP = 2, FIELD = 14, ROW = 20, LINE = 16;
	static final String NAME = "spdcoop_name", CLASS = "spdcoop_class", ADDRESS = "spdcoop_address",
			PORT = "spdcoop_port", OPEN = "spdcoop_open", LISTED = "spdcoop_listed";
	/** Kept while the game runs, never written to disk. */
	private static String password = "";
	private static final Consumer<String> PORT_SET = v -> {
		try {
			int p = Integer.parseInt(v);
			if (p >= 1024 && p <= 65535) GameSettings.put(PORT, p);
		} catch (NumberFormatException e) {
			// keep the old one
		}
	};

	private final FieldBox.Fields fields = new FieldBox.Fields();
	private final Component joinPage = new Component(), hostPage = new Component();
	private final FieldBox nameBox;
	private FieldBox addressBox, portBox, passBox, portBoxHost;
	private Tab joinTab, hostTab;
	private RedButton local, anyone, listedBtn, easy, normal;
	private RenderedTextBlock note;
	private String saved;

	public WndMultiplayer() {
		RenderedTextBlock title = PixelScene.renderTextBlock("Multiplayer", 9);
		title.hardlight(TITLE_COLOR);
		title.setPos((WIDTH - title.width()) / 2, 2);
		add(title);
		float top = title.bottom() + GAP;

		nameBox = new FieldBox(fields, "Name", WndMultiplayer::name, Protocol.NAME_MAX, v -> GameSettings.put(NAME, v));
		nameBox.setRect(0, top, 116, FIELD);
		add(nameBox);
		HeroBox hero = new HeroBox();
		hero.setRect(118, top, 82, FIELD);
		add(hero);
		top += FIELD + GAP;

		add(joinPage);
		add(hostPage);
		float joinBottom = buildJoin(top);
		float hostBottom = buildHost(top);
		// A page that is not drawn also must not take presses: hidden means no drawing and no input.
		hostPage.visible = hostPage.active = false;

		joinTab = add(new LabeledTab("Join"));
		hostTab = add(new LabeledTab("Host"));
		select(joinTab);

		resize(WIDTH, (int) Math.max(joinBottom, hostBottom));
		layoutTabs();
	}

	/** The Join page: games remembered, then a new address to type in. Returns where the page ends. */
	private float buildJoin(float top) {
		float y = top;
		Divider recent = new Divider("Recent Games");
		recent.setRect(0, y, WIDTH, recent.height());
		joinPage.add(recent);
		y += recent.height() + GAP;

		List<RememberedGames.Game> games = RememberedGames.all();
		if (games.isEmpty()) {
			RenderedTextBlock none = PixelScene.renderTextBlock(6);
			none.setHightlighting(false);
			none.hardlight(0x888888);
			none.text("Games you join are kept here, so one press joins them again.", WIDTH - 6);
			none.setPos(3, y);
			PixelScene.align(none);
			joinPage.add(none);
			y += none.height() + GAP;
		}
		for (RememberedGames.Game g : games.subList(0, Math.min(4, games.size()))) {
			Row row = new Row(g);
			row.setRect(0, y, WIDTH - 40, ROW);
			joinPage.add(row);
			RenderedTextBlock when = PixelScene.renderTextBlock(RememberedGames.playedWhen(g.lastPlayed()), 6);
			when.setHightlighting(false);
			when.hardlight(0xDDDDDD);
			when.setPos(WIDTH - 42 - when.width(), y + (ROW - when.height()) / 2f);
			PixelScene.align(when);
			joinPage.add(when);
			RedButton edit = new RedButton("Edit", 6) {
				@Override protected void onClick() { edit(g); }
			};
			edit.setRect(WIDTH - 40, y + (ROW - 16) / 2f, 40, 16);
			joinPage.add(edit);
			y += ROW + GAP;
		}

		Divider fresh = new Divider("New Address");
		fresh.setRect(0, y, WIDTH, fresh.height());
		joinPage.add(fresh);
		y += fresh.height() + GAP;

		addressBox = new FieldBox(fields, "Address", WndMultiplayer::hostOnly, 100, v -> GameSettings.put(ADDRESS, v));
		addressBox.setRect(0, y, 80, FIELD);
		joinPage.add(addressBox);
		portBox = new FieldBox(fields, "Port", () -> Integer.toString(port()), 5, PORT_SET);
		portBox.setRect(82, y, 40, FIELD);
		joinPage.add(portBox);
		RedButton join = new RedButton("Join", 6) {
			@Override protected void onClick() { joinNew(); }
		};
		join.setRect(124, y, 28, FIELD);
		joinPage.add(join);
		RedButton list = new RedButton("List Games", 6) {
			@Override protected void onClick() { look(); }
		};
		list.setRect(154, y, 46, FIELD);
		joinPage.add(list);
		return y + FIELD;
	}

	/** The Host page: who may join, at what difficulty, on what port and password, and how it goes on. */
	private float buildHost(float top) {
		float y = top;
		Divider yours = new Divider("Your Game");
		yours.setRect(0, y, WIDTH, yours.height());
		hostPage.add(yours);
		y += yours.height() + GAP;

		hostPage.add(label("Who Can Join", 2, y));
		local = choice("This Computer", 48, y, 52, () -> GameSettings.put(OPEN, false));
		anyone = choice("Anyone", 102, y, 30, () -> { GameSettings.put(OPEN, true); GameSettings.put(LISTED, false); });
		listedBtn = choice("Anyone, Listed", 134, y, 64, () -> { GameSettings.put(OPEN, true); GameSettings.put(LISTED, true); });
		y += LINE + GAP;

		hostPage.add(label("Difficulty", 2, y));
		easy = choice("Easy", 46, y, 74, () -> Settings.chooseDifficulty(Difficulty.EASY));
		normal = choice("Normal", 122, y, 74, () -> Settings.chooseDifficulty(Difficulty.NORMAL));
		y += LINE + GAP;

		portBoxHost = new FieldBox(fields, "Port", () -> Integer.toString(port()), 5, PORT_SET);
		portBoxHost.setRect(0, y, 96, FIELD);
		hostPage.add(portBoxHost);
		passBox = new FieldBox(fields, "Password", () -> password, 64, v -> password = v, true);
		passBox.setRect(100, y, 100, FIELD);
		hostPage.add(passBox);
		y += FIELD + GAP;

		note = PixelScene.renderTextBlock(6);
		note.setHightlighting(false);
		note.hardlight(0x888888);
		refreshNote();
		note.setPos(3, y);
		PixelScene.align(note);
		hostPage.add(note);
		y += note.height() + GAP;

		saved = RunSave.summary(HostProcess.save());
		RedButton cont = new RedButton("Continue Saved Game" + (saved == null ? "" : "\n" + rearrange(saved)), 6) {
			@Override protected void onClick() { host(saved == null); }
		};
		cont.multiline = true;
		cont.setRect(0, y, 118, 20);
		hostPage.add(cont);
		RedButton start = new RedButton("Start New Game", 6) {
			@Override protected void onClick() { host(true); }
		};
		start.setRect(120, y, 78, 20);
		hostPage.add(start);
		y += 20;

		refreshChoices();
		return y;
	}

	/** One remembered game: pressing it joins, with its name and address shown and Edit beside it. */
	private final class Row extends Button {
		private final RememberedGames.Game game;
		private final RenderedTextBlock name, addr;

		Row(RememberedGames.Game g) {
			game = g;
			name = PixelScene.renderTextBlock(g.name().isEmpty() ? g.address() : g.name(), 6);
			name.setHightlighting(false);
			name.hardlight(0xFFFFFF);
			addr = PixelScene.renderTextBlock(g.address(), 6);
			addr.setHightlighting(false);
			addr.hardlight(0xAAAAAA);
			add(name);
			add(addr);
		}

		@Override protected void onClick() { join(game.host(), game.port(), game.name()); }

		@Override protected void layout() {
			super.layout();
			name.setPos(x + 3, y + 1);
			PixelScene.align(name);
			addr.setPos(x + 3, name.bottom() + 1);
			PixelScene.align(addr);
		}
	}

	private static RenderedTextBlock label(String what, float x, float y) {
		RenderedTextBlock t = PixelScene.renderTextBlock(what, 6);
		t.setHightlighting(false);
		t.hardlight(0xAAAAAA);
		t.setPos(x, y + (LINE - t.height()) / 2f);
		PixelScene.align(t);
		return t;
	}

	private RedButton choice(String what, float x, float y, float w, Runnable pick) {
		RedButton b = new RedButton(what, 6) {
			@Override protected void onClick() {
				pick.run();
				refreshChoices();
				refreshNote();
			}
		};
		b.setRect(x, y, w, LINE);
		hostPage.add(b);
		return b;
	}

	private void refreshChoices() {
		boolean open = open(), listed = listed();
		color(local, !open);
		color(anyone, open && !listed);
		color(listedBtn, open && listed);
		boolean easyNow = Settings.chosenDifficulty() == Difficulty.EASY;
		color(easy, easyNow);
		color(normal, !easyNow);
	}

	private static void color(RedButton b, boolean on) { b.textColor(on ? TITLE_COLOR : 0xFFFFFF); }

	private void refreshNote() {
		String what;
		if (!open()) {
			what = "Hosting for this computer only, port " + port() + ".";
		} else {
			List<String> at = HostProcess.addresses();
			what = at.isEmpty() ? "Hosting on port " + port() + "."
					: "Others join at " + String.join(" or ", at) + ", port " + port() + ".";
		}
		note.text(what, WIDTH - 6);
	}

	/** "Ann, Bob - floor 4" as "Floor 4: Ann, Bob", for the button that goes on with it. */
	private static String rearrange(String saved) {
		int dash = saved.indexOf(" - floor ");
		return dash < 0 ? saved : "Floor " + saved.substring(dash + 9) + ": " + saved.substring(0, dash);
	}

	@Override
	protected void onClick(Tab tab) {
		fields.stop();
		refreshAll();
		joinPage.visible = joinPage.active = tab == joinTab;
		hostPage.visible = hostPage.active = tab == hostTab;
		super.onClick(tab);
	}

	private void refreshAll() {
		nameBox.refresh();
		addressBox.refresh();
		portBox.refresh();
		if (portBoxHost != null) portBoxHost.refresh();
		passBox.refresh();
	}

	private void edit(RememberedGames.Game g) {
		ShatteredPixelDungeon.scene().addToFront(new WndEditGame(g, this::reopen));
	}

	/** The list has changed under the window; open it again so the change is seen. */
	private void reopen() {
		hide();
		ShatteredPixelDungeon.scene().addToFront(new WndMultiplayer());
	}

	private void joinNew() {
		String host = hostOnly();
		if (host.isEmpty()) {
			ShatteredPixelDungeon.scene().addToFront(new WndMessage("Enter an address like 192.168.1.20."));
			return;
		}
		join(host, port(), "");
	}

	private void join(String host, int port, String name) {
		fields.stop();
		hide();
		connecting("Connecting...", host, port, name);
	}

	private static void connecting(String message, String host, int port, String name) {
		ShatteredPixelDungeon.scene().addToFront(new WndConnecting(message,
				new Arrival(() -> WsConnection.connect(host, port, 10_000), name(), password, heroClass(), List.of()),
				() -> askPassword(host, port, name),
				() -> RememberedGames.played(name, host, port)));
	}

	private static void askPassword(String host, int port, String name) {
		ShatteredPixelDungeon.scene().addToFront(new WndTextInput("Password", null, password, 64, false, "Join", "Cancel") {
			@Override public void onSelect(boolean ok, String text) {
				if (!ok) return;
				password = text.strip();
				connecting("Connecting...", host, port, name);
			}
		});
	}

	/** Shows which games are at the address and port, and joins the one that is chosen. */
	private void look() {
		String host = hostOnly();
		if (host.isEmpty()) {
			ShatteredPixelDungeon.scene().addToFront(new WndMessage("Enter an address like 192.168.1.20."));
			return;
		}
		int port = port();
		ShatteredPixelDungeon.scene().addToFront(new WndGames(host, port, g -> {
			if (!g.locked()) join(host, port, g.name());
			else ShatteredPixelDungeon.scene().addToFront(new WndTextInput("Password", null, password, 64, false, "Join", "Cancel") {
				@Override public void onSelect(boolean ok, String text) {
					if (!ok) return;
					password = text.strip();
					join(host, port, g.name());
				}
			});
		}));
	}

	private void host(boolean fresh) {
		fields.stop();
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
		hide();
		ShatteredPixelDungeon.scene().addToFront(new WndConnecting("Starting the game...",
				new Arrival(() -> WsConnection.connect("127.0.0.1", HostProcess.start(port, pass, open, room, fresh), 10_000),
						name(), pass, heroClass(), greetings),
				null, null));
	}

	@Override
	public void hide() {
		fields.stop();
		super.hide();
	}

	@Override
	public void destroy() {
		fields.stop();
		super.destroy();
	}

	private static String name() { return GameSettings.getString(NAME, "Player"); }
	private static int port() { return GameSettings.getInt(PORT, ServerMain.DEFAULT_PORT); }
	private static boolean open() { return GameSettings.getBoolean(OPEN, false); }
	/** Whether a game that others can reach also tells them that it is there. */
	private static boolean listed() { return GameSettings.getBoolean(LISTED, false); }
	private static String address() { return GameSettings.getString(ADDRESS, "localhost"); }
	/** The address as it was typed in, without a port an older version may have left in it. */
	private static String hostOnly() {
		String a = address().strip();
		int colon = a.lastIndexOf(':');
		return colon > 0 && a.indexOf(':') == colon ? a.substring(0, colon) : a;
	}

	static HeroClass heroClass() {
		String saved = GameSettings.getString(CLASS, HeroClass.WARRIOR.name());
		for (HeroClass c : HeroClass.values()) if (c.name().equals(saved)) return c;
		return HeroClass.WARRIOR;
	}
}