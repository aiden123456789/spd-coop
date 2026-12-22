package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.MenuPane;
import com.badlogic.gdx.Input;
import com.watabou.input.KeyBindings;
import com.watabou.input.KeyEvent;
import com.watabou.noosa.Game;
import com.watabou.utils.Signal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.realtime.Combat;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.Settings;
import spdcoop.realtime.ui.AttackModeButton;
import spdcoop.realtime.ui.CombatBorder;

@Mixin(GameScene.class)
public abstract class GameSceneMixin extends PixelScene {
	@Shadow private MenuPane menu;
	@Shadow private static Thread actorThread;

	@Unique private AttackModeButton spdcoop$modeButton;
	@Unique private Signal.Listener<KeyEvent> spdcoop$keys;

	/** In real time the clock runs on the render thread; the original actor thread is never started. */
	@Redirect(method = "update", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/Actor;processing()Z"))
	private boolean spdcoop$drive() {
		if (RealTime.replica != null) {
			RealTime.replica.run();
			return true;
		}
		if (!RealTime.active()) return Actor.processing();
		if (!(Settings.pauseInMenus() && GameScene.showingWindow())) RealTime.frame(Game.elapsed);
		return true;
	}

	@Inject(method = "create", at = @At("TAIL"))
	private void spdcoop$start(CallbackInfo ci) {
		boolean on = Settings.realTime() || RealTime.replica != null;
		if (on && actorThread != null && actorThread.isAlive()) GameScene.endActorThread();
		RealTime.start(on);

		spdcoop$modeButton = new AttackModeButton();
		spdcoop$modeButton.camera = uiCamera;
		spdcoop$modeButton.setRect(menu.right() - AttackModeButton.WIDTH, menu.bottom() + 1, AttackModeButton.WIDTH, AttackModeButton.HEIGHT);
		spdcoop$modeButton.visible = spdcoop$modeButton.active = on;
		add(spdcoop$modeButton);

		CombatBorder border = new CombatBorder();
		border.camera = uiCamera;
		border.setRect(0, 0, uiCamera.width, uiCamera.height);
		add(border);

		AttackModeButton button = spdcoop$modeButton;
		KeyEvent.addKeyListener(spdcoop$keys = event -> {
			if (KeyBindings.getActionForKey(event) == SPDAction.TAG_ATTACK) Combat.held = event.pressed;
			if (event.code == Input.Keys.F6 && event.pressed && RealTime.active()) {
				Settings.nextAttackMode();
				button.refresh();
			}
			return false;
		});
	}

	@Inject(method = "destroy", at = @At("HEAD"))
	private void spdcoop$stop(CallbackInfo ci) {
		if (spdcoop$keys != null) KeyEvent.removeKeyListener(spdcoop$keys);
		spdcoop$keys = null;
		Combat.held = false;
	}
}
