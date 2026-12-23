package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.watabou.noosa.TextInput;
import com.watabou.noosa.ui.Component;
import java.util.List;
import java.util.function.Consumer;
import spdcoop.net.Protocol;

/** What everyone wrote, the newest at the bottom, and a field to write in. Enter sends it. */
final class ChatPane extends Component {
	private static final float FIELD = 14, GAP = 2;
	private final Consumer<String> send;
	/** Enter in an empty field, or null when that does nothing. */
	private final Runnable leave;
	private ScrollPane pane;
	private Component text;
	private TextInput field;
	private int shown = -1;

	ChatPane(Consumer<String> send, Runnable leave) {
		this.send = send;
		this.leave = leave;
		add(pane = new ScrollPane(text = new Component()));
		add(field = new TextInput(Chrome.get(Chrome.Type.TOAST_WHITE), false, (int) PixelScene.uiCamera.zoom * 7) {
			@Override public void enterPressed() {
				String line = getText().strip();
				setText("");
				if (!line.isEmpty()) ChatPane.this.send.accept(line);
				else if (ChatPane.this.leave != null) ChatPane.this.leave.run();
			}
		});
		field.setMaxLength(Protocol.CHAT_MAX);
	}

	@Override
	protected void layout() {
		field.setRect(x, y + height - FIELD, width, FIELD);
		pane.setRect(x, y, width, height - FIELD - GAP);
		fill();
	}

	/** Only once the window has its size, since the pane has a camera of its own. */
	private void fill() {
		shown = ChatLog.added();
		text.clear();
		float at = 0;
		List<String> lines = ChatLog.lines();
		if (lines.isEmpty()) lines = List.of("Nobody has written anything yet.");
		for (String line : lines) {
			RenderedTextBlock t = PixelScene.renderTextBlock(6);
			t.setHightlighting(false); // what players write is not markup
			t.text(line, (int) width - 4);
			t.setPos(2, at);
			PixelScene.align(t);
			text.add(t);
			at = t.bottom() + GAP;
		}
		text.setSize(width, at);
		pane.scrollTo(0, Math.max(0, at - pane.height()));
	}

	@Override
	public synchronized void update() {
		super.update();
		if (shown != ChatLog.added()) fill();
	}
}
