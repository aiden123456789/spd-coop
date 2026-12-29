package spdcoop.controller;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.input.ControllerHandler;
import com.watabou.noosa.Game;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.ui.Component;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import spdcoop.controller.logic.PadAction;
import spdcoop.controller.logic.PadMap;
import spdcoop.controller.logic.PadNames;
import spdcoop.controller.logic.PadReader;
import spdcoop.controller.sdl.PadDevice;

/**
 * Everything that a button can do in one list, with what does it: a press of one of two buttons, holding one, or double tapping
 * one. An action goes by one of these only. Every change is saved at once.
 */
public final class WndPadButtons extends Window {
	private static final int ROW = 13, GAP = 1, TAB = 15, HEAD = 11;

	/** A place for a button: how the action is done, and which of its buttons this is. */
	private record Cell(PadAction.Kind kind, int place) {}

	private static final List<Cell> CELLS = List.of(new Cell(PadAction.Kind.PRESS, 0), new Cell(PadAction.Kind.PRESS, 1), new Cell(PadAction.Kind.HOLD, 0), new Cell(PadAction.Kind.DOUBLE, 0));

	private final String profile;
	private final boolean known;
	private final PadNames.Family family;
	private final ScrollPane pane;
	private final List<PadAction> actions;
	/** Where the title of each part of the list is, and the button after it. */
	private final float[] heads = new float[PadAction.Page.values().length];
	private final int[] firsts = new int[heads.length];

	public WndPadButtons() { this(Pads.device(), null); }

	/** Begins at this part of the list. */
	static WndPadButtons at(PadAction.Page page) {
		WndPadButtons w = new WndPadButtons();
		WindowNav.startOn(w.firsts[page.ordinal()]);
		w.pane.scrollTo(0, w.heads[page.ordinal()]);
		return w;
	}

	private WndPadButtons(PadDevice d, String note) {
		super(0, 0, com.shatteredpixel.shatteredpixeldungeon.Chrome.get(com.shatteredpixel.shatteredpixeldungeon.Chrome.Type.WINDOW));
		profile = d == null ? PadDevice.GAMEPAD : d.profile();
		known = d == null || d.known();
		family = Pads.family(d);
		actions = Arrays.stream(PadAction.values()).filter(map()::shown).toList();

		int w = (int) Math.min(PixelScene.landscape() ? 244 : 170, PixelScene.uiCamera.width - 12);
		float cell = Math.min(34, w * 0.6f / CELLS.size()), names = w - 3 - cell * CELLS.size();
		RenderedTextBlock title = PixelScene.renderTextBlock(d == null ? "Controller buttons" : d.name(), 8);
		title.hardlight(TITLE_COLOR);
		title.maxWidth(w);
		title.setPos((w - title.width()) / 2, 0);
		add(title);
		RenderedTextBlock text = PixelScene.renderTextBlock(note != null ? note : d == null ? "No controller found. Plug one in, or press a button on it."
				: family == null ? "This controller doesn't say what is printed on it. Pick what it looks like at the bottom."
				: "Pick a place to change it. An action is either pressed, held or double tapped.", 5);
		text.maxWidth(w);
		text.setPos(0, title.bottom() + 2);
		add(text);

		// These stay where they are while the list moves.
		float y = text.bottom() + 3, high = 0;
		for (int i = 0; i < CELLS.size(); i++) {
			RenderedTextBlock head = PixelScene.renderTextBlock(CELLS.get(i).kind().title, 5);
			head.maxWidth((int) cell);
			head.align(RenderedTextBlock.CENTER_ALIGN);
			head.hardlight(TITLE_COLOR);
			head.setPos(names + i * cell + (cell - GAP - head.width()) / 2, y);
			PixelScene.align(head);
			add(head);
			high = Math.max(high, head.height());
		}
		y += high + 2;

		float room = Math.max(3 * ROW, PixelScene.uiCamera.height - 16 - y - 2 - TAB);
		resize(w, (int) Math.ceil(y + room + 2 + TAB)); // a pane goes by where its window is
		Component list = new Component();
		add(pane = new ScrollPane(list));
		float at = 0;
		PadAction.Page page = null;
		for (int i = 0; i < actions.size(); i++) {
			PadAction a = actions.get(i);
			if (a.page != page) {
				page = a.page;
				at += i == 0 ? 0 : 4;
				heads[page.ordinal()] = at;
				firsts[page.ordinal()] = i * CELLS.size();
				RenderedTextBlock head = PixelScene.renderTextBlock(page.title, 8);
				head.hardlight(TITLE_COLOR);
				head.setPos(0, at);
				list.add(head);
				at += HEAD;
			}
			at += row(list, a, i * CELLS.size(), at, names, cell) + GAP;
		}
		list.setSize(w, at);
		pane.setRect(0, y, w, room);
		y += room + 2;

		RedButton reset = new RedButton("Reset all", 7) {
			@Override protected void onClick() {
				PadMap m = map();
				m.reset();
				Pads.save(profile, m);
				reopen("All buttons are back to how they were at first.");
			}
		};
		reset.setRect(0, y, w * 0.28f - GAP, TAB);
		add(reset);
		PadNames.Family look = Pads.look();
		RedButton pictures = new RedButton((look == null ? "Auto: " : "") + (family == null ? "numbers" : family.title), 6) {
			@Override protected void onClick() {
				int next = look == null ? 0 : look.ordinal() + 1;
				Pads.look(next < PadNames.Family.values().length ? PadNames.Family.values()[next] : null);
				WindowNav.startOn(actions.size() * CELLS.size() + 1);
				reopen(Pads.look() == null ? "Shows the buttons of the controller that is found." : null);
			}
		};
		pictures.setRect(w * 0.28f, y, w * 0.48f - GAP, TAB);
		add(pictures);
		RedButton done = new RedButton("Done", 7) {
			@Override protected void onClick() { hide(); }
		};
		done.setRect(w * 0.76f, y, w * 0.24f, TAB);
		add(done);
	}

