package spdcoop.api;

import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Flash;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AssassinsBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dirk;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.PathFinder;
import java.util.function.Predicate;

/**
 * Picks the place for a Smoke Bomb, a duelist's Sneak, a monk's Dash or a cleric's Flash by walking there. Time stands still from the first press of the
 * button to the second. In between only the picture of the hero walks, through all they saw when it began, so that
 * nothing on the way happens to them. Their body stays behind where they stand, and what walks is as pale as somebody invisible.
 * A click on a place does both at once.
 *
 * <p>A Feint is simpler: time goes on, and the next tile beside her that the duelist moves to is the one.
 */
public final class StepAim {
	/** A host says this and the number of steps in place of whom something is for. */
	private static final int CODE = 100;
	/** How long the player has to pick a place, with friends or without. */
	public static final int SECONDS = 5;
	/** From here on, how far away the place may be instead, whatever the way there is like. */
	private static final int WITHIN = 1000;
	/** From here on the same, but in a straight line with nothing in the way. */
	private static final int LINE = 2000;
	/** The lowest of these, for the next tile beside the hero. */
	public static final int BESIDE = 99;
	/** Set by a host: which of its heroes are picking a place. */
	public static Predicate<Hero> host;

	/** What the rules last asked in this way, on a host. */
	private static CellSelector.Listener asked;
	private static int asks;

	private static CellSelector.Listener asking;
	/** Where the picture of the hero is, and the last place on its way where they can go, or -1. */
	private static int at, last;
	/** When the time of the player is over, by the clock of the computer, or 0. */
	private static long ends;
	private static boolean stays, walks, beside, within, line;
	private static boolean[] open;
	/** What stays behind where the hero stands, or null. */
	private static Image body;
	private static MovieClip.Animation floats;
	/** How long the player has, in words. */
	private static String limit = "";

	private StepAim() {}

	// ---- the rules

	/** Called for what the rules ask: a host passes it on to the player, and anywhere else it begins here. */
	public static CellSelector.Listener ask(CellSelector.Listener l, int steps, boolean mayStay) { return ask(l, CODE + steps * 2 + (mayStay ? 1 : 0)); }

	/** The same for the next tile that the hero moves to. */
	public static CellSelector.Listener askBeside(CellSelector.Listener l) { return ask(l, BESIDE); }

	/** For a cleric's Flash: every known place that is no further away than this. */
	public static CellSelector.Listener askWithin(CellSelector.Listener l, int tiles) { return ask(l, WITHIN + tiles); }

	/** For a monk's Dash: every place in sight that is no further away than this, and that nothing is in the way of. */
	public static CellSelector.Listener askLine(CellSelector.Listener l, int tiles) { return ask(l, LINE + tiles); }

	private static CellSelector.Listener ask(CellSelector.Listener l, int code) {
		if (host == null) return begin(l, code, SECONDS);
		asked = l;
		asks = code;
		return l;
	}

	public static boolean wants(CellSelector.Listener l) { return l != null && l == asked; }
	/** What a host says of what was asked last. */
	public static int code() { return asks; }
	/** Whether time stands still for it. */
	public static boolean stops(CellSelector.Listener l) { return wants(l) && asks >= CODE; }

	/** How far this weapon's Sneak goes, or 0 if it has none. */
	public static int steps(Item i) { return i instanceof AssassinsBlade ? 3 : i instanceof Dirk ? 4 : i instanceof Dagger ? 5 : 0; }

	/** Whether using this item asks in this way. */
	public static boolean from(Item i) {
		Hero h = Dungeon.hero;
		if (h == null) return false;
		if (i instanceof SpellSlot s) return s.spell instanceof Flash;
		if (i instanceof HolyTome) return within;
		if (i instanceof AbilitySlot a) return steps(a.weapon()) > 0 || line && (a.whole() || a.monk instanceof MonkEnergy.MonkAbility.Dash);
		return i instanceof ClassArmor ? h.armorAbility instanceof SmokeBomb || h.armorAbility instanceof Feint : h.heroClass == HeroClass.DUELIST && steps(i) > 0;
	}

