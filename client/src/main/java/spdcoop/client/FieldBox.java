package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.TextInput;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A field shown as a dark box with its label and value inside, that turns into a text box when it is
 * pressed. Only one field is ever being typed into at a time, which {@link Fields} keeps track of.
 */
final class FieldBox extends Button {
	/** What the box being typed into tells its owner about. */
	interface Owner {
		/** Another box is about to be typed into; finish with this one first. */
		void fieldPressed(FieldBox box);
		/** This box was finished, by pressing Enter or by another box taking over. */
		void fieldFinished(FieldBox box);
	}

	private final Owner owner;
	private final String label;
	private final Supplier<String> value;
	private final Consumer<String> set;
	private final int max;
	private final boolean masked;
	private final NinePatch bg = Chrome.get(Chrome.Type.TOAST);
	private final RenderedTextBlock text;
	private TextInput field;
	private String shown = "";
	private float lastW;

	FieldBox(Owner owner, String label, Supplier<String> value, int max, Consumer<String> set) {
		this(owner, label, value, max, set, false);
	}

	FieldBox(Owner owner, String label, Supplier<String> value, int max, Consumer<String> set, boolean masked) {
		this.owner = owner;
		this.label = label;
		this.value = value;
		this.max = max;
		this.set = set;
		this.masked = masked;
		text = PixelScene.renderTextBlock(6);
		text.setHightlighting(false);
		text.hardlight(0xCCCCCC);
		addToBack(bg);
		add(text);
		refresh();
	}

	/** Shows the value again, as it is now; a masked one shows stars instead of itself. */
	void refresh() {
		String v = value.get();
		shown = label + ": " + (v.isEmpty() ? "None" : masked ? "*".repeat(Math.min(8, v.length())) : v);
		updateText();
	}

	@Override
	protected void onClick() {
		if (field == null) owner.fieldPressed(this);
	}

	/** Turns the box into a text box. Called by its owner, never by the box itself. */
	void beginEdit() {
		if (field != null) return;
		text.visible = false;
		field = new TextInput(Chrome.get(Chrome.Type.TOAST_WHITE), false, (int) PixelScene.uiCamera.zoom * 6) {
			@Override public void enterPressed() {
				endEdit();
				owner.fieldFinished(FieldBox.this);
			}
			@Override public void onChanged() {
				set.accept(getText().strip());
			}
		};
		field.setMaxLength(max);
		field.setText(value.get());
		add(field);
		layout();
	}

	/** Turns the text box back into the dark box, with the value that was typed in. */
	void endEdit() {
		if (field == null) return;
		remove(field);
		field.destroy();
		field = null;
		text.visible = true;
		refresh();
	}

	@Override
	protected void layout() {
		super.layout();
		bg.size(width, height);
		bg.x = x;
		bg.y = y;
		if (width != lastW) updateText();
		text.setPos(x + 3, y + (height - text.height()) / 2);
		PixelScene.align(text);
		if (field != null) field.setRect(x, y, width, height);
	}

	/** The label and value, cut short with an ellipsis when the box is too narrow for them. */
	private void updateText() {
		String t = shown;
		text.text(t);
		if (text.width() > width - 6) {
			int keep = t.length();
			while (keep > 0) {
				keep--;
				text.text(t.substring(0, keep) + "...");
				if (text.width() <= width - 6) break;
			}
			if (text.width() > width - 6) text.text("...");
		}
		lastW = width;
	}

	/** Keeps track of the one field box being typed into, so that only one text box is live at a time. */
	static final class Fields implements Owner {
		private FieldBox live;

		@Override public void fieldPressed(FieldBox box) {
			if (live != null && live != box) live.endEdit();
			if (live != box) {
				live = box;
				box.beginEdit();
			}
		}

		@Override public void fieldFinished(FieldBox box) {
			if (live == box) live = null;
		}

		/** Finishes whatever is being typed into, if anything is. */
		void stop() {
			if (live != null) {
				live.endEdit();
				live = null;
			}
		}
	}
}