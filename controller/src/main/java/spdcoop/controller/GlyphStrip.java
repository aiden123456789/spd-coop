package spdcoop.controller;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.InventoryPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.RadialMenu;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StatusPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTabbed;
import com.watabou.input.ControllerHandler;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.ui.Component;
import java.util.ArrayList;
import java.util.List;
import spdcoop.api.AbilityChoice;
import spdcoop.api.AttackMode;
import spdcoop.api.ClassItem;
import spdcoop.api.HeroControl;
import spdcoop.api.HeroControls;
import spdcoop.api.StepAim;
import spdcoop.api.RangedMenu;
import spdcoop.controller.logic.PadAction;
import spdcoop.controller.logic.PadMap;
import spdcoop.controller.logic.PadNames;
import spdcoop.controller.logic.PadTips;
import spdcoop.controller.mixin.GameSceneAccess;
import spdcoop.controller.mixin.GameToolbarAccess;
import spdcoop.controller.mixin.InventoryPaneAccess;
import spdcoop.controller.mixin.StatusPaneAccess;
import spdcoop.controller.mixin.WndBagAccess;
import spdcoop.controller.sdl.PadDevice;

/**
 * A row along the bottom of the dungeon with the controller's buttons and what they do right now. It has
 * the bottom of the screen to itself: the toolbar, the inventory and a status pane down there move up.
 */
public final class GlyphStrip extends Group {
	private static final float HEIGHT = 11, GAP = 6, EDGE = 3, OFF = 0.35f;
	/** A controller has been used. Touching the mouse afterwards does not take the row away again. */
	private static boolean used;

	private final float bottom;
	private String made = "";
	private boolean raised;

	/** @param inset what the screen itself keeps free at the bottom */
	public GlyphStrip(float inset) { bottom = PixelScene.uiCamera.height - inset; }

	@Override
	public void update() {
		super.update();
		used |= ControllerHandler.controllerActive;
		PadDevice d = used && PadSettings.glyphs() ? Pads.device() : null;
		visible = d != null && Dungeon.hero != null && Dungeon.level != null;
		if (visible || raised) raise(visible ? HEIGHT : 0);
		raised = visible;
		if (!visible) {
			if (!made.isEmpty()) clear();
			made = "";
			return;
		}
		List<Row> tips = rows(tips());
		PadNames.Family family = Pads.family(d);
		StringBuilder now = new StringBuilder(d.profile()).append(family);
		for (Row t : tips) now.append(t.off() ? '~' : '|').append(t.label()).append(' ').append(t.inputs());
		if (now.toString().equals(made)) return;
		made = now.toString();
		build(tips, family, d.known());
	}

	private void build(List<Row> tips, PadNames.Family family, boolean known) {
		clear();
		ColorBlock back = new ColorBlock(PixelScene.uiCamera.width, HEIGHT, 0xAA000000);
		back.y = bottom - HEIGHT;
		add(back);
		List<List<PadGlyph>> glyphs = new ArrayList<>();
		List<RenderedTextBlock> labels = new ArrayList<>();
		List<Float> widths = new ArrayList<>();
		List<Boolean> off = new ArrayList<>();
		for (Row t : tips) {
			List<PadGlyph> row = new ArrayList<>();
			float w = 0;
			for (String in : t.inputs()) {
				PadGlyph g = PadGlyph.of(in, family, known);
				if (g == null) continue;
				row.add(g);
				w += g.width() + 1;
			}
			if (row.isEmpty()) continue; // no button does this
			RenderedTextBlock label = PixelScene.renderTextBlock(t.label(), 6);
			glyphs.add(row);
			off.add(t.off());
			labels.add(label);
			widths.add(w + 1 + label.width());
		}
		int fit = PadTips.fitting(widths, GAP, PixelScene.uiCamera.width - 2 * EDGE);
		float x = EDGE;
		for (int i = 0; i < labels.size(); i++) {
			RenderedTextBlock label = labels.get(i);
			if (i >= fit) {
				label.destroy();
				continue;
			}
			if (off.get(i)) label.alpha(OFF);
			for (PadGlyph g : glyphs.get(i)) {
				if (off.get(i)) g.alpha(OFF);
				g.x = x;
				g.y = bottom - HEIGHT + 1;
				PixelScene.align(g);
				add(g);
				x += g.width() + 1;
			}
			label.setPos(x + 1, bottom - HEIGHT + (HEIGHT - label.height()) / 2);
			PixelScene.align(label);
			add(label);
			x += 1 + label.width() + GAP;
		}
	}

	/** What some buttons do, by their names in the button map. */
	private record Row(String label, List<String> inputs, boolean off) {}

