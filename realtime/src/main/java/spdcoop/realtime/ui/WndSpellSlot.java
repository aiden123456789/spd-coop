package spdcoop.realtime.ui;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.watabou.noosa.NinePatch;
import spdcoop.api.SpellSlots;

/** The tome was picked for a quickslot: asks which of its spells goes there, or the whole book. */
public final class WndSpellSlot extends Window {
	/** The book itself is on its way to the slot, so nobody has to be asked again. */
	public static boolean whole;

	public WndSpellSlot(int slot, Item tome) {
		SpellPages pages = new SpellPages();
		for (int tier = 1; tier <= Talent.MAX_TALENT_TIERS; tier++) {
			for (ClericSpell s : ClericSpell.getSpellList(Dungeon.hero, tier)) {
				Pick b = new Pick(slot, s);
				add(b);
				pages.add(s, b);
			}
		}
		int w = pages.width();
		IconTitle title = new IconTitle(new ItemSprite(tome), "Which Spell For Quickslot " + (slot + 1) + "?");
		title.setRect(0, 0, w, 0);
		add(title);
		float y = pages.place(this, title.bottom() + 4);
		RedButton all = new RedButton("The Whole Book") {
			@Override
			protected void onClick() {
				WndSpellSlot.this.hide();
				whole = true;
				try {
					QuickSlotButton.set(slot, tome);
				} finally {
					whole = false;
				}
			}
		};
		all.setRect(0, y, w, 16);
		add(all);
		resize(w, (int) Math.ceil(PixelScene.align(all.bottom())));
	}

	private final class Pick extends IconButton {
		private final int slot;
		private final ClericSpell spell;
		private NinePatch back;

		Pick(int slot, ClericSpell spell) {
			super(new HeroIcon(spell));
			this.slot = slot;
			this.spell = spell;
			back = Chrome.get(Chrome.Type.TOAST);
			addToBack(back);
		}

		@Override
		protected void layout() {
			super.layout();
			if (back == null) return;
			back.size(width, height);
			back.x = x;
			back.y = y;
		}

		@Override
		protected void onClick() {
			WndSpellSlot.this.hide();
			SpellSlots.put(slot, spell);
		}

		@Override protected String hoverText() { return "_" + com.shatteredpixel.shatteredpixeldungeon.messages.Messages.titleCase(spell.name()) + "_\n" + spell.shortDesc(); }
	}
}
