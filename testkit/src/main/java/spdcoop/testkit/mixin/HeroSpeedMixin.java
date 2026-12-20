package spdcoop.testkit.mixin;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Walking speed tells the hero sprite to run; the test kit's stand-in sprite has no run animation. */
@Mixin(Hero.class)
abstract class HeroSpeedMixin {
	@Redirect(method = "speed", require = 2, at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.GETFIELD,
			target = "Lcom/shatteredpixel/shatteredpixeldungeon/actors/hero/Hero;sprite:Lcom/shatteredpixel/shatteredpixeldungeon/sprites/CharSprite;"))
	private CharSprite spdcoop$heroSpriteOnly(Hero self) {
		return self.sprite instanceof HeroSprite ? self.sprite : null;
	}

	@Redirect(method = "speed", require = 2, at = @At(value = "INVOKE",
			target = "Lcom/shatteredpixel/shatteredpixeldungeon/sprites/HeroSprite;sprint(F)V"))
	private void spdcoop$sprint(HeroSprite sprite, float speed) {
		if (sprite != null) sprite.sprint(speed);
	}
}
