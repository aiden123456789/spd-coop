package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import java.util.List;
import spdcoop.api.RangedMenu;

/**
 * Everything the hero can throw or shoot, as a wheel. Choosing something takes it in hand and aims it, and
 * never fires by itself. The other button only makes it what the ranged button takes from now on.
 */
public final class RangedWheel extends QuickWheel implements RangedMenu {
	private final List<Item> items;

	private RangedWheel(List<Item> items, String[] names, Image[] icons) {
		super("Ranged", "Left click: aim\nRight click: set as ranged item", Ranged.ACTION, names, icons);
		this.items = items;
	}

	public static void open() {
		Hero h = Dungeon.hero;
		if (h == null || !h.isAlive() || GameScene.showingWindow()) return;
		List<Item> items = Ranged.known(h);
		if (items.isEmpty()) {
			GLog.w("You have nothing to throw or shoot.");
			return;
		}
		GameScene.cancel();
		String[] names = new String[items.size()];
		Image[] icons = new Image[names.length];
		Item now = Ranged.next(h);
		for (int i = 0; i < names.length; i++) {
			Item item = items.get(i);
			names[i] = name(item) + (item == now ? "\n(current)" : "");
			icons[i] = new ItemSprite(item);
		}
		Game.scene().addToFront(new RangedWheel(items, names, icons));
	}

	@Override
	public void onSelect(int at, boolean set) {
		Ranged.choose(items.get(at));
		if (!set) Ranged.take(items.get(at));
	}
}
