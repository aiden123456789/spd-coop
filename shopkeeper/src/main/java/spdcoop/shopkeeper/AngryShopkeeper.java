package spdcoop.shopkeeper;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ImpShopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import spdcoop.api.Goods;
import spdcoop.api.Players;
import spdcoop.api.WhenAllFall;
import spdcoop.api.ShopFight;

/**
 * A shopkeeper who has had enough. He takes the best value of each stat, dodge included, from
 * the creatures of his region (see {@link Region}), and a little more. His health is shown like a boss's.
 *
 * <p>Beside his enemy he always uses his fists. At range he takes turns: one spell, one step
 * closer. The casting goes through canAttack and doAttack, the same way the game's own casters
 * work, so the real-time mod's wind-up and cooldown apply to him without knowing about him.
 */
public final class AngryShopkeeper extends Mob implements ShopFight, WhenAllFall {
	private static final String FLOOR = "floor", IMP = "imp", STOCK = "stock", CAST_NEXT = "cast_next", MINION = "minion",
			TO_CLOSE = "to_close", OPENS = "opens";

	/** His fists and his spells do this much more than those of whoever he has them from. */
	public static final int EXTRA = 5, EXTRA_SPELL = 10;

	/** He lasts longer than any of them too: this many times their health, armor and dodge. */
	public static final float HEALTH = 1.1f, ARMOR = 1.1f, DODGE = 1.2f;

	/** Things the player sold him and has not bought back. */
	public final ArrayList<Item> stock = new ArrayList<>();

	private Region region;
	private int floor;
	private boolean imp;
	/** At range: whether the next action is a spell rather than a step. */
	private boolean castNext = true;
	private boolean castThisTurn;
	private Spell last;
	private int casts;
	/** Actor id of his one living summon, or -1. */
	private int minion = -1;
	/** The door is still to go: that comes after the chain. */
	private boolean toClose;
	/** His first move is to call for help, if he knows how. */
	private boolean opens;
	private final ShopDoor door = new ShopDoor();
	/** Ids of the living heroes he has seen. A save does not hold them: he finds them again. */
	private final Set<Integer> foes = new HashSet<>();

	/** For loading a save. */
	public AngryShopkeeper() {}

	public AngryShopkeeper(int floor, boolean imp) {
		learn(floor, imp);
		HP = HT = Math.round(region.health * HEALTH);
	}

	private void learn(int floor, boolean imp) {
		this.floor = floor;
		this.imp = imp;
		region = Region.of(floor);
		spriteClass = imp ? KeeperSprites.Imp.class : KeeperSprites.Human.class;
		defenseSkill = Math.round(region.dodge * DODGE);
		baseSpeed = region.speed;
		EXP = region.exp;
		maxLvl = region.maxLevel;
		// Immune to being turned into an ally, which would strand his stock.
		properties.add(Property.MINIBOSS);
	}

	/** Starts the fight: whoever he could hit from where he stands is pulled beside him. A turn later the door is gone, and then he calls for help. */
	void confront(Char foe) {
		aggro(foe);
		enemySeen = true;
		BossHealthBar.assignBoss(this);
		yell("Thieves pay in blood!");
		door.home(pos);
		toClose = opens = true;
		Hook.pullAll(this);
		target = foe.pos;
		spend(TICK);
	}

	/** Before each of his turns. */
	private void mindTheDoor() {
		if (toClose) {
			// Whoever stands in the doorway is not left there.
			if (door.anyoneInside())
				for (int cell : door.ways()) if (Actor.findChar(cell) instanceof Hero h && h.isAlive()) Hook.pull(this, h);
			toClose = door.anyoneInside() && !door.close();
		}
	}

	/** Whether there is nobody left to fight: no living hero in the closed shop, or, where there is no door, none of those he fought. */
	private boolean won() {
		if (door.shut()) return !door.anyoneInside();
		boolean fought = !foes.isEmpty();
		Set<Integer> living = new HashSet<>();
		for (Hero h : Players.here.get()) {
			if (!h.isAlive()) continue;
			living.add(h.id());
			if (fieldOfView != null && fieldOfView.length == Dungeon.level.length() && fieldOfView[h.pos]) foes.add(h.id());
		}
		foes.retainAll(living);
		return fought && foes.isEmpty();
	}

