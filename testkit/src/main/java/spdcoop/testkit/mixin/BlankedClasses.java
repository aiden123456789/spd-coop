package spdcoop.testkit.mixin;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.AttackIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.StatusPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.TargetHealthIndicator;
import com.watabou.noosa.Game;
import org.spongepowered.asm.mixin.Mixin;

/** Names the screen classes whose static methods {@code HeadlessPlugin} empties. */
@Mixin({PixelScene.class, ActionIndicator.class, AttackIndicator.class, BossHealthBar.class, BuffIndicator.class,
		QuickSlotButton.class, StatusPane.class, TargetHealthIndicator.class, Game.class})
abstract class BlankedClasses {}
