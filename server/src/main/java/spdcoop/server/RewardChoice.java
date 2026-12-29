package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ItemButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSadGhost;
import java.util.List;
import java.util.function.Consumer;

/** Choose one of these: what the quests' own windows ask, without anything to hand in. Read by {@link WindowText}, and never drawn. */
final class RewardChoice extends Window {
	RewardChoice(String text, List<? extends Item> items, Consumer<Item> chosen) {
		add(PixelScene.renderTextBlock(text, 6));
		for (Item i : items) {
			ItemButton b = new ItemButton() {
				@Override protected void onClick() { GameScene.show(new Sure(item(), chosen)); }
			};
			b.item(i);
			add(b);
		}
	}

	/** Says what it is, as the original does before it hands anything out. */
	private final class Sure extends WndInfoItem {
		Sure(Item item, Consumer<Item> chosen) {
			super(item);
			add(new RedButton(Messages.get(WndSadGhost.class, "confirm")) {
				@Override protected void onClick() {
					Sure.this.hide();
					RewardChoice.this.hide();
					chosen.accept(item);
				}
			});
			add(new RedButton(Messages.get(WndSadGhost.class, "cancel")) {
				@Override protected void onClick() { Sure.this.hide(); }
			});
		}
	}
}
