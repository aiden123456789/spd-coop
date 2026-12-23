package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import java.util.List;
import java.util.Locale;
import spdcoop.net.Messages;
import spdcoop.server.Lobby;

/** Who is there, and a word with them, before the player goes down into the dungeon. */
final class WndLobby extends Window {
	private static final int WIDTH = 150, ROW = 17, CHAT = 62, BUTTON = 16, GAP = 2;
	private final Arrival arrival;
	private final Component rows = new Component();
	private final Divider divider = new Divider("Chat");
	private final RenderedTextBlock count;
	private final ChatPane chat;
	private final RedButton enter;
	private List<Messages.Party.Member> shown;

	WndLobby(Arrival arrival) {
		this.arrival = arrival;
		RenderedTextBlock title = PixelScene.renderTextBlock("Lobby", 9);
		title.hardlight(TITLE_COLOR);
		title.setPos((WIDTH - title.width()) / 2, 1);
		add(title);
		count = PixelScene.renderTextBlock(6);
		count.setHightlighting(false);
		count.hardlight(0xAAAAAA);
		add(count);
		add(rows);
		add(divider);
		add(chat = new ChatPane(line -> arrival.send(new Messages.Chat(line)), null));
		enter = new RedButton("Enter The Dungeon", 7) {
			@Override protected void onClick() {
				enable(false);
				arrival.enter();
			}
		};
		add(enter);
		RedButton leave = new RedButton("Leave", 7) {
			@Override protected void onClick() { WndLobby.this.onBackPressed(); }
		};
		add(leave);
		float top = title.bottom() + 2 * GAP, below = top + Lobby.MAX_PLAYERS * ROW + GAP;
		rows.setPos(0, top);
		divider.setRect(0, below, WIDTH, divider.height());
		float chatTop = below + divider.height() + GAP;
		resize(WIDTH, (int) (chatTop + CHAT + GAP + BUTTON));
		chat.setRect(0, chatTop, WIDTH, CHAT);
		enter.setRect(0, chatTop + CHAT + GAP, WIDTH * 2 / 3f - GAP, BUTTON);
		leave.setRect(enter.right() + GAP, enter.top(), WIDTH - enter.right() - GAP, BUTTON);
		show(arrival.party());
		PointerEvent.clearKeyboardThisPress = false;
	}

	private void show(List<Messages.Party.Member> party) {
		shown = party;
		count.text(party.size() + " of " + Lobby.MAX_PLAYERS + " players");
		count.setPos(WIDTH - 3 - count.width(), 2);
		PixelScene.align(count);
		rows.clear();
		float y = rows.top();
		for (Messages.Party.Member m : party.subList(0, Math.min(party.size(), Lobby.MAX_PLAYERS))) {
			Image face = PartyPortraits.Portrait.face(m);
			face.x = (ROW - face.width()) / 2;
			face.y = y + (ROW - 1 - face.height()) / 2;
			PixelScene.align(face);
			rows.add(face);
			text(m.name() + (arrival.isMe(m) ? " (you)" : ""), y + 1, 0xFFFFFF);
			String is = titleCase(m.heroClass());
			text(m.heroId() == 0 ? is + ", in the lobby" : is + ", level " + m.level() + ", floor " + m.depth() + (m.alive() ? "" : ", fallen"), y + 9, 0xAAAAAA);
			y += ROW;
		}
	}

	/** "WARRIOR" as "Warrior", the way the game names classes everywhere else. */
	private static String titleCase(String cls) {
		return cls.isEmpty() ? cls : cls.substring(0, 1).toUpperCase(Locale.ROOT) + cls.substring(1).toLowerCase(Locale.ROOT);
	}

	private void text(String what, float y, int colour) {
		RenderedTextBlock t = PixelScene.renderTextBlock(6);
		t.setHightlighting(false);
		t.text(what);
		t.hardlight(colour);
		t.setPos(ROW + 3, y);
		PixelScene.align(t);
		rows.add(t);
	}

	@Override
	public synchronized void update() {
		super.update();
		if (arrival.update()) WndConnecting.failed(this, arrival);
		else if (!arrival.party().equals(shown)) show(arrival.party());
	}

	@Override
	public void onBackPressed() {
		arrival.giveUp();
		super.onBackPressed();
	}
}
