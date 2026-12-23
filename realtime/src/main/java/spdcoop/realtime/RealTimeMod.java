package spdcoop.realtime;

import net.fabricmc.api.ModInitializer;
import spdcoop.api.Difficulty;
import spdcoop.api.HeroControls;
import spdcoop.api.RealTimeToggles;
import spdcoop.api.RealTimeToggle;

/** Installs solo input handling for other mods (the controller mod) to use. */
public final class RealTimeMod implements ModInitializer {
	@Override
	public void onInitialize() {
		Heal.register();
		HeroControls.set(new SoloControl());
		RealTimeToggles.set(new RealTimeToggle() {
			@Override public boolean realTime() { return Settings.realTime(); }
			@Override public void setRealTime(boolean on) { Settings.realTime(on); }
			@Override public Difficulty difficulty() { return Settings.difficulty(); }
			@Override public void setDifficulty(Difficulty d) { Settings.difficulty(d); }
			@Override public boolean turnCircle() { return Settings.turnCircle(); }
			@Override public void setTurnCircle(boolean on) { Settings.turnCircle(on); }
			@Override public boolean turnTrack() { return Settings.turnTrack(); }
			@Override public void setTurnTrack(boolean on) { Settings.turnTrack(on); }
		});
	}
}
