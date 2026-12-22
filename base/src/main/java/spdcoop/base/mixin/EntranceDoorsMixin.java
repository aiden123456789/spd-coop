package spdcoop.base.mixin;

import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.RegularPainter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Floor 2 hides its first doors as well, until the page about searching is found. Not any more. */
@Mixin(RegularPainter.class)
abstract class EntranceDoorsMixin {
	@Redirect(method = "paintDoors", at = @At(value = "INVOKE", target = "Lcom/shatteredpixel/shatteredpixeldungeon/journal/Document;isPageFound(Ljava/lang/String;)Z"))
	private boolean spdcoop$show(Document guide, String page) { return true; }
}
