package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import spdcoop.net.Protocol;

/** Renames a remembered game, moves it to a new address, or forgets it altogether. */
final class WndEditGame extends Window {
	private static final int WIDTH = 150, GAP = 2, FIELD = 14, BUTTON = 16;
	private final FieldBox.Fields fields = new FieldBox.Fields();
	private final Runnable changed;
	private String name, host;
	private int port;

	WndEditGame(RememberedGames.Game game, Runnable changed) {
		this.changed = changed;
		name = game.name();
		host = game.host();
		port = game.port();

		RenderedTextBlock title = PixelScene.renderTextBlock("Edit Game", 9);
		title.hardlight(TITLE_COLOR);
		title.setPos((WIDTH - title.width()) / 2, 2);
		add(title);
		float y = title.bottom() + GAP;

		FieldBox nameBox = new FieldBox(fields, "Name", () -> name, Protocol.NAME_MAX, v -> name = v);
		nameBox.setRect(0, y, WIDTH, FIELD);
		add(nameBox);
		y += FIELD + GAP;

		FieldBox addressBox = new FieldBox(fields, "Address", () -> host, 100, v -> host = v);
		addressBox.setRect(0, y, 98, FIELD);
		add(addressBox);
		FieldBox portBox = new FieldBox(fields, "Port", () -> Integer.toString(port), 5, v -> {
			try {
				int p = Integer.parseInt(v);
				if (p >= 1 && p <= 65535) port = p;
			} catch (NumberFormatException e) {
				// keep the old one
			}
		});
		portBox.setRect(100, y, 50, FIELD);
		add(portBox);
		y += FIELD + GAP;

		RedButton save = new RedButton("Save", 7) {
			@Override protected void onClick() {
				if (host.isEmpty()) {
					ShatteredPixelDungeon.scene().addToFront(new WndMessage("Enter an address like 192.168.1.20."));
					return;
				}
				if (port < 1 || port > 65535) {
					ShatteredPixelDungeon.scene().addToFront(new WndMessage("Enter a port from 1 to 65535."));
					return;
				}
				RememberedGames.rename(game, name, host, port);
				fields.stop();
				changed.run();
				hide();
			}
		};
		save.setRect(0, y, (WIDTH - GAP) / 2, BUTTON);
		add(save);
		RedButton cancel = new RedButton("Cancel", 7) {
			@Override protected void onClick() {
				fields.stop();
				hide();
			}
		};
		cancel.setRect(save.right() + GAP, y, WIDTH - save.right() - GAP, BUTTON);
		add(cancel);
		y += BUTTON + GAP;

		RedButton forget = new RedButton("Forget This Game", 7) {
			@Override protected void onClick() {
				RememberedGames.forget(game.host(), game.port());
				fields.stop();
				changed.run();
				hide();
			}
		};
		forget.setRect(0, y, WIDTH, BUTTON);
		add(forget);
		y += BUTTON;

		resize(WIDTH, (int) y);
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
}