	/** Whether time stands still because this hero is picking a place. */
	public static boolean still(Hero h) { return h.isAlive() && (host != null ? host.test(h) : active() && !beside && h == Dungeon.hero); }

	// ---- the window

	/** The same from what a host has said. */
	public static CellSelector.Listener begin(CellSelector.Listener l, int code, int seconds) {
		limit = seconds < 30 && code >= CODE ? " (" + seconds + " seconds)" : "";
		CellSelector.Listener out = begin(l, code);
		if (code >= CODE) ends = System.nanoTime() + seconds * 1_000_000_000L;
		return out;
	}

	private static CellSelector.Listener begin(CellSelector.Listener l, int code) {
		beside = code < CODE;
		line = code >= LINE;
		within = code >= WITHIN && !line;
		if (line || within) return begin(l, code - (line ? LINE : WITHIN), false);
		return begin(l, beside ? 1 : (code - CODE) / 2, !beside && (code - CODE) % 2 == 1);
	}

	private static CellSelector.Listener begin(CellSelector.Listener l, int steps, boolean mayStay) {
		Hero h = Dungeon.hero;
		at = h.pos;
		ends = 0;
		stays = mayStay;
		last = mayStay ? at : -1;
		walks = false;
		boolean[] way = new boolean[Dungeon.level.length()];
		for (int i = 0; i < way.length; i++) way[i] = Dungeon.level.passable[i] || Dungeon.level.avoid[i];
		PathFinder.buildDistanceMap(h.pos, way, within || line ? way.length : steps);
		open = new boolean[way.length];
		for (int i = 0; i < way.length; i++) open[i] = PathFinder.distance[i] != Integer.MAX_VALUE
				&& (line ? Dungeon.level.distance(h.pos, i) <= steps && Dungeon.level.heroFOV[i] && way[i] && (i == h.pos || new Ballistica(h.pos, i, Ballistica.PROJECTILE).collisionPos == i)
				: within ? Dungeon.level.distance(h.pos, i) <= steps && !Dungeon.level.solid[i] && (Dungeon.level.visited[i] || Dungeon.level.mapped[i]) : Dungeon.level.heroFOV[i]);
		return asking = new CellSelector.Listener() {
			@Override public void onSelect(Integer cell) {
				if (asking == this) asking = null; // time goes on
				if (cell == null) home();
				l.onSelect(cell);
				// The rules may have said no. A host's answer takes a moment, and until then the hero stays where they are going.
				if (cell != null && HeroControls.get() != null && !HeroControls.get().hosted()) home();
			}
			@Override public String prompt() { return beside ? "Move to a tile next to you to feint" : "Time stands still. Walk to a place and press again, or click one" + limit; }
		};
	}

	/** The player is picking a place in this window. */
	public static boolean active() { return asking != null; }

	/** The next tile that the hero moves to is the one. */
	public static boolean beside() { return active() && beside; }

	/** The screen is made anew, and what asked is gone. */
	public static void forget() { asking = null; }

	private static void home() {
		Hero h = Dungeon.hero;
		if (beside || h == null || h.sprite == null || h.sprite.parent == null || at == h.pos) return;
		h.sprite.interruptMotion();
		h.sprite.place(h.pos);
		h.sprite.idle();
		at = h.pos;
	}

