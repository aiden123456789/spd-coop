package spdcoop.controller.mixin;

import com.watabou.noosa.ui.Cursor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Cursor.class)
public interface CursorAccess {
	@Accessor("currentCursor")
	static com.badlogic.gdx.graphics.Cursor spdcoop$current() { throw new AssertionError(); }
}
