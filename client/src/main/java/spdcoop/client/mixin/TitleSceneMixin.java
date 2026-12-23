package spdcoop.client.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Camera;
import com.watabou.utils.GameMath;
import com.watabou.utils.GameSettings;
import java.util.ArrayList;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.base.ui.Mods;
import spdcoop.base.ui.UpdateCheck;
import spdcoop.client.ModsButton;
import spdcoop.client.NetGame;
import spdcoop.client.TitleButton;

/** Puts Multiplayer among the title screen's buttons, shows the mod's version and any updates under the game's own, and explains there why a network game ended. */
@Mixin(TitleScene.class)
abstract class TitleSceneMixin extends PixelScene {
	private static final int GREY = 0x888888, YELLOW = 0xF2C05C;

	@Shadow private StyledButton btnPlay;
	@Shadow private StyledButton btnSupport;
	@Shadow private StyledButton btnRankings;
	@Shadow private StyledButton btnJournal;
	@Shadow private StyledButton btnNews;
	@Shadow private StyledButton btnChanges;
	@Shadow private StyledButton btnSettings;
	@Shadow private StyledButton btnAbout;
	@Shadow private BitmapText version;
	@Shadow private float uiAlpha;

	@Unique private TitleButton spdcoop$multiplayer;
	@Unique private final List<BitmapText> spdcoop$rows = new ArrayList<>();
	@Unique private ModsButton spdcoop$installed;
	@Unique private float spdcoop$versionX, spdcoop$versionY;

	@Inject(method = "create", at = @At("TAIL"))
	private void spdcoop$multiplayer(CallbackInfo ci) {
		TitleButton b = new TitleButton();
		if (landscape()) b.joinWide(btnPlay, btnSupport, btnRankings, btnJournal, btnSettings, btnNews, btnChanges, btnAbout);
		else b.joinTall(Camera.main.height - getCommonInsets().bottom - 14, btnPlay, btnSupport, btnRankings, btnJournal, btnNews, btnChanges, btnSettings, btnAbout);
		add(b);
		spdcoop$multiplayer = b;
		spdcoop$versionX = version.x;
		spdcoop$versionY = version.y;
		if (GameSettings.getBoolean("spdcoop_check_mod_updates", true)) UpdateCheck.start();
		spdcoop$stack();
		String notice = NetGame.takeNotice();
		if (notice != null) addToFront(new WndMessage(notice));
	}

	/** Under the game's version: our version, any mod with an update out, and how many mods are installed. */
	@Unique private void spdcoop$stack() {
		if (spdcoop$installed != null) spdcoop$installed.kill();
		spdcoop$installed = null;
		for (BitmapText t : spdcoop$rows) t.kill();
		spdcoop$rows.clear();
		version.y = spdcoop$versionY;

		List<Mods.Entry> mods = Mods.installed();
		List<BitmapText> lines = new ArrayList<>();
		lines.add(spdcoop$line("Co-op v" + Mods.coopVersion(), GREY));
		for (Mods.Entry e : mods)
			if (UpdateCheck.out(e)) lines.add(spdcoop$line(e.name + " v" + UpdateCheck.latest(e) + " Is Out", YELLOW));

		float right = spdcoop$versionX + version.width();
		float cursor = spdcoop$versionY + version.height();
		ModsButton count = new ModsButton(mods.size() + " Mods Installed");
		cursor -= count.textHeight();
		count.setRect(right - count.textWidth(), cursor, count.textWidth(), count.textHeight());
		add(count);
		spdcoop$installed = count;
		count.onChanged = this::spdcoop$stack;
		cursor -= 1;
		for (int i = lines.size() - 1; i >= 0; i--) {
			BitmapText t = lines.get(i);
			cursor -= t.height();
			t.x = right - t.width();
			t.y = cursor;
			add(t);
			spdcoop$rows.add(t);
			cursor -= 1;
		}
		version.y = cursor - version.height();
	}

	@Unique private BitmapText spdcoop$line(String words, int color) {
		BitmapText t = new BitmapText(words, PixelScene.pixelFont);
		t.measure();
		t.hardlight(color);
		return t;
	}

	/** The arrow at the bottom hides every button; these go with them. */
	@Inject(method = "updateFade", at = @At("TAIL"))
	private void spdcoop$fade(CallbackInfo ci) {
		float alpha = GameMath.gate(0f, uiAlpha, 1f);
		if (spdcoop$multiplayer != null) {
			spdcoop$multiplayer.enable(alpha != 0);
			spdcoop$multiplayer.alpha(alpha);
		}
		for (BitmapText t : spdcoop$rows) t.alpha(alpha);
		if (spdcoop$installed != null) {
			spdcoop$installed.enable(alpha != 0);
			spdcoop$installed.alpha(alpha);
		}
	}
}