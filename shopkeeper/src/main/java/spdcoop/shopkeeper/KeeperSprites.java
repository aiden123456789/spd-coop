package spdcoop.shopkeeper;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ImpSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ShopkeeperSprite;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;

/**
 * The game's own shopkeeper pictures, loaded from the player's copy, with the attack and spell
 * movements the peaceful ones never needed.
 */
public final class KeeperSprites {
	private KeeperSprites() {}

	interface Caster {
		void showSpell(Spell spell, Char foe);
		/** The movement alone: nothing in the rules waits for it. */
		void showPunch(int cell);
	}

	public static class Human extends ShopkeeperSprite implements Caster {
		public Human() {
			TextureFilm film = new TextureFilm(texture, 14, 14);
			attack = new Animation(12, false);
			attack.frames(film, 0, 1, 0);
			zap = attack.clone();
		}

		@Override public void showSpell(Spell spell, Char foe) { show(this, spell, foe); }
		@Override public void showPunch(int cell) { attack(cell, this::idle); }

		@Override
		public void onComplete(Animation anim) {
			if (anim == zap) idle();
			super.onComplete(anim);
		}
	}

	public static class Imp extends ImpSprite implements Caster {
		public Imp() {
			TextureFilm film = new TextureFilm(texture, 12, 14);
			attack = new Animation(12, false);
			attack.frames(film, 1, 3, 0);
			zap = attack.clone();
		}

		@Override public void showSpell(Spell spell, Char foe) { show(this, spell, foe); }
		@Override public void showPunch(int cell) { attack(cell, this::idle); }

		@Override
		public void onComplete(Animation anim) {
			if (anim == zap) idle();
			super.onComplete(anim);
		}
	}

	private static void show(CharSprite s, Spell spell, Char foe) {
		s.zap(foe.pos);
		if (spell.summons()) {
			Sample.INSTANCE.play(Assets.Sounds.CHARGEUP);
		} else if (spell.bolt < 0) {
			s.parent.add(new Lightning(s.center(), foe.sprite.destinationCenter(), null));
			Sample.INSTANCE.play(Assets.Sounds.LIGHTNING);
		} else {
			MagicMissile.boltFromChar(s.parent, spell.bolt, s, foe.pos, null);
			Sample.INSTANCE.play(Assets.Sounds.ZAP);
		}
	}
}
