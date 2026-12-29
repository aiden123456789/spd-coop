package spdcoop.base.ui;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ui.Component;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** A name and a button for each thing to choose from. The chosen one is yellow. */
public final class Choice extends Component {
	/** Room for the name beside the buttons, and its height above them where the screen is narrow. */
	private static final float LABEL = 48, ABOVE = 9;

	private final RenderedTextBlock label;
	private final RedButton[] buttons;
	private final IntSupplier chosen;

	public Choice(String name, IntSupplier chosen, IntConsumer choose, String... options) { this(PixelScene.landscape() ? 9 : 6, name, chosen, choose, options); }

	/** The same with the words on the buttons in this size. */
	public Choice(int size, String name, IntSupplier chosen, IntConsumer choose, String... options) {
		this.chosen = chosen;
		add(label = PixelScene.renderTextBlock(name, 6));
		buttons = new RedButton[options.length];
		for (int i = 0; i < options.length; i++) {
			int n = i;
			add(buttons[i] = new RedButton(options[i], size) {
				@Override
				protected void onClick() {
					choose.accept(n);
					show();
				}
			});
		}
		show();
	}

	private void show() {
		for (int i = 0; i < buttons.length; i++) buttons[i].textColor(i == chosen.getAsInt() ? Window.TITLE_COLOR : Window.WHITE);
	}

	public void enable(boolean on) {
		label.alpha(on ? 1 : 0.3f);
		for (RedButton b : buttons) b.enable(on);
	}

	/** How high it wants to be when its buttons are this high. */
	public float wanted(float button) { return PixelScene.landscape() ? button : button + ABOVE; }

	@Override
	protected void layout() {
		if (buttons == null) return;
		boolean beside = PixelScene.landscape();
		float left = beside ? LABEL : 0, top = beside ? 0 : ABOVE, each = (width - left - buttons.length + 1) / buttons.length;
		if (beside) label.maxWidth((int) LABEL - 4);
		label.setPos(x + (beside ? 2 : 0), beside ? y + (height - label.height()) / 2 : y + 2);
		PixelScene.align(label);
		for (int i = 0; i < buttons.length; i++) buttons[i].setRect(x + left + i * (each + 1), y + top, each, height - top);
	}
}