	/** He is a peaceful shopkeeper again, who walks back to where he sells. Should there be another fight, he has all his health for it. */
	private Shopkeeper calmDown() {
		Mob m = minion();
		if (m != null) m.die(null);
		door.open();
		Actor.remove(this);
		Dungeon.level.mobs.remove(this);
		if (sprite != null) sprite.killAndErase();
		Shopkeeper keeper = imp ? new ImpShopkeeper() : new Shopkeeper();
		keeper.pos = pos;
		keeper.buybackItems.addAll(stock);
		((GuardOwner) keeper).spdcoop$guard().belongsAt(door.home() == -1 ? pos : door.home());
		GameScene.add(keeper);
		GLog.i("The shopkeeper calms down and goes back to his spot.");
		return keeper;
	}

	/** Everybody is dead, so nothing moves any more, and he could not walk: he is back in his spot right away. */
	@Override
	public void allFell() {
		Shopkeeper keeper = calmDown();
		int home = door.home(), from = keeper.pos;
		if (home == -1 || home == from || Actor.findChar(home) != null) return;
		keeper.pos = home;
		if (keeper.sprite != null) keeper.sprite.move(from, home);
	}

	/** For tests. */
	public boolean doorShut() { return door.shut(); }

	// ---- stats ----

	@Override public int damageRoll() { return region.strongest.damageRoll() + EXTRA; }
	@Override public int attackSkill(Char target) { return region.accuracy; }
	@Override public int drRoll() { return super.drRoll() + armor(region.toughest.drRoll()); }

	/** The part left over is a chance of one more, since a tenth of a small number would come to nothing. */
	private static int armor(int roll) {
		float more = roll * ARMOR;
		int sure = (int) more;
		return Random.Float() < more - sure ? sure + 1 : sure;
	}

	/** He does not use up one of the floor's monster places. */
	@Override public float spawningWeight() { return 0; }
	/** Like the peaceful shopkeeper, he stays when a floor is repopulated. */
	@Override public boolean reset() { return true; }

	public Region region() { return region; }
	/** For tests: how many spells he has cast since he appeared, and the latest. */
	public int casts() { return casts; }
	public Spell lastSpell() { return last; }

	@Override public String name() { return Messages.get(keeperClass(), "name"); }

	@Override
	public String description() {
		return "The shopkeeper has closed for the day and is coming for you. He hits harder than anything in this part of the dungeon, takes more, dodges better and knows as much magic.";
	}

	private Class<? extends Shopkeeper> keeperClass() { return imp ? ImpShopkeeper.class : Shopkeeper.class; }

	// ---- fighting ----

	@Override
	protected boolean act() {
		if (!BossHealthBar.isAssigned()) BossHealthBar.assignBoss(this);
		if (won()) {
			calmDown();
			return true;
		}
		mindTheDoor();
		castThisTurn = false;
		boolean result = super.act();
		// A step, or a turn spent stuck, is followed by a spell.
		if (!castThisTurn) castNext = true;
		return result;
	}

	@Override
	protected boolean canAttack(Char foe) {
		return super.canAttack(foe) || opens && help(foe) != null || castNext && !castable(foe).isEmpty();
	}

	@Override
	protected boolean doAttack(Char foe) {
		if (opens) {
			opens = false;
			Spell help = help(foe);
			if (help != null) {
				cast(help, foe);
				return true;
			}
		}
		if (super.canAttack(foe)) return super.doAttack(foe);
		List<Spell> options = castable(foe);
		if (options.isEmpty()) { // the foe moved out of line since canAttack
			spend(TICK);
			return true;
		}
		// Random, but not the same one twice running when there is a choice.
		if (options.size() > 1) options.remove(last);
		cast(Random.element(options), foe);
		return true;
	}

	/** The spell that brings him help right now, or null. */
	private Spell help(Char foe) {
		if (minion() != null || summonCell(foe) == -1) return null;
		return Random.element(region.spells.stream().filter(Spell::summons).toList()); // null if he knows none
	}

	/** The spells that would work on this foe right now. */
	private List<Spell> castable(Char foe) {
		List<Spell> out = new ArrayList<>();
		boolean clear = new Ballistica(pos, foe.pos, Ballistica.MAGIC_BOLT).collisionPos == foe.pos;
		for (Spell s : region.spells) if (s.summons() ? minion() == null && summonCell(foe) != -1 : clear) out.add(s);
		return out;
	}