	/** With the items on the extra abilities, after the ability button. */
	private static List<Row> rows(List<PadTips.Tip> tips) {
		List<Row> out = new ArrayList<>();
		int after = -1;
		for (PadTips.Tip t : tips) {
			PadAction.Kind kind = t.buttons().size() == 1 ? Pads.map().kind(t.buttons().get(0)) : PadAction.Kind.PRESS;
			out.add(new Row((kind == PadAction.Kind.PRESS ? "" : kind.title + ": ") + t.label(), t.buttons().stream().map(Pads::input).toList(), t.off()));
			if (t.buttons().contains(PadAction.MODE)) after = out.size();
		}
		PadTips.Place place = place();
		if (place != PadTips.Place.WALKING && place != PadTips.Place.CURSOR && place != PadTips.Place.SLOT) return out;
		if (after < 0) after = Math.min(1, out.size());
		for (PadAction a : PadAction.EXTRAS) {
			String input = Pads.input(a);
			if (input.isEmpty() || !AbilityChoice.made(Dungeon.hero, a.name())) continue;
			Item item = AbilityChoice.item(Dungeon.hero, a.name());
			boolean own = AbilityChoice.own(Dungeon.hero, a.name());
			PadAction.Kind kind = Pads.map().kind(a);
			out.add(after++, new Row((kind == PadAction.Kind.PRESS ? "" : kind.title + ": ") + (own ? "Class ability" : item == null ? "None left" : Messages.titleCase(item.name())), List.of(input), item == null && !own));
		}
		return out;
	}

	private static List<PadTips.Tip> tips() {
		Char foe = Foes.best();
		HeroControl control = HeroControls.get();
		Boolean auto = control != null && control.realTime() ? control.attackMode() == AttackMode.AUTO : null;
		List<PadTips.Tip> tips = PadTips.list(place(), foe != null, foe != null && Dungeon.hero.canAttack(foe), auto, ability(), Pads.driver().paneState(), Pads.map());
		boolean others = control != null && control.watching();
		return tips.stream().filter(t -> others || !t.label().equals(PadTips.OTHERS)).toList();
	}

	private static String ability() {
		Hero h = Dungeon.hero;
		boolean own = ActionIndicator.action != null;
		PadMap map = Pads.map();
		String change = PadTips.also(map, PadAction.MODE, "Change", PadAction.CHOOSE_ABILITY);
		if (AbilityChoice.own(h, AbilityChoice.ABILITY)) return "Class ability" + change;
		if (!AbilityChoice.made(h) && h.heroClass == HeroClass.DUELIST && ClassItem.of(h) != null) return "Weapon ability" + change;
		if (!AbilityChoice.made(h)) return own || ClassItem.of(h) != null ? "Ability" + change : "Choose item";
		Item item = AbilityChoice.item(h);
		return (item == null ? "None left" : Messages.titleCase(item.name())) + change;
	}

	private static PadTips.Place place() {
		Window w = PadDriver.topWindow(Game.scene());
		if (w instanceof ItemWheel i) return i.putting() ? PadTips.Place.PUTTING : PadTips.Place.WHEEL;
		if (w instanceof RangedMenu) return PadTips.Place.RANGED;
		if (w instanceof RadialMenu) return PadTips.Place.HEALING;
		if (w instanceof WndBag b) return ((WndBagAccess) b).spdcoop$selector() == null ? PadTips.Place.BAG : PadTips.Place.TABS;
		if (w != null) return w instanceof WndTabbed ? PadTips.Place.TABS : PadTips.Place.WINDOW;
		if (!Dungeon.hero.isAlive()) return PadTips.Place.FALLEN;
		if (GameSceneAccess.spdcoop$cellSelector() != null && PadDriver.aiming()) return PadDriver.examining() ? PadTips.Place.EXAMINING : StepAim.beside() ? PadTips.Place.STEPPING : StepAim.active() ? PadTips.Place.PLACING : PadTips.Place.AIMING;
		if (Pads.driver().putting()) return PadTips.Place.PUTTING;
		if (Pads.inPane()) {
			InventoryPane pane = InventoryPaneAccess.spdcoop$instance();
			return pane != null && pane.isSelecting() ? PadTips.Place.CHOOSING : PadTips.Place.PANE;
		}
		if (!PadCursor.shown()) return PadTips.Place.WALKING;
		ToolRow.Tool tool = ToolRow.under();
		return tool != null && tool.slot() >= 0 ? PadTips.Place.SLOT : PadTips.Place.CURSOR;
	}

	/** Keeps everything at the bottom this far up; the game puts the toolbar back when the inventory opens. */
	private void raise(float by) {
		if (!(Game.scene() instanceof GameToolbarAccess scene)) return;
		float under = bottom - by;
		boolean moved = false;
		InventoryPane pane = InventoryPaneAccess.spdcoop$instance();
		if (pane != null) {
			moved = put(pane, under);
			if (pane.visible) under = pane.top();
		}
		moved |= put(scene.spdcoop$toolbar(), under);
		if (SPDSettings.interfaceSize() > 0) moved |= put(scene.spdcoop$status(), bottom - by);
		if (moved) GameScene.layoutTags();
	}

	private static boolean put(Component c, float under) {
		if (c == null) return false;
		float h = c instanceof StatusPane ? 39 : c.height(); // the pane does not know its own height
		if (Math.abs(c.top() + h - under) < 0.01f) return false;
		c.setPos(c.left(), under - h);
		if (c instanceof StatusPaneAccess s) s.spdcoop$lastLevel(-1); // the number only moves when it is written
		return true;
	}
}