	private PadMap map() { return Pads.map(profile, known); }

	/** Returns how high it is. {@code spot}: where its first button is among all of the window's, in order. */
	private float row(Component list, PadAction a, int spot, float y, float names, float width) {
		RenderedTextBlock label = PixelScene.renderTextBlock(a.title, 6);
		label.maxWidth((int) names - 2);
		float high = Math.max(ROW, label.height() + 1);
		label.setPos(0, y + (high - label.height()) / 2);
		PixelScene.align(label);
		list.add(label);
		for (int i = 0; i < CELLS.size(); i++) {
			Cell c = CELLS.get(i);
			int its = spot + i;
			boolean can = a.allows(c.kind());
			PadGlyph picture = PadGlyph.of(map().input(a, c.kind(), c.place()), family, known);
			RedButton b = new RedButton(picture == null ? can ? "-" : "" : "", 5) {
				@Override protected void createChildren() {
					super.createChildren();
					hotArea.blockLevel = PointerArea.NEVER_BLOCK; // the list can be dragged by them
				}

				@Override protected void onClick() {
					if (!can) {
						again(its, a.title + " can only be pressed. Menus need it at once.");
						return;
					}
					Game.scene().addToFront(new WndPress(a, c.kind(), c.place(), profile, known, note -> again(its, note)));
				}
			};
			if (picture != null) b.icon(picture);
			if (!can) b.alpha(0.3f);
			b.setRect(names + i * width, y, width - GAP, high);
			list.add(b);
		}
		return high;
	}

	/** Opens it anew, back where the player was. */
	private void again(int spot, String note) {
		float scrolled = pane.content().camera.scroll.y;
		WindowNav.startOn(spot);
		reopen(note).pane.scrollTo(0, scrolled);
	}

	private WndPadButtons reopen(String note) {
		hide();
		WndPadButtons w = new WndPadButtons(Pads.device(), note);
		Game.scene().addToFront(w);
		return w;
	}

	/** To the next part of the list, or to the one before. */
	void jump(int dir) {
		List<Spot> all = WindowNav.spots(this);
		int at = all.indexOf(WindowNav.current(this)), part = 0;
		for (int i = 0; i < firsts.length; i++) if (at >= firsts[i]) part = i;
		part = Math.floorMod(part + dir, firsts.length);
		if (firsts[part] >= all.size()) return;
		WindowNav.go(this, all.get(firsts[part]));
		pane.scrollTo(0, heads[part]);
	}

	/** Shows the title of a part with its first row. */
	@Override
	public synchronized void update() {
		super.update();
		if (!ControllerHandler.controllerActive || PadCursor.shown()) return;
		int at = WindowNav.spots(this).indexOf(WindowNav.current(this));
		for (int i = 0; i < firsts.length; i++)
			if (at >= firsts[i] && at < firsts[i] + CELLS.size() && pane.content().camera.scroll.y > heads[i]) pane.scrollTo(0, heads[i]);
	}

