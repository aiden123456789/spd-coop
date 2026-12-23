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
import spdcoop.realtime.ui.HealBox;

/**
 * Everything the hero carries that heals, as a wheel. Choosing something uses it. The other button, a right
 * click or Attack on a controller, makes it what the healing button takes from now on.
 */
public final class HealWheel extends QuickWheel {
	private final List<Item> items;

	private HealWheel(List<Item> items, String[] names, Image[] icons) {
		super("Quick Heal", "Left click: use\nRight click: set as quick heal", Heal.ACTION, names, icons);
		this.items = items;
	}

	public static void open() {
		Hero h = Dungeon.hero;
		if (h == null || !h.isAlive() || GameScene.showingWindow()) return;
		List<Item> items = Heal.known(h);
		if (items.isEmpty()) {
			GLog.w("You have nothing you know of that heals.");
			return;
		}
		GameScene.cancel();
		String[] names = new String[items.size() + 1];
		Image[] icons = new Image[names.length];
		Item chosen = Heal.chosen(h);
		names[0] = "Whatever Suits Best" + (chosen == null ? "\n(quick heal)" : "");
		icons[0] = HealBox.plus();
		for (int i = 0; i < items.size(); i++) {
			Item item = items.get(i);
			names[i + 1] = name(item) + (item == chosen ? "\n(quick heal)" : "");
			icons[i + 1] = new ItemSprite(item);
		}
		Game.scene().addToFront(new HealWheel(items, names, icons));
	}

	@Override
	public void onSelect(int at, boolean set) {
		Item item = at == 0 ? null : items.get(at - 1);
		if (set) Heal.choose(item);
		else Heal.take(item);
	}
}