	private void cast(Spell spell, Char foe) {
		castNext = false;
		castThisTurn = true;
		last = spell;
		casts++;
		spend(TICK);
		Invisibility.dispel(this);
		// Effects land at once; the picture is only a picture, so nothing waits for it.
		if (sprite instanceof KeeperSprites.Caster c && Game.scene() instanceof GameScene
				&& (sprite.visible || foe.sprite.visible)) c.showSpell(spell, foe);
		if (spell.summons()) {
			summon(spell, foe);
			return;
		}
		if (!hit(this, foe, true)) {
			foe.sprite.showStatus(CharSprite.NEUTRAL, foe.defenseVerb());
			return;
		}
		boolean harms = spell.max > 0;
		if (harms) spell.afflict(foe);
		int damage = harms ? Math.round(Random.NormalIntRange(spell.min, spell.max) * AscensionChallenge.statModifier(this)) : 0;
		foe.damage(damage + EXTRA_SPELL, spell.source());
		// A blow would thaw whoever has just been frozen.
		if (!harms && foe.isAlive()) spell.afflict(foe);
		if (foe == Dungeon.hero && !foe.isAlive()) {
			Badges.validateDeathFromEnemyMagic();
			Dungeon.fail(this);
			GLog.n(Messages.capitalize(Messages.get(Char.class, "kill", name())));
		}
	}

	// ---- summons: one at a time ----

	private Mob minion() {
		return Actor.findById(minion) instanceof Mob m && m.isAlive() && m.alignment == alignment ? m : null;
	}

	/**
	 * The free cell beside the foe that is nearest to him, or -1. Cells in his own line of fire
	 * are a last resort: a summon standing there would block every bolt after it.
	 */
	private int summonCell(Char foe) {
		List<Integer> line = new Ballistica(pos, foe.pos, Ballistica.MAGIC_BOLT).path;
		int best = -1, inLine = -1;
		for (int o : PathFinder.NEIGHBOURS8) {
			int cell = foe.pos + o;
			if (!Dungeon.level.insideMap(cell) || !Dungeon.level.passable[cell] || Actor.findChar(cell) != null) continue;
			if (fieldOfView == null || !fieldOfView[cell]) continue;
			if (line.contains(cell)) {
				inLine = cell;
				continue;
			}
			if (best == -1 || Dungeon.level.trueDistance(pos, cell) < Dungeon.level.trueDistance(pos, best)) best = cell;
		}
		return best != -1 ? best : inLine;
	}

	private void summon(Spell spell, Char foe) {
		int cell = summonCell(foe);
		Mob m;
		if (spell == Spell.SUMMON_WRAITH) {
			Wraith w = Wraith.spawnAt(cell, Wraith.class);
			if (w == null) return;
			w.adjustStats(4); // as strong as a spectral necromancer's
			m = w;
		} else {
			m = new Necromancer.NecroSkeleton();
			m.pos = cell;
			GameScene.add(m);
			Dungeon.level.occupyCell(m);
		}
		m.aggro(foe);
		minion = m.id();
	}

	// ---- winning ----

	/** However he goes, the door comes back. */
	@Override
	public void destroy() {
		super.destroy();
		toClose = false;
		door.open();
	}

	@Override
	public void die(Object cause) {
		Mob m = minion();
		if (m != null) m.die(null);
		freeStock();
		super.die(cause);
	}

	private void freeStock() {
		for (Heap h : Goods.everywhere.get()) {
			if (h.type != Heap.Type.FOR_SALE) continue;
			h.type = Heap.Type.HEAP;
			if (h.sprite != null) h.sprite.view(h);
		}
		for (Item i : stock) Dungeon.level.drop(i, pos).sprite.drop();
		stock.clear();
		Notes.remove(Notes.Landmark.SHOP);
		GLog.p("The shopkeeper is dead. Everything in the shop is yours.");
	}

	// ---- saves ----

	@Override
	public void storeInBundle(Bundle b) {
		super.storeInBundle(b);
		b.put(FLOOR, floor);
		b.put(IMP, imp);
		b.put(STOCK, stock);
		b.put(CAST_NEXT, castNext);
		b.put(MINION, minion);
		b.put(TO_CLOSE, toClose);
		b.put(OPENS, opens);
		door.store(b);
	}

	@Override
	public void restoreFromBundle(Bundle b) {
		learn(b.getInt(FLOOR), b.getBoolean(IMP));
		super.restoreFromBundle(b);
		stock.clear();
		for (Bundlable i : b.getCollection(STOCK)) if (i != null) stock.add((Item) i);
		castNext = b.getBoolean(CAST_NEXT);
		minion = b.getInt(MINION);
		toClose = b.getBoolean(TO_CLOSE);
		opens = b.getBoolean(OPENS);
		door.restore(b);
		// Also what a player's window goes by in a network game, where his turns are taken elsewhere.
		if (HP > 0) BossHealthBar.assignBoss(this);
	}
}
