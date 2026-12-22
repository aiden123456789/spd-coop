package spdcoop.base.mixin;

import com.shatteredpixel.shatteredpixeldungeon.desktop.DesktopLauncher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The launcher builds its window title and save folder from the jar's title and vendor.
 * Changing both gives modded play its own folder, so it can never touch an original save.
 */
@Mixin(DesktopLauncher.class)
abstract class DesktopLauncherMixin {
	@Redirect(method = "main", require = 2,
			at = @At(value = "INVOKE", target = "Ljava/lang/Package;getSpecificationTitle()Ljava/lang/String;"))
	private static String spdcoop$title(Package p) {
		// A named profile keeps its own saves and settings, so two windows can run on one computer.
		String profile = System.getProperty("spdcoop.profile", "");
		return profile.matches("[A-Za-z0-9_-]{1,20}") ? "spd-coop-" + profile : "spd-coop";
	}

	@Redirect(method = "main",
			at = @At(value = "INVOKE", target = "Ljava/lang/Package;getImplementationTitle()Ljava/lang/String;"))
	private static String spdcoop$vendor(Package p) {
		return "mod.spdcoop";
	}
}
