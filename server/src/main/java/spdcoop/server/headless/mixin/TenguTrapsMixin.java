package spdcoop.server.headless.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;
import com.watabou.utils.Point;
import com.watabou.utils.Rect;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import spdcoop.server.headless.Stage;

/** The Tengu lays his traps so that the hero can reach him, and counts from where that hero is. One who is outside his cell broke the floor. */
@Mixin(PrisonBossLevel.class)
abstract class TenguTrapsMixin {
	@Shadow @Final private static Rect tenguCell;

	@WrapMethod(method = "placeTrapsInTenguCell")
	private void spdcoop$forSomebodyInside(float fill, Operation<Void> lay) {
		if (Stage.party == null || spdcoop$inside(Dungeon.hero) && Dungeon.hero.isAlive()) {
			lay.call(fill);
			return;
		}
		Hero in = null;
		for (Hero h : Stage.party.get()) if (spdcoop$inside(h) && (in == null || !in.isAlive() && h.isAlive())) in = h;
		if (in != null) Stage.turn.accept(in, () -> lay.call(fill));
	}

	private static boolean spdcoop$inside(Hero h) {
		Point p = Dungeon.level.cellToPoint(h.pos);
		return p.x > tenguCell.left && p.x < tenguCell.right - 1 && p.y > tenguCell.top && p.y < tenguCell.bottom - 1;
	}
}
