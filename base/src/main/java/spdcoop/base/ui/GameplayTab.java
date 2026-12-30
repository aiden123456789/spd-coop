package spdcoop.base.ui;

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.GameSettings;
import java.util.function.Consumer;
import spdcoop.api.Difficulty;
import spdcoop.api.GameRules;
import spdcoop.api.RealTimeToggle;
import spdcoop.api.RealTimeToggles;
import spdcoop.api.TurnView;
import spdcoop.base.tutorial.Tutorials;

/**
 * The first tab of the settings: how the game is played and how a fight shows. Rules that this player
 * cannot change in the game on the screen are not there.
 */
public final class GameplayTab extends Component {
	/** The tab was open when the settings were last used. The game only remembers its own tabs. */
	public static boolean last = true;

	/** Whether the title screen looks for mod updates by itself. */
	private static final String CHECK = "spdcoop_check_mod_updates";

	private RenderedTextBlock title, note;
	private ColorBlock line;
	private CheckBox realTime, pause, tile;
	private Choice difficulty, lives, turns, timer;
	private OptionSlider opacity;
	private Heading fight, mods;
	private RedButton modsButton, tutorial;
	private CheckBox checkUpdates, tips;

	@Override
	protected void createChildren() {
		add(title = PixelScene.renderTextBlock("Gameplay Settings", 9));
		title.hardlight(Window.TITLE_COLOR);
		add(line = new ColorBlock(1, 1, 0xFF000000));
		add(mods = new Heading("Mods"));
		add(modsButton = new RedButton("Mods And Versions") {
			@Override protected void onClick() { ShatteredPixelDungeon.scene().addToFront(new WndMods()); }
		});
		add(checkUpdates = box("Check For Updates", GameSettings.getBoolean(CHECK, true), on -> {
			GameSettings.put(CHECK, on);
			if (on) UpdateCheck.daily();
		}));
		if (Tutorials.canBegin()) add(tutorial = new RedButton("Play Tutorial") {
			@Override protected void onClick() { Tutorials.begin(); }
		});
		add(tips = box("Tips During Play", Tutorials.tips(), Tutorials::tips));
		RealTimeToggle t = RealTimeToggles.get();
		if (t == null) return; // without the real-time mod there is nothing to choose
		GameRules rules = GameRules.get();
		boolean alone = rules.role() == GameRules.Role.ALONE;
		if (alone) {
			add(realTime = box("Real Time", t.realTime(), on -> {
				t.setRealTime(on);
				usable(on);
			}));
			add(pause = box("Pause In Menus", t.pauseInMenus(), t::setPauseInMenus));
		}
		if (rules.role() == GameRules.Role.JOINED) {
			add(note = PixelScene.renderTextBlock("The host sets the game's rules.", 6));
			note.hardlight(0x888888);
		} else {
			add(difficulty = new Choice(6, "Difficulty", () -> t.difficulty().ordinal(), i -> {
				Difficulty d = Difficulty.values()[i];
				if (d == t.difficulty()) return;
				t.setDifficulty(d);
				rules.difficulty(d);
			}, Difficulty.labels()));
		}
		if (alone) {
			// They are settled when a run begins. In a network game the host's page has them, and the log says so.
			boolean run = Game.scene() instanceof GameScene;
			add(lives = new Choice(6, "Extra Lives", () -> (run ? t.extraLives() : t.nextExtraLives()) ? 0 : 1, i -> t.setNextExtraLives(i == 0), "On", "Off"));
			if (run) lives.enable(false);
		}
		add(fight = new Heading("In A Fight"));
		TurnView[] views = TurnView.values();
		String[] names = new String[views.length];
		for (int i = 0; i < names.length; i++) names[i] = views[i].label;
		add(turns = new Choice("Turn List", () -> t.turnView().ordinal(), i -> t.setTurnView(views[i]), names));
		add(timer = new Choice("Hero Timer", () -> t.turnCircle() ? 1 : 0, i -> t.setTurnCircle(i == 1), "Bar", "Circle"));
		add(opacity = new OptionSlider("Hero Timer Opacity", "10%", "100%", 1, 10) {
			@Override protected void onChange() { t.setTimerOpacity(getSelectedValue() * 10); }
		});
		opacity.setSelectedValue(Math.round(t.timerOpacity() / 10f));
		Rows.small(opacity);
		add(tile = box("Blue Target Tile", t.targetTile(), t::setTargetTile));
		if (alone) usable(t.realTime());
	}

	/** Turn-based play has none of the rest. */
	private void usable(boolean on) {
		pause.enable(on);
		difficulty.enable(on);
		turns.enable(on);
		timer.enable(on);
		opacity.enable(on);
	}

	private static CheckBox box(String name, boolean on, Consumer<Boolean> change) {
		CheckBox b = new CheckBox(name) {
			@Override
			protected void onClick() {
				super.onClick();
				change.accept(checked());
			}
		};
		b.checked(on);
		return b;
	}

	@Override
	protected void layout() {
		Rows r = new Rows(width).title(title, line);
		if (note != null) {
			note.setPos((width - note.width()) / 2, r.bottom() + 3);
			PixelScene.align(note);
			r.space(note.height() + 4);
		}
		r.row(realTime, pause).row(difficulty, lives).row(fight).row(turns).row(timer).row(opacity, tile).row(mods).row(modsButton, checkUpdates).row(tutorial, tips);
		height = r.bottom();
	}
}
