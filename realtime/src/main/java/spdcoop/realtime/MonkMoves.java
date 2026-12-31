package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import java.util.function.Consumer;
import spdcoop.api.Range;
import spdcoop.api.StepAim;

/** How a monk's abilities are aimed. */
public final class MonkMoves {
	private MonkMoves() {}

	/** A flurry and a kick are held ready for whoever comes into reach. A dash is aimed like a Smoke Bomb. */
	public static void aim(MonkEnergy.MonkAbility a, CellSelector.Listener l, Consumer<CellSelector.Listener> asks) {
		Hero h = Dungeon.hero;
		if (a instanceof MonkEnergy.MonkAbility.Dash) asks.accept(StepAim.askLine(l, Buff.affect(h, MonkEnergy.class).abilitiesEmpowered(h) ? 8 : 4));
		else if (!Readied.ready(h, a, l)) asks.accept(Range.ask(l, Range.reach()));
	}

	/** Uses one as picking it in their window would, for the current hero. */
	public static void use(MonkEnergy.MonkAbility a) {
		Hero h = Dungeon.hero;
		MonkEnergy e = h.buff(MonkEnergy.class);
		if (h.subClass != HeroSubClass.MONK || e == null || !a.usable(e)) {
			GLog.w("You can't use that now.");
			return;
		}
		if (a.targetingPrompt() == null) {
			a.doAbility(h, null);
			return;
		}
		aim(a, new CellSelector.Listener() {
			@Override public void onSelect(Integer cell) { a.doAbility(Dungeon.hero, cell); }
			@Override public String prompt() { return a.targetingPrompt(); }
		}, GameScene::selectCell);
	}
}
