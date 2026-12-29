package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import spdcoop.api.SpellKind;

/** Lays out a cleric's spells by what they are for. Each kind has its picture and name on the left, and each spell the level it came with below it. */
public final class SpellPages {
	private static final int HEAD = 34, CELL = 23, BUTTON = 20, LABEL = 7, NARROW = 126, MOST = 8;

	private final Map<SpellKind, List<Component>> kinds = new EnumMap<>(SpellKind.class);
	private final Map<Component, Integer> tiers = new java.util.HashMap<>();

	public void add(ClericSpell spell, Component button) {
		kinds.computeIfAbsent(SpellKind.of(spell), k -> new ArrayList<>()).add(button);
		tiers.put(button, SpellKind.tier(Dungeon.hero, spell));
	}

	/** How many go side by side. Lying down there is room for all of a kind, and not much below. */
	private int row() {
		int least = (NARROW - HEAD) / CELL, most = kinds.values().stream().mapToInt(List::size).max().orElse(0);
		return PixelScene.landscape() ? Math.max(least, Math.min(most, MOST)) : least;
	}

	public int width() { return Math.max(NARROW, HEAD + row() * CELL); }

	/** Places everything from {@code y} down, and says where it ends. The buttons are in the window already. */
	public float place(Window in, float y) {
		int row = row(), w = width();
		boolean first = true;
		for (Map.Entry<SpellKind, List<Component>> kind : kinds.entrySet()) {
			if (!first) {
				ColorBlock line = new ColorBlock(w, 1, 0xFF000000);
				line.y = y;
				in.add(line);
				y += 3;
			}
			first = false;
			Image picture = picture(kind.getKey());
			picture.x = (HEAD - 4 - picture.width()) / 2;
			picture.y = y + (16 - picture.height()) / 2;
			PixelScene.align(picture);
			in.add(picture);
			RenderedTextBlock name = text(in, kind.getKey().title, 6);
			name.hardlight(kind.getKey().color);
			name.setPos((HEAD - 4 - name.width()) / 2, y + 18);
			PixelScene.align(name);
			int i = 0;
			for (Component b : kind.getValue()) {
				if (i > 0 && i % row == 0) y += BUTTON + LABEL + 1;
				float x = HEAD + i % row * CELL;
				b.setRect(x, y, BUTTON, BUTTON);
				RenderedTextBlock level = text(in, "lvl " + tiers.get(b), 5);
				level.hardlight(0xAAAAAA);
				level.setPos(x + (BUTTON - level.width()) / 2, y + BUTTON + 1);
				PixelScene.align(level);
				i++;
			}
			y += BUTTON + LABEL + 2;
		}
		return y;
	}

	private static RenderedTextBlock text(Window in, String words, int size) {
		RenderedTextBlock t = PixelScene.renderTextBlock(words, size);
		in.add(t);
		return t;
	}

	/** A sword, a shield, a cross and a scroll. */
	private static Image picture(SpellKind k) {
		return switch (k) {
			case ATTACKS -> new ItemSprite(ItemSpriteSheet.SWORD);
			case BUFFS -> new ItemSprite(ItemSpriteSheet.ROUND_SHIELD);
			case HEALING -> new BuffIcon(BuffIndicator.HEALING, true);
			case UTILITY -> new ItemSprite(ItemSpriteSheet.SCROLL_ISAZ);
		};
	}
}