	/** One step, unless the last one is not over yet. */
	public static void step(int dx, int dy) {
		Hero h = Dungeon.hero;
		if (!active() || dx == 0 && dy == 0) return;
		if (beside) {
			int to = h.pos + dx + dy * Dungeon.level.width();
			// Nobody means to go into a pit or a trap with the stick. A click still does it.
			if (free(h, to) && (Dungeon.level.passable[to] && !Dungeon.level.avoid[to] || h.flying)) GameScene.handleCell(to);
			return;
		}
		if (h.sprite == null || h.sprite.isMoving) return;
		int to = at + dx + dy * Dungeon.level.width();
		if (!open(to)) { // along the wall
			if (dx != 0 && dy != 0 && open(at + dx)) to = at + dx;
			else if (dx != 0 && dy != 0 && open(at + dy * Dungeon.level.width())) to = at + dy * Dungeon.level.width();
			else return;
		}
		h.sprite.move(at, to);
		at = to;
		if (lands(at)) last = at;
		walks = true;
	}

	/** Leaves the body behind, or gets back into it. */
	private static void soul() {
		CharSprite s = Dungeon.hero == null ? null : Dungeon.hero.sprite;
		if (!active() || beside || s == null || s.parent == null) {
			if (body == null) return;
			body.killAndErase();
			body = null;
			if (s == null) return;
			s.resetColor();
			if (s instanceof Hovers x) x.spdcoop$hover(0);
			if (Dungeon.hero.isAlive() && !s.isMoving) s.idle();
			return;
		}
		if (body != null && body.parent != s.parent) body = null; // from a screen that is gone
		if (body == null) {
			if (s.isMoving && !walks) return; // the last step from before
			if (!walks) s.idle();
			s.resetColor();
			body = new Image(s);
			body.flipHorizontal = s.flipHorizontal;
			body.frame(s.frame());
			body.alpha(s.alpha());
			body.point(s.worldToCamera(Dungeon.hero.pos));
			s.parent.addToBack(body);
			floats = new MovieClip.Animation(1, true);
			floats.frames(new TextureFilm(HeroSprite.tiers(), Dungeon.hero.tier(), 12, 15), 18); // as the game shows one who levitates
		}
		s.alpha(0.4f);
		s.play(floats);
		if (s instanceof Hovers x) x.spdcoop$hover(3 + (float) Math.sin(Game.timeTotal * 4));
	}

	/** Called every frame. */
	public static void frame() {
		if (active() && ends != 0 && System.nanoTime() >= ends) {
			ends = 0;
			int to = landing();
			if (to < 0) GameScene.cancel();
			else GameScene.handleCell(to);
		}
		soul();
		if (active() && walks && Dungeon.hero.sprite != null && !Dungeon.hero.sprite.isMoving) walks = false;
	}

	private static boolean free(Hero h, int cell) { return Dungeon.level.adjacent(h.pos, cell) && !Dungeon.level.solid[cell] && Actor.findChar(cell) == null; }

	private static boolean open(int cell) { return cell >= 0 && cell < open.length && open[cell]; }

	/** Where the hero would go now. */
	public static int at() { return at; }

	/** Where the hero goes when the time is over: where their picture is, or if somebody is there, or a hole or a trap, the last one before. -1 if there is none. */
	public static int landing() { return lands(at) ? at : last >= 0 && no(last) == null ? last : -1; }

	/** Whoever hovers over a hole can still choose to go down there, but the clock does not do that to them. */
	private static boolean lands(int cell) { return no(cell) == null && Dungeon.level.passable[cell]; }

	/** Why the hero cannot go there, or null. */
	private static String no(int cell) {
		return beside ? free(Dungeon.hero, cell) ? null : "Pick a free tile next to you."
				: !open(cell) ? "You cannot get there."
				: cell == Dungeon.hero.pos ? stays ? null : "Walk to another place first."
				: Actor.findChar(cell) != null ? "Somebody is standing there." : null;
	}

	/** Whether the hero can go there. Says why not. */
	public static boolean fits(int cell) {
		String no = no(cell);
		if (no == null) return true;
		GLog.w(no);
		Feel.refused.run();
		return false;
	}

	/** The button again: go where the picture of the hero stands. A Feint is called off. */
	public static void confirm() {
		if (!active()) return;
		if (beside) GameScene.cancel();
		else if (fits(at)) GameScene.handleCell(at);
	}
}
