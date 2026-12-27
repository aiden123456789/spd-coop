package spdcoop.soundtrack.mixin;

import org.spongepowered.asm.mixin.Mixin;
import spdcoop.api.DungeonButton;

/** The game's own ways into the dungeon: the start button below the heroes, and Continue on a saved game. */
@Mixin(targets = {"com.shatteredpixel.shatteredpixeldungeon.scenes.HeroSelectScene$2", "com.shatteredpixel.shatteredpixeldungeon.windows.WndGameInProgress$2"})
abstract class DungeonButtonsMixin implements DungeonButton {}
