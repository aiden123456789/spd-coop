package spdcoop.realtime.mixin;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SentryRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.EmptyRoom;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SentrySprite;
import java.util.Map;
import java.util.WeakHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import spdcoop.api.Players;
import spdcoop.realtime.RealTime;
import spdcoop.realtime.RtHero;
import spdcoop.realtime.Sentinel;

/**
 * A sentry fires after as many turns in its sight as in the original, and once a turn from then on. The original looks when the hero has
 * done something, for as long as that took. Here that was once a turn, and whoever ran was past it by then. It looked at one hero only
 * as well, so a friend who stood safe kept it from firing at whoever went for the chest.
 */
@Mixin(SentryRoom.Sentry.class)
abstract class SentryMixin extends NPC implements Sentinel {
	@Unique private static final float LOOK = 0.05f;

	@Shadow private float initialChargeDelay;
	@Shadow private float curChargeDelay;
	@Shadow private EmptyRoom room;

	/** Turns until it fires, for everyone in its sight. */
	@Unique private Map<Hero, Float> spdcoop$left;
	@Unique private float spdcoop$last = Float.NaN;

	@Override public boolean spdcoop$guards(Hero h) { return room != null && room.inside(Dungeon.level.cellToPoint(h.pos)); }

	@Inject(method = "act", at = @At("HEAD"), cancellable = true)
	private void spdcoop$watch(CallbackInfoReturnable<Boolean> cir) {
		if (!RealTime.active()) return;
		cir.setReturnValue(true);
		if (spdcoop$left == null) spdcoop$left = new WeakHashMap<>();
		float world = RealTime.world(), passed = Float.isNaN(spdcoop$last) ? 0 : Math.max(0, Math.min(1, world - spdcoop$last));
		spdcoop$last = world;
		boolean saw = false, near = false;
		for (Hero h : RealTime.heroes()) {
			saw |= h.fieldOfView != null && h.fieldOfView.length == Dungeon.level.length() && h.fieldOfView[pos];
			near |= h.isAlive() && spdcoop$guards(h);
		}
		if (saw) Bestiary.setSeen(getClass());
		if (near) {
			if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) fieldOfView = new boolean[Dungeon.level.length()];
			Dungeon.level.updateFieldOfView(this, fieldOfView);
		}
		throwItems();
		boolean aimed = !spdcoop$left.isEmpty();
		for (Hero h : RealTime.heroes()) {
			if (RealTime.held(h) || RealTime.spares(h)) continue; // time stands still for them
			if (!near || !h.isAlive() || ((RtHero) h).spdcoop$afk() || !spdcoop$guards(h) || !fieldOfView[h.pos] || Dungeon.level.map[h.pos] != Terrain.EMPTY_SP || h.belongings.lostInventory()) {
				spdcoop$left.remove(h);
				continue;
			}
			Float left = spdcoop$left.get(h);
			if (left == null) {
				if (spdcoop$left.isEmpty()) ((SentrySprite) sprite).charge();
				spdcoop$left.put(h, initialChargeDelay - 1 / h.speed()); // the original counts the step into its sight as well
				if (h.speed() < 3) h.interrupt(); // so that nobody walks on into it by mistake
			} else if (left - passed > 0.001f) {
				spdcoop$left.put(h, left - passed);
			} else {
				spdcoop$left.put(h, 1f);
				Players.as.accept(h, () -> sprite.zap(h.pos));
				((SentrySprite) sprite).charge();
			}
		}
		curChargeDelay = initialChargeDelay;
		for (float left : spdcoop$left.values()) curChargeDelay = Math.min(curChargeDelay, left);
		if (aimed && spdcoop$left.isEmpty()) sprite.idle();
		spend(LOOK);
	}
}
