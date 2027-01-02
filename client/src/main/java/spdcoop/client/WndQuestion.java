package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ui.Component;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import spdcoop.api.MainButton;

/** One of the game's own windows, open at the host: its words and its buttons. */
final class WndQuestion extends Window {
	private static final int NARROW = 120, WIDE = 210, GAP = 2, BUTTON = 16;
	/** More buttons than this go in two columns. */
	private static final int COLUMN = 5;

	private final IntConsumer answer;

	/** What was pressed in the debug menu's windows, by their titles, so that a controller is there again when one comes back. */
	private record Pressed(int at, String label) {}
	private static final Map<String, Pressed> LAST = new HashMap<>();

	static void forget() { LAST.clear(); }

	/** Which of these was pressed the last time, or -1. What a button says may have changed by that. */
	private static int again(String title, List<String> choices) {
		Pressed p = NetGame.debugging() ? LAST.get(title) : null;
		if (p == null) return -1;
		if (p.at < choices.size() && choices.get(p.at).equals(p.label)) return p.at;
		int named = choices.indexOf(p.label);
		return named >= 0 ? named : p.at < choices.size() ? p.at : -1;
	}

	/** The one to begin on. */
	private abstract static class Again extends RedButton implements MainButton {
		Again(String label, int size) { super(label, size); }
	}

	/** {@code answer} gets the number of the button pressed, or -1 when the window is just closed. */
	WndQuestion(String prompt, List<String> choices, List<Integer> usable, IntConsumer answer) {
		this.answer = answer;
		boolean big = prompt.length() > 300 || choices.size() > COLUMN || choices.stream().anyMatch(c -> c.length() > 60);
		int width = Math.min(PixelScene.landscape() && big ? WIDE : NARROW, (int) PixelScene.uiCamera.width - 16);
		int columns = choices.size() > COLUMN && choices.stream().allMatch(c -> c.length() < 24) ? 2 : 1;

		Component words = new Component();
		float bottom = 0;
		String[] parts = prompt.isEmpty() ? new String[0] : prompt.split("\n\n", 2);
		for (int i = 0; i < parts.length; i++) {
			boolean title = i == 0 && parts.length > 1 && parts[0].length() < 60;
			RenderedTextBlock t = PixelScene.renderTextBlock(title ? 9 : 6);
			if (title) t.hardlight(TITLE_COLOR);
			t.text(parts[i], width);
			t.setPos(0, bottom + (i > 0 ? 2 * GAP : 0));
			words.add(t);
			bottom = t.bottom();
		}
		words.setSize(width, bottom);

		String title = prompt.split("\n\n", 2)[0];
		int again = again(title, choices);
		List<RedButton> buttons = new ArrayList<>();
		int cell = (width - (columns - 1) * GAP) / columns;
		float rows = 0;
		for (int i = 0; i < choices.size(); i++) {
			int n = i;
			int size = choices.get(i).length() > 24 ? 6 : 9;
			Runnable press = () -> {
				if (NetGame.debugging()) LAST.put(title, new Pressed(n, choices.get(n)));
				hide();
				answer.accept(n);
			};
			RedButton b = i == again ? new Again(choices.get(i), size) {
				@Override protected void onClick() { press.run(); }
			} : new RedButton(choices.get(i), size) {
				@Override protected void onClick() { press.run(); }
			};
			b.multiline = true;
			b.setSize(cell, BUTTON);
			b.setSize(cell, Math.max(BUTTON, b.reqHeight() + 2));
			b.enable(usable.contains(i));
			buttons.add(b);
			if (i % columns == 0) rows += b.height() + GAP;
		}

		// The words scroll when they and the buttons do not fit on the screen together.
		float room = Math.max(40, PixelScene.uiCamera.height - 20 - rows);
		float y = Math.min(bottom, room);
		if (bottom > room) {
			ScrollPane pane = new ScrollPane(words);
			add(pane);
			resize(width, (int) (y + rows));
			pane.setRect(0, 0, width, y);
		} else {
			add(words);
		}
		if (bottom > 0 && !buttons.isEmpty()) y += GAP;
		for (int i = 0; i < buttons.size(); i++) {
			RedButton b = buttons.get(i);
			add(b);
			b.setPos((i % columns) * (cell + GAP), y);
			if (i % columns == columns - 1 || i == buttons.size() - 1) y += b.height() + GAP;
		}
		resize(width, (int) (buttons.isEmpty() ? y : y - GAP));
	}

	@Override
	public void onBackPressed() {
		super.onBackPressed();
		answer.accept(-1);
	}
}
