package spdcoop.server.headless.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Bones;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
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

/** Names the screen and effect classes whose static methods {@code HeadlessPlugin} empties. */
@Mixin({PixelScene.class, ActionIndicator.class, AttackIndicator.class, BossHealthBar.class, BuffIndicator.class,
		QuickSlotButton.class, StatusPane.class, TargetHealthIndicator.class, Game.class,
		SpellSprite.class, Badges.class, Dungeon.class, Bones.class})
abstract class BlankedClasses {}
