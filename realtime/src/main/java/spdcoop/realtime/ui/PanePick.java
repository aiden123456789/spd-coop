package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.ui.InventoryPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Tag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.noosa.ui.Component;
import spdcoop.api.AbilitySlot;
import spdcoop.api.SlotPick;
import spdcoop.realtime.mixin.PaneSelectorAccess;

/**
 * While something for a slot is picked, the ability button leaves the side of the screen and stands next to the inventory, so that there
 * is only one of it. Beside the bag as a window {@code BesideBagMixin} puts it there, and beside the inventory at the bottom this does.
 */
public final class PanePick extends Component {
	private final InventoryPane pane;
	private final Tag ability;
	private PickTag tag;
	private HeroSubClass of;

	/** @param ability the game's own button */
	public PanePick(InventoryPane pane, Tag ability) {
		this.pane = pane;
		this.ability = ability;
	}

	@Override
	public void update() {
		boolean own = AbilitySlot.own(Dungeon.hero) != null;
		boolean picks = own && pane != null && pane.visible && pane.getSelector() instanceof SlotPick;
		if (tag != null && (!picks || of != Dungeon.hero.subClass)) {
			tag.destroy();
			remove(tag);
			tag = null;
		}
		if (picks && tag == null) {
			of = Dungeon.hero.subClass;
			tag = new PickTag(this::picked);
			add(tag);
		}
		if (tag != null) tag.setPos(pane.left() - Tag.SIZE, pane.top());
		SlotPick.tag = tag;
		// The game shows it again by itself on the next frame.
		if (picks || own && WndBag.INSTANCE instanceof WndBag w && w.getSelector() instanceof SlotPick) ability.visible = false;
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
