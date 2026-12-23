package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.watabou.noosa.BitmapText;
import spdcoop.base.ui.UpdateCheck;
import spdcoop.base.ui.WndMods;

/** The "N Mods Installed" line on the title screen: plain text that opens the Mods window. */
public final class ModsButton extends Button {
	private final BitmapText text;
	private int seen = UpdateCheck.changed();

	/** Called when a background check finishes, so the title screen can lay itself out again. */
	public Runnable onChanged;

	public ModsButton(String words) {
		text = new BitmapText(words, PixelScene.pixelFont);
		text.measure();
		text.hardlight(0x888888);
		add(text);
	}

	public float textWidth() { return text.width(); }

	public float textHeight() { return text.height(); }

	@Override
	protected void layout() {
		super.layout();
		text.x = x;
		text.y = y;
	}

	@Override
	public void update() {
		super.update();
		if (onChanged != null && UpdateCheck.changed() != seen) {
			seen = UpdateCheck.changed();
			onChanged.run();
		}
	}

	@Override
	protected void onClick() { ShatteredPixelDungeon.scene().addToFront(new WndMods()); }

	public void enable(boolean enabled) {
		// Button doesn't have enable; we can use visible instead
		visible = enabled;
	}

	public void alpha(float a) {
		// Visual has alpha, but Button might not expose it; call it on the text
		text.alpha(a);
	}
}