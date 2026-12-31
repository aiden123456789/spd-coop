package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.InventoryPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Tag;
import com.watabou.noosa.ui.Component;
import spdcoop.api.AbilitySlot;
import spdcoop.api.SlotPick;
import spdcoop.realtime.mixin.PaneSelectorAccess;

/**
 * While something for a slot is picked in the inventory at the bottom of the screen, the ability button at the side of the screen can be
 * picked as well. It is there then even if there is nothing to use it for at the time. This one lies over the game's own.
 */
public final class PanePick extends Component {
	private final InventoryPane pane;
	private final Tag ability;
	/** What is under it at the side of the screen: the lowest first. */
	private final Component floor;
	private final Tag[] others;
	private PickTag tag;
	private HeroSubClass of;

	/** @param floor what the buttons at the side stand on */
	public PanePick(InventoryPane pane, Tag ability, Component floor, Tag... others) {
		this.pane = pane;
		this.ability = ability;
		this.floor = floor;
		this.others = others;
	}

	@Override
	public void update() {
		SlotPick pick = pane != null && pane.visible && pane.getSelector() instanceof SlotPick p && AbilitySlot.own(Dungeon.hero) != null ? p : null;
		if (tag != null && (pick == null || of != Dungeon.hero.subClass)) {
			tag.destroy();
			remove(tag);
			tag = null;
		}
		SlotPick.tag = null;
		if (pick != null) {
			if (tag == null) {
				of = Dungeon.hero.subClass;
				tag = new PickTag(this::picked);
				add(tag);
			}
			boolean left = SPDSettings.flipTags();
			float top = floor.top();
			for (Tag t : others) if (t.visible) top = Math.min(top, t.top());
			tag.flip(left);
			if (ability.visible) tag.setRect(ability.left(), ability.top(), ability.width(), ability.height());
			else tag.setRect(left ? 0 : PixelScene.uiCamera.width - Tag.SIZE, top - Tag.SIZE, Tag.SIZE, Tag.SIZE);
			SlotPick.tag = tag;
		}
		super.update();
	}

	private void picked() {
		if (!(pane.getSelector() instanceof SlotPick pick)) return;
		((PaneSelectorAccess) pane).spdcoop$selector(null);
		pane.updateInventory();
		pick.beside();
	}

	@Override
	public synchronized void destroy() {
		super.destroy();
		SlotPick.tag = null;
	}
}
