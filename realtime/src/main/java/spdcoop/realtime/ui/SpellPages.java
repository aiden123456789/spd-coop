package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.Trinity;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import spdcoop.api.SpellKind;

/**
 * The pages of a cleric's spellbook, in one window: first a button for each kind of spell, with its picture and name, and behind
 * each of those the spells of that kind, with the level they came with. Everything is made at once, and turning a page only
 * shows other parts of it.
 */
public final class SpellPages {
	private static final int CELL = 26, BUTTON = 20, LABEL = 7, WIDTH = 126, GAP = 2, KIND = 24, BACK = 16, TOP = 78;

	private final Window in;
	private final boolean low;
	private final Map<SpellKind, List<Component>> spells = new EnumMap<>(SpellKind.class);
	private final Map<Component, Integer> tiers = new HashMap<>();
	/** What is on each page. Null is the first. */
	private final Map<SpellKind, List<Gizmo>> pages = new HashMap<>();
	private final Map<SpellKind, Float> ends = new HashMap<>();
	private SpellKind now;

	/** {@code low} for a window that lies just above the toolbar on a small screen, as the game's own spellbook does. */
	public SpellPages(Window in, boolean low) {
		this.in = in;
		this.low = low;
	}

	public int width() { return WIDTH; }

	/** The button of this spell, which is in the window already. */
	public void add(ClericSpell spell, Component button) {
		spells.computeIfAbsent(SpellKind.of(spell), k -> new ArrayList<>()).add(button);
		tiers.put(button, SpellKind.tier(Dungeon.hero, spell));
	}

	/**
	 * Places everything from {@code top} down, and shows the first page. {@code words} go on every page
	 * with spells, and {@code last} below the kinds. Either may be null.
	 */
	public void open(float top, RenderedTextBlock words, Component last) {
		List<Gizmo> page = page(null);
		float y = top;
		int half = (WIDTH - GAP) / 2, i = 0;
		for (SpellKind k : SpellKind.values()) {
			boolean above = k == SpellKind.TRINITY; // in the middle over the other four, for whoever has that ability
			if (above && !spells.containsKey(k)) continue;
			StyledButton b = new StyledButton(Chrome.Type.GREY_BUTTON_TR, k.title, 9) {
				@Override
				protected void onClick() {
					super.onClick();
					turn(k);
				}
			};
			b.icon(picture(k));
			b.textColor(k.color);
			b.leftJustify = true;
			in.add(b);
			if (above) b.setRect((WIDTH - TOP) / 2f, y, TOP, KIND);
			else b.setRect(i % 2 * (half + GAP), y, half, KIND);
			b.enable(spells.containsKey(k)); // there are none of some kinds to begin with
			page.add(b);
			if (above) y += KIND + 2 * GAP;
			else if (i++ % 2 == 1) y += KIND + GAP;
		}
		if (last != null) {
			last.setRect(0, y, WIDTH, BACK);
			page.add(last);
			y += BACK + GAP;
		}
		ends.put(null, y - GAP);
		if (words != null) words.maxWidth(WIDTH);
		for (SpellKind k : spells.keySet()) lay(k, top, words);
		turn(null);
	}

	private void lay(SpellKind k, float top, RenderedTextBlock words) {
		List<Gizmo> page = page(k);
		Image picture = picture(k);
		picture.x = 0;
		picture.y = top + (16 - picture.height()) / 2;
		PixelScene.align(picture);
		in.add(picture);
		page.add(picture);
		RenderedTextBlock name = text(page, k.title, 9);
		name.hardlight(k.color);
		name.setPos(20, top + (16 - name.height()) / 2);
		PixelScene.align(name);
		RedButton back = new RedButton("Back", 7) {
			@Override
			protected void onClick() {
				super.onClick();
				turn(null);
			}
		};
		in.add(back);
		back.setRect(WIDTH - 32, top, 32, BACK);
		page.add(back);
		float y = top + 20;
		if (words != null) {
			words.setPos(0, y);
			page.add(words);
			y = words.bottom() + 4;
		}
		List<Component> all = spells.get(k);
		int row = WIDTH / CELL;
		for (int i = 0; i < all.size(); i++) {
			Component b = all.get(i);
			if (i > 0 && i % row == 0) y += BUTTON + LABEL + 2;
			int here = Math.min(row, all.size() - i / row * row);
			float x = (WIDTH - here * CELL) / 2f + i % row * CELL + (CELL - BUTTON) / 2f;
			b.setRect(x, y, BUTTON, BUTTON);
			page.add(b);
			RenderedTextBlock level = text(page, "lvl " + tiers.get(b), 5);
			level.hardlight(0xAAAAAA);
			level.setPos(x + (BUTTON - level.width()) / 2, y + BUTTON + 1);
			PixelScene.align(level);
		}
		ends.put(k, y + BUTTON + LABEL + 1);
	}

	/** Back to the kinds. False if they are on the screen already. */
	public boolean back() {
		if (now == null) return false;
		turn(null);
		return true;
	}

	/** Turns to this page, or back to the first one for null. */
	private void turn(SpellKind to) {
		now = to;
		// Some parts are on several pages.
		for (List<Gizmo> page : pages.values()) for (Gizmo g : page) g.visible = g.active = false;
		for (Gizmo g : page(to)) {
			g.visible = true;
			if (to != null || !(g instanceof StyledButton b) || usable(b)) g.active = true;
		}
		in.resize(WIDTH, (int) Math.ceil(ends.get(to)));
		if (low && SPDSettings.interfaceSize() != 2 && GameScene.uiCamera != null)
			in.offset(0, Math.max(0, (int) (GameScene.uiCamera.height / 2 - 30 - ends.get(to) / 2)));
	}

	/** Whether this is a kind that the hero has spells of, or no kind at all. */
	private boolean usable(StyledButton b) {
		for (SpellKind k : SpellKind.values()) if (b.text().equals(k.title)) return spells.containsKey(k);
		return true;
	}

	private List<Gizmo> page(SpellKind k) { return pages.computeIfAbsent(k, x -> new ArrayList<>()); }

	private RenderedTextBlock text(List<Gizmo> page, String words, int size) {
		RenderedTextBlock t = PixelScene.renderTextBlock(words, size);
		in.add(t);
		page.add(t);
		return t;
	}

	/** The sign of the ability, a sword, a shield, a cross and a scroll. */
	private static Image picture(SpellKind k) {
		return switch (k) {
			case TRINITY -> new HeroIcon(new Trinity());
			case ATTACKS -> new ItemSprite(ItemSpriteSheet.SWORD);
			case BUFFS -> new ItemSprite(ItemSpriteSheet.ROUND_SHIELD);
			case HEALING -> new BuffIcon(BuffIndicator.HEALING, true);
			case UTILITY -> new ItemSprite(ItemSpriteSheet.SCROLL_ISAZ);
		};
	}
}
