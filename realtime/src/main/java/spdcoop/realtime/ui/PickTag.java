package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.Tag;
import spdcoop.api.AbilitySlot;

/** The ability button of the hero's subclass, as it looks at the side of the screen, to be picked instead of an item. */
public class PickTag extends Tag {
	private final Runnable picked;
	private final HeroIcon icon;

	public PickTag(Runnable picked) {
		super(AbilitySlot.color(Dungeon.hero));
		this.picked = picked;
		icon = AbilitySlot.own(Dungeon.hero).picture();
		add(icon);
		setColor(color()); // the game makes the background before it knows the color, and it is black until then
		setSize(SIZE, SIZE);
	}

	/** That of the button at the side of the screen, if it is there now. */
	private static int color() {
		ActionIndicator.Action a = ActionIndicator.action;
		return a != null ? a.indicatorColor() : AbilitySlot.color(Dungeon.hero);
	}

	@Override
	protected void layout() {
		super.layout();
		if (icon == null) return;
		icon.x = x + (width - icon.width()) / 2 + (flipped ? -1 : 1);
		icon.y = y + (height - icon.height()) / 2;
		PixelScene.align(icon);
	}

	@Override protected void onPointerDown() { brightnessWithColor(1.5f); }
	@Override protected void onPointerUp() { brightnessWithColor(1); }
	@Override protected void onClick() { picked.run(); }
	@Override protected String hoverText() { return AbilitySlot.title(Dungeon.hero); }
}
