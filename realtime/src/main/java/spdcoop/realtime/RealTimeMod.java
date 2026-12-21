package spdcoop.realtime;

import net.fabricmc.api.ModInitializer;
import spdcoop.api.HeroControls;

/** Installs solo input handling for other mods (the controller mod) to use. */
public final class RealTimeMod implements ModInitializer {
	@Override
	public void onInitialize() {
		HeroControls.set(new SoloControl());
	}
}
