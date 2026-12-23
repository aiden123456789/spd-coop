package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.watabou.noosa.ColorBlock;
import spdcoop.base.ui.Rows;
import spdcoop.net.Protocol;

/** Renames a remembered game, moves it to a new address, or forgets it altogether. */
final class WndEditGame extends Window {
	private static final int ROW = 16;
	private final int wide = Rows.window();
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
		add(title);
		ColorBlock line = new ColorBlock(1, 1, 0xFF000000);
		add(line);
		float y = new Rows(wide).title(title, line).bottom() + 2;

		FieldBox nameBox = new FieldBox(fields, "Name", () -> name, Protocol.NAME_MAX, v -> name = v);
		nameBox.setRect(0, y, wide, ROW);
		add(nameBox);
		y += ROW + 1;

		int portWide = Math.min(69, wide * 2 / 5);
		FieldBox addressBox = new FieldBox(fields, "Address", () -> host, 100, v -> host = v);
		addressBox.setRect(0, y, wide - portWide - 1, ROW);
		add(addressBox);
		FieldBox portBox = new FieldBox(fields, "Port", () -> Integer.toString(port), 5, v -> {
			try {
				int p = Integer.parseInt(v);
				if (p >= 1 && p <= 65535) port = p;
			} catch (NumberFormatException e) {
				// keep the old one
			}
		});
		portBox.setRect(wide - portWide, y, portWide, ROW);
		add(portBox);
		y += ROW + 4;

		RedButton save = new RedButton("Save", 6) {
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
		save.setRect(0, y, (wide - 1) / 2f, ROW);
		add(save);
		RedButton cancel = new RedButton("Cancel", 6) {
			@Override protected void onClick() {
				fields.stop();
				hide();
			}
		};
		cancel.setRect(save.right() + 1, y, wide - save.right() - 1, ROW);
		add(cancel);
		y += ROW + 1;

		RedButton forget = new RedButton("Forget This Game", 6) {
			@Override protected void onClick() {
				RememberedGames.forget(game.host(), game.port());
				fields.stop();
				changed.run();
				hide();
			}
		};
		forget.textColor(0xFF9988);
		forget.setRect(0, y, wide, ROW);
		add(forget);
		y += ROW;

		resize(wide, (int) Math.ceil(y));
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