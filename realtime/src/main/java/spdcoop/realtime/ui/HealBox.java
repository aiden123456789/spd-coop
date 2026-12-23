package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.InventoryPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.StatusPane;
import com.watabou.input.GameAction;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.NinePatch;
import java.util.Objects;
import spdcoop.api.HeroControls;
import spdcoop.realtime.Heal;
import spdcoop.realtime.mixin.QuickSlotButtonAccess;

/** What the healing button takes next, by the hero's portrait. It pulses red when the hero is in need of it. */
public final class HealBox extends Button {
	private static final float WIDTH = 22, HEIGHT = 17, FADED = 0.4f;
	/** The game's own warnings begin at this part of the health too. */
	private static final float LOW = 0.334f;

	private final StatusPane status;
	private final InventoryPane pane;
	private NinePatch back;
	private ItemSprite sprite;
	private Image none;
	private BitmapText count;
	private Item shown;
	private int image = -1;
	private String many;
	private float pulse;

	/** @param pane the inventory at the bottom, or null on the smaller screens */
	public HealBox(StatusPane status, InventoryPane pane) {
		this.status = status;
		this.pane = pane;
	}

	/** The small cross that stands for healing. */
	public static Image plus() {
		int icon = ItemSpriteSheet.Icons.POTION_HEALING;
		Image i = new Image(ItemSpriteSheet.Icons.getTex(icon));
		i.frame(ItemSpriteSheet.Icons.getFrame(icon));
		i.scale.set(2);
		return i;
	}

	@Override
	protected void createChildren() {
		super.createChildren();
		add(back = Chrome.get(Chrome.Type.GREY_BUTTON_TR));
		add(none = plus());
		none.scale.set(1);
		add(sprite = new ItemSprite());
		add(count = new BitmapText(PixelScene.pixelFont));
	}

	@Override
	protected void layout() {
		super.layout();
		back.x = x;
		back.y = y;
		back.size(width, height);
		middle(sprite);
		middle(none);
		count.measure();
		count.x = x + 2;
		count.y = y + 1;
		PixelScene.align(count);
	}

	private void middle(Image i) {
		i.x = x + (width - i.width()) / 2;
		i.y = y + (height - i.height()) / 2;
		PixelScene.align(i);
	}

	@Override
	public void update() {
		super.update();
		Hero h = Dungeon.hero;
		visible = active = h != null && h.isAlive();
		if (!visible) return;
		place();
		Item now = Heal.next(h);
		String text = now == null ? null : now.status();
		int looks = now == null ? -1 : now.image();
		if (now != shown || looks != image || !Objects.equals(text, many)) {
			shown = now;
			image = looks;
			many = text;
			sprite.visible(now != null);
			if (now != null) sprite.view(now);
			none.visible = now == null;
			count.text(text);
			layout();
		}
		boolean low = h.HP < h.HT * LOW;
		float solid = now == null || h.HP >= h.HT ? FADED : 1;
		sprite.alpha(solid);
		none.alpha(solid);
		count.alpha(solid);
		pulse = low ? pulse + Game.elapsed * 4 : 0;
		if (low) back.tint(0.9f, 0.1f, 0.1f, 0.3f + 0.3f * (float) Math.sin(pulse));
		else back.resetColor();
	}

	/** Right of the portrait's bars, or over their end when the quickslots or the inventory need that room. */
	private void place() {
		float left, top;
		if (SPDSettings.interfaceSize() == 0) {
			left = status.left() + StatusPane.heroPaneExtraWidth + 33;
			top = status.top() + 24;
		} else {
			left = status.left() + 162;
			top = status.top() + 39 - HEIGHT;
			if (left + WIDTH > freeUntil()) {
				left -= WIDTH + 2;
				top = status.top() - HEIGHT - 1;
			}
		}
		if (left != x || top != y || width != WIDTH) setRect(left, top, WIDTH, HEIGHT);
	}

	private float freeUntil() {
		float until = camera().width;
		if (pane != null && pane.visible) until = Math.min(until, pane.left());
		for (QuickSlotButton b : QuickSlotButtonAccess.spdcoop$quickslots()) if (b != null && b.visible) until = Math.min(until, b.left());
		return until - 1;
	}

	@Override protected void onClick() { HeroControls.get().heal(); }
	@Override protected void onRightClick() { HeroControls.get().healWheel(); }

	@Override
	protected boolean onLongClick() {
		HeroControls.get().healWheel();
		return true;
	}

	@Override protected String hoverText() { return shown == null ? "Nothing That Heals" : "Heal: " + Messages.titleCase(shown.name()); }
}
