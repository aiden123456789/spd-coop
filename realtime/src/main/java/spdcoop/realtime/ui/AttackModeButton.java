package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.watabou.noosa.ColorBlock;
import spdcoop.api.AttackMode;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.RtHero;
import spdcoop.realtime.Settings;

/** Shows the attack mode, cycles it on click, and draws the weapon cooldown under it. */
public final class AttackModeButton extends StyledButton {
	public static final float WIDTH = 31, HEIGHT = 12;
	private ColorBlock barBack, bar;
	private String shown;

	public AttackModeButton() {
		super(Chrome.Type.GREY_BUTTON_TR, label(Settings.attackMode()), 6);
		shown = label(Settings.attackMode());
	}

	@Override
	protected void createChildren() {
		super.createChildren();
		barBack = new ColorBlock(1, 1, 0xFF222222);
		add(barBack);
		bar = new ColorBlock(1, 1, 0xFFFFCC33);
		add(bar);
	}

	@Override
	protected void layout() {
		super.layout();
		barBack.x = x + 2; barBack.y = y + height - 3;
		barBack.size(width - 4, 2);
		bar.x = barBack.x; bar.y = barBack.y;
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
		bar.size((width - 4) * fill, 2);
		bar.visible = barBack.visible = RealTime.active();
	}

	static String label(AttackMode mode) {
		return switch (mode) {
			case AUTO -> "AUTO";
			case MANUAL -> "MANUAL";
			case OFF -> "OFF";
		};
	}
}
