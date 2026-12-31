package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import net.fabricmc.api.ModInitializer;
import spdcoop.api.Difficulty;
import spdcoop.api.HeroControls;
import spdcoop.api.SlotPick;
import spdcoop.api.SpellSlots;
import spdcoop.realtime.ui.WndAbilityPick;
import spdcoop.realtime.ui.WndSpellSlot;
import spdcoop.api.RealTimeToggles;
import spdcoop.api.RealTimeToggle;
import spdcoop.api.TurnView;

/** Installs solo input handling for other mods (the controller mod) to use. */
public final class RealTimeMod implements ModInitializer {
	@Override
	public void onInitialize() {
		Heal.register();
		Ranged.register();
		HeroControls.set(new SoloControl());
		SlotPick.menu = (pick, parts) -> GameScene.show(new WndAbilityPick(pick, parts));
		SpellSlots.pages = (slot, tome) -> GameScene.show(new WndSpellSlot(slot, tome));
		RealTimeToggles.set(new RealTimeToggle() {
			@Override public Difficulty difficulty() { return Settings.difficulty(); }
			@Override public void setDifficulty(Difficulty d) { Settings.difficulty(d); }
			@Override public boolean extraLives() { return Settings.extraLives(); }
			@Override public boolean nextExtraLives() { return Settings.chosenExtraLives(); }
			@Override public void setNextExtraLives(boolean on) { Settings.chooseExtraLives(on); }
			@Override public boolean turnCircle() { return Settings.turnCircle(); }
			@Override public void setTurnCircle(boolean on) { Settings.turnCircle(on); }
			@Override public int timerOpacity() { return Settings.timerOpacity(); }
			@Override public void setTimerOpacity(int percent) { Settings.timerOpacity(percent); }
			@Override public TurnView turnView() { return Settings.turnView(); }
			@Override public void setTurnView(TurnView v) { Settings.turnView(v); }
			@Override public boolean targetTile() { return Settings.targetTile(); }
			@Override public void setTargetTile(boolean on) { Settings.targetTile(on); }
			@Override public boolean pauseInMenus() { return Settings.pauseInMenus(); }
			@Override public void setPauseInMenus(boolean on) { Settings.pauseInMenus(on); }
		});
	}
}
