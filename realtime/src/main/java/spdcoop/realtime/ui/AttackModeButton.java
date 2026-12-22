package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import spdcoop.api.AttackMode;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.RtHero;
import spdcoop.realtime.Settings;

/** Shows the attack mode, cycles it on click, and draws the weapon cooldown under it. */
public final class AttackModeButton extends StyledButton {
	public static final float WIDTH = 31, HEIGHT = 17;
	/** The button itself; the bar hangs from its lower edge. */
	private static final float BUTTON = HEIGHT + 1 - PaneBar.HEIGHT;
	private PaneBar bar;
	private String shown;

	public AttackModeButton() {
		super(Chrome.Type.GREY_BUTTON_TR, label(Settings.attackMode()), 6);
		shown = label(Settings.attackMode());
	}

	@Override
	protected void createChildren() {
		super.createChildren();
		bar = PaneBar.exp();
		add(bar);
	}

	@Override
	protected void layout() {
		float all = height;
		height = BUTTON;
		super.layout();
		height = all;
		bar.setRect(x, y + BUTTON - 1, width, PaneBar.HEIGHT);
	}

	@Override
	protected void onClick() {
		shown = label(Settings.nextAttackMode());
		text(shown);
	}

	/** The F6 key changed the mode. */
	public void refresh() { shown = label(Settings.attackMode()); text(shown); }

	@Override
	public void update() {
		super.update();
		// the mode can also change from the controller pad, which knows nothing about this widget
		String want = label(Settings.attackMode());
		if (!want.equals(shown)) {
			shown = want;
			text(want);
		}
		float fill = 1f;
		if (Dungeon.hero instanceof RtHero h && RealTime.active()) {
			float left = h.spdcoop$weapon().readyAt() - RealTime.world();
			fill = left <= 0 ? 1f : Math.max(0f, 1f - left / 1.5f);
		}
		bar.level(fill);
		bar.visible = RealTime.active();
	}

	static String label(AttackMode mode) {
		return switch (mode) {
			case AUTO -> "AUTO";
			case MANUAL -> "MANUAL";
			case OFF -> "OFF";
		};
	}
}
