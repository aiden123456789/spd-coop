package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.Tag;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Visual;
import spdcoop.api.AbilitySlot;

/** The ability button of the hero's subclass, as it looks at the side of the screen, to be picked instead of an item. */
public class PickTag extends Tag {
	private final Runnable picked;
	/** The symbol, and the small number or picture in its corner, which not all have. */
	private final Visual icon, corner;

	public PickTag(Runnable picked) {
		super(AbilitySlot.color(Dungeon.hero));
		this.picked = picked;
		ActionIndicator.Action a = ActionIndicator.action;
		icon = a != null ? a.primaryVisual() : AbilitySlot.own(Dungeon.hero).picture();
		add(icon);
		corner = a != null ? a.secondaryVisual() : null;
		if (corner != null) add(corner);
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
		if (corner == null) return;
		corner.x = corner.width() > 16 ? icon.center().x - corner.width() / 2 : icon.center().x + 8 - corner.width();
		corner.y = icon.center().y + 8 - (corner instanceof BitmapText t ? t.baseLine() : corner.height());
		PixelScene.align(corner);
	}

	@Override protected void onPointerDown() { brightnessWithColor(1.5f); }
	@Override protected void onPointerUp() { brightnessWithColor(1); }
	@Override protected void onClick() { picked.run(); }
	@Override protected String hoverText() { return AbilitySlot.title(Dungeon.hero); }
}
