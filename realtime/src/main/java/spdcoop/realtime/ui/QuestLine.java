package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.MenuPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StatusPane;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import spdcoop.realtime.QuestLog;
import spdcoop.realtime.RealTime;

/** What to do next for the latest quest, left of the buttons at the top right. Only in a network game. */
public final class QuestLine extends Group {
	private static final int WIDEST = 100, NARROWEST = 60, GAP = 2;
	/** How often a game played alone looks at its quests, in seconds. */
	private static final float LOOKS = 0.25f;

	/** Kept outside, since a new floor puts everything on the screen anew. */
	private static final QuestSteps steps = new QuestSteps();

	private final StatusPane status;
	private final MenuPane menu;
	private RenderedTextBlock text;
	private Image empty, checked;
	private float look;

	public QuestLine(StatusPane status, MenuPane menu) {
		this.status = status;
		this.menu = menu;
	}

	@Override
	public void update() {
		super.update();
		if (RealTime.replica == null) {
			// Nothing to show, but some of what the quest page tells later can only be seen while it happens.
			hide();
			if ((look -= Game.elapsed) <= 0) {
				look = LOOKS;
				QuestLog.shown();
			}
			return;
		}
		steps.update(QuestLog.shown(), Dungeon.depth, Game.elapsed);
		if (steps.text() == null || BossHealthBar.isAssigned()) {
			hide();
			return;
		}
		// Beside the buttons, or below them where the health bar leaves no room there.
		float right = menu.left() - GAP - (Challenges.activeChallenges() > 0 ? 8 : 0);
		boolean above = status.top() < menu.top() + 20;
		float room = right - (above ? status.left() + 32 + StatusPane.hpBarMaxWidth + StatusPane.heroPaneExtraWidth + 4 : 4);
		float top = menu.top() + 3;
		if (room < NARROWEST) {
			room = right = menu.left() - GAP;
			room -= 34;
			top = menu.top() + (above ? 40 : 24);
		}
		int wide = (int) Math.min(WIDEST, room) - CheckBoxArt.WIDTH - GAP;
		if (text == null || !text.text().equals(steps.text()) || text.maxWidth() != wide) {
			if (text != null) text.killAndErase();
			text = PixelScene.renderTextBlock(6);
			text.maxWidth(wide);
			text.text(steps.text());
			text.camera = PixelScene.uiCamera;
			add(text);
		}
		if (empty == null) {
			add(empty = box(false));
			add(checked = box(true));
		}
		Words.place(text, right - text.width(), top);
		Image box = steps.done() ? checked : empty;
		box.x = PixelScene.align(text.left() - GAP - CheckBoxArt.WIDTH);
		box.y = PixelScene.align(top - 1);
		empty.visible = !steps.done();
		checked.visible = steps.done();
		text.visible = true;
		box.alpha(steps.alpha());
		text.alpha(steps.alpha());
	}

	private static Image box(boolean checked) {
		Image i = CheckBoxArt.box(checked);
		i.camera = PixelScene.uiCamera;
		return i;
	}

	private void hide() {
		if (text != null) text.visible = false;
		if (empty != null) empty.visible = checked.visible = false;
	}
}
