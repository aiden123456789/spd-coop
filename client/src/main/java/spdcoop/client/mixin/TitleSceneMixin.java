package spdcoop.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.BannerSprites;
import com.shatteredpixel.shatteredpixeldungeon.effects.Fireball;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndVictoryCongrats;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Image;
import com.watabou.utils.GameMath;
import java.util.ArrayList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.client.NetGame;
import spdcoop.client.Title;
import spdcoop.client.TitleButton;
import spdcoop.client.WndMultiplayer;

/** Puts Multiplayer among the title screen's buttons, and explains there why a network game ended. */
@Mixin(TitleScene.class)
abstract class TitleSceneMixin extends PixelScene {
	@Shadow private StyledButton btnPlay;
	@Shadow private StyledButton btnSupport;
	@Shadow private StyledButton btnRankings;
	@Shadow private StyledButton btnJournal;
	@Shadow private StyledButton btnNews;
	@Shadow private StyledButton btnChanges;
	@Shadow private StyledButton btnSettings;
	@Shadow private StyledButton btnAbout;
	@Shadow private float uiAlpha;

	@Unique private TitleButton spdcoop$multiplayer;
	/** Only for now, for trying things out. */
	@Unique private StyledButton spdcoop$debug;

	/** The name of this game instead of that of the one it is made from. */
	@WrapOperation(method = "create", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/effects/BannerSprites;get(Lcom/shatteredpixel/shatteredpixeldungeon/effects/BannerSprites$Type;)Lcom/watabou/noosa/Image;"))
	private Image spdcoop$title(BannerSprites.Type what, Operation<Image> rules) {
		Image ours = Title.get(what);
		return ours != null ? ours : rules.call(what);
	}

	/** The two green fires stood beside the old title and would be on top of the letters of this one. The scene still fades them, so they stay, unseen. */
	@Inject(method = "placeTorch", at = @At("RETURN"))
	private void spdcoop$noFire(float x, float y, CallbackInfoReturnable<Fireball> cir) {
		cir.getReturnValue().visible = cir.getReturnValue().active = false;
	}

	@Inject(method = "create", at = @At("TAIL"))
	private void spdcoop$multiplayer(CallbackInfo ci) {
		TitleButton b = new TitleButton();
		if (landscape()) b.joinWide(btnPlay, btnSupport, btnRankings, btnJournal, btnSettings, btnNews, btnChanges, btnAbout);
		else b.joinTall(Camera.main.height - getCommonInsets().bottom - 14, btnPlay, btnSupport, btnRankings, btnJournal, btnNews, btnChanges, btnSettings, btnAbout);
		add(b);
		spdcoop$multiplayer = b;
		StyledButton d = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Debug Room", 6) {
			@Override protected void onClick() { ShatteredPixelDungeon.scene().addToFront(new WndMultiplayer(true)); }
		};
		d.setRect(getCommonInsets().left + 2, getCommonInsets().top + 2, 52, 15);
		align(d);
		add(d);
		spdcoop$debug = d;
		String notice = NetGame.takeNotice();
		if (notice != null) addToFront(new WndMessage(notice));
		// The game's congratulations after a first win were there before the button, and belong over it.
		for (Gizmo g : new ArrayList<>(members)) if (g instanceof WndVictoryCongrats) bringToFront(g);
	}

	/** The arrow at the bottom hides every button; these go with them. */
	@Inject(method = "updateFade", at = @At("TAIL"))
	private void spdcoop$fade(CallbackInfo ci) {
		float alpha = GameMath.gate(0f, uiAlpha, 1f);
		if (spdcoop$multiplayer != null) {
			spdcoop$multiplayer.enable(alpha != 0);
			spdcoop$multiplayer.alpha(alpha);
		}
		if (spdcoop$debug != null) {
			spdcoop$debug.enable(alpha != 0);
			spdcoop$debug.alpha(alpha);
		}
	}
}