	// ---- waiting for a button

	private static WndPress waiting;
	/** After a button was taken nothing else happens until it is let go. */
	private static boolean draining;

	/** Gives the open question, if there is one, what is pressed. True while the controller belongs to it. */
	static boolean capture(Map<String, Float> inputs) {
		if (draining) draining = inputs.values().stream().anyMatch(v -> v >= PadReader.UP);
		if (draining) return true;
		if (waiting == null) return false;
		if (waiting.parent == null) {
			waiting = null;
			return false;
		}
		waiting.see(inputs);
		return true;
	}

	/** Waits for a button to give to an action. */
	static final class WndPress extends Window {
		private static final float PATIENCE = 8, CLEARLY = 0.7f;
		private final PadAction action;
		private final PadAction.Kind kind;
		private final int place;
		private final String profile;
		private final boolean known;
		private final Consumer<String> after;
		private boolean armed;
		private float left = PATIENCE;

		/** {@code after}: gets what there is to say about it, or null. */
		WndPress(PadAction action, PadAction.Kind kind, int place, String profile, boolean known, Consumer<String> after) {
			super(0, 0, com.shatteredpixel.shatteredpixeldungeon.Chrome.get(com.shatteredpixel.shatteredpixeldungeon.Chrome.Type.WINDOW));
			this.action = action;
			this.kind = kind;
			this.place = place;
			this.profile = profile;
			this.known = known;
			this.after = after;
			int w = 120;
			RenderedTextBlock text = PixelScene.renderTextBlock(switch (kind) {
				case PRESS -> "Press the button, trigger or stick direction for _" + action.title + "_.";
				case HOLD -> "Press the button that you want to _hold_ for _" + action.title + "_.";
				case DOUBLE -> "Press the button that you want to _double tap_ for _" + action.title + "_.";
			}, 7);
			text.maxWidth(w);
			add(text);
			RedButton clear = new RedButton("Clear", 7) {
				@Override protected void onClick() {
					PadMap m = Pads.map(profile, known);
					String was = m.input(action, kind, place);
					boolean ok = was.isEmpty() || m.clear(action, place);
					Pads.save(profile, m);
					finish(ok ? null : action.title + " needs at least one button.");
				}
			};
			clear.setRect(0, text.bottom() + 4, w / 2f - GAP, TAB);
			add(clear);
			RedButton keep = new RedButton("Keep", 7) {
				@Override protected void onClick() { finish(null); }
			};
			keep.setRect(w / 2f, clear.top(), w / 2f, TAB);
			add(keep);
			resize(w, (int) Math.ceil(keep.bottom()));
			waiting = this;
		}

		@Override public void update() {
			super.update();
			if ((left -= Game.elapsed) <= 0) finish(null);
		}

		@Override public void destroy() {
			super.destroy();
			if (waiting == this) waiting = null;
		}

		private void see(Map<String, Float> inputs) {
			if (!armed) { // the press that opened this must end first
				armed = inputs.values().stream().allMatch(v -> v < PadReader.UP);
				return;
			}
			String most = null;
			for (Map.Entry<String, Float> e : inputs.entrySet())
				if (e.getValue() >= CLEARLY && (most == null || e.getValue() > inputs.get(most))) most = e.getKey();
			PadDevice d = Pads.device();
			if (most == null || d == null) return;
			draining = true;
			// It may come from another controller than the list was opened with. Then that one's map changes.
			PadMap m = Pads.map(d.profile(), d.known());
			PadMap.Change c = m.assign(action, kind, place, most);
			Pads.save(d.profile(), m);
			String name = PadNames.of(most, Pads.family(d), d.known());
			finish(c.done() ? c.from() == null ? null : name + " was " + c.from().title + ". " + (m.inputs(c.from()).isEmpty() ? "That has no button now." : "That now has another button.")
					: c.from() == null ? null : c.from().direct() && kind == PadAction.Kind.HOLD ? name + " is for " + c.from().title + ", which goes on for as long as it is held. Pick another button." : name + " is the only button for " + c.from().title + ". Give that another one first.");
		}

		private void finish(String note) {
			hide();
			after.accept(note);
		}
	}
}
