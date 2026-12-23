package spdcoop.soundtrack;

import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;

public final class SoundtrackBox extends CheckBox {
	public SoundtrackBox() {
		super("Better soundtrack");
		checked(Soundtrack.on());
	}

	@Override
	protected void onClick() {
		super.onClick();
		Soundtrack.on(checked());
	}
}
