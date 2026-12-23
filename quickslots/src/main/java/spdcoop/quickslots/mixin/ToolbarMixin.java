package spdcoop.quickslots.mixin;

import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdcoop.quickslots.ButtonPiece;

/**
 * Gives the quickslots a second row under the first, and makes the search, wait and inventory buttons
 * as tall as both rows, as the concept pictures show. The game knows six slots in one row; this mod's
 * entry point raises {@link QuickSlot#SIZE} before anything is built. The lower row copies the place
 * of the top row's columns, so it comes out the same whatever the toolbar mode or flip is.
 */
@Mixin(Toolbar.class)
public abstract class ToolbarMixin extends Component {
	/** The buttons' height in the game, and over two rows of slots. */
	@Unique private static final int spdcoop$LOW = 26, spdcoop$TALL = 52;

	// The toolbar's buttons and the slots' hidden helpers, reached by reflection because their types
	// are private inner classes.
	@Unique private static boolean spdcoop$tried;
	@Unique private static Field spdcoop$fieldQuick, spdcoop$fieldWait, spdcoop$fieldSearch, spdcoop$fieldInventory,
			spdcoop$fieldBase;
	@Unique private static Method spdcoop$frame, spdcoop$border, spdcoop$enable;
	@Unique private static boolean spdcoop$wheelTried;
	@Unique private static Method spdcoop$wheelOn;

	/** The middle and foot of each stretched button's background; its own picture keeps the top edge. */
	@Unique private List<Image> spdcoop$pieces;

	@Inject(method = "createChildren", at = @At("TAIL"))
	private void spdcoop$addPieces(CallbackInfo ci) {
		if (QuickSlot.SIZE <= 6) return;
		spdcoop$reflect();
		if (spdcoop$frame == null) return;
		spdcoop$pieces = new ArrayList<>();
		try {
			spdcoop$addPieces(spdcoop$fieldWait, 24, 20);
			spdcoop$addPieces(spdcoop$fieldSearch, 44, 20);
			spdcoop$addPieces(spdcoop$fieldInventory, 0, 24);
		} catch (ReflectiveOperationException e) {
			spdcoop$frame = null; // leave the toolbar as the game built it
		}
	}

	/** The edges, two pixels each, stay as they are; only the plain part between them is stretched. */
	@Unique
	private void spdcoop$addPieces(Field button, int fx, int fw) throws ReflectiveOperationException {
		Button b = (Button) button.get(this);
		Image base = (Image) spdcoop$fieldBase.get(b);
		Image middle = new ButtonPiece(b, base, fx, 2, fw, spdcoop$LOW - 4, 2, spdcoop$TALL - 4);
		Image foot = new ButtonPiece(b, base, fx, spdcoop$LOW - 2, fw, 2, spdcoop$TALL - 2, 2);
		for (Image piece : new Image[] {middle, foot}) {
			piece.visible = false;
			b.add(piece);
			b.sendToBack(piece); // so that the icon stays on top
			spdcoop$pieces.add(piece);
		}
	}

	/** Makes the toolbar as high as its rows before the game places anything. Its bottom stays where it was. */
	@Inject(method = "layout", at = @At("HEAD"))
	private void spdcoop$heighten(CallbackInfo ci) {
		if (QuickSlot.SIZE <= 6 || spdcoop$frame == null || spdcoop$pieces == null) return;
		boolean tall = !spdcoop$wheel();
		int want = tall ? spdcoop$TALL : spdcoop$LOW;
		if (height == want) return;
		try {
			spdcoop$size(spdcoop$fieldWait, 24, 20, tall);
			spdcoop$size(spdcoop$fieldSearch, 44, 20, tall);
			spdcoop$size(spdcoop$fieldInventory, 0, 24, tall);
		} catch (ReflectiveOperationException e) {
			return;
		}
		for (Image piece : spdcoop$pieces) piece.visible = tall;
		y += height - want;
		height = want;
	}

	@Unique
	private void spdcoop$size(Field button, int fx, int fw, boolean tall) throws ReflectiveOperationException {
		Button b = (Button) button.get(this);
		((Image) spdcoop$fieldBase.get(b)).frame(fx, 0, fw, tall ? 2 : spdcoop$LOW);
		b.setSize(fw, tall ? spdcoop$TALL : spdcoop$LOW);
	}

	/**
	 * Puts the lower row under the top row's columns. Runs after the game has laid the toolbar out,
	 * which it leaves early on the larger interface sizes.
	 */
	@Inject(method = "layout", at = @At("RETURN"))
	private void spdcoop$rows(CallbackInfo ci) {
		if (QuickSlot.SIZE <= 6 || spdcoop$frame == null || spdcoop$wheel()) return;
		Object[] buttons;
		try {
			buttons = (Object[]) spdcoop$fieldQuick.get(this);
		} catch (ReflectiveOperationException e) {
			return;
		}
		int show = 4;
		if (PixelScene.uiCamera.width > 152) show++;
		if (PixelScene.uiCamera.width > 170) show++;
		int starting = 0;
		if (SPDSettings.quickSwapper() && show < 6) {
			show = 3;
			starting = Toolbar.swappedQuickslots ? 3 : 0;
		}
		int ending = starting + show - 1;
		QuickSlotButton.lastVisible = QuickSlot.SIZE;

		for (int i = starting; i <= ending && i < buttons.length; i++) {
			int partner = i + 6;
			if (!(buttons[i] instanceof Button src) || !src.visible || partner >= buttons.length) continue;
			Object tool = buttons[partner];
			if (!(tool instanceof Button slotTool)) continue;
			try {
				// The piece of frame this column ends with, copied from the top row's slot.
				int fw = (int) srcWidth(src);
				if (fw == 19) {
					spdcoop$frame.invoke(tool, 106, 0, 19, 24);
					spdcoop$border.invoke(tool, 0, 2);
				} else if (fw == 20) {
					spdcoop$frame.invoke(tool, 86, 0, 20, 24);
					spdcoop$border.invoke(tool, 2, 1);
				} else {
					spdcoop$frame.invoke(tool, 88, 0, 18, 24);
					spdcoop$border.invoke(tool, 0, 1);
				}
				slotTool.setRect(src.left(), src.top() + 24, src.width(), src.height());
				slotTool.visible = true; // before enabling, which looks at it
				spdcoop$enable.invoke(tool, src.active);
			} catch (ReflectiveOperationException e) {
				slotTool.visible = false;
			}
		}
	}

	/** The width of the piece of frame a top row slot's background is cut to. */
	@Unique
	private float srcWidth(Button src) throws ReflectiveOperationException {
		Image base = (Image) spdcoop$fieldBase.get(src);
		return Math.round(base.frame().width() * base.texture.width);
	}

	/** The controller's wheel takes the slots' place when the player has chosen it. */
	@Unique
	private static boolean spdcoop$wheel() {
		if (!spdcoop$wheelTried) {
			spdcoop$wheelTried = true;
			try {
				spdcoop$wheelOn = Class.forName("spdcoop.controller.PadSettings").getDeclaredMethod("wheel");
				spdcoop$wheelOn.setAccessible(true);
			} catch (ReflectiveOperationException e) {
				spdcoop$wheelOn = null;
			}
		}
		if (spdcoop$wheelOn == null) return false;
		try {
			return (boolean) spdcoop$wheelOn.invoke(null);
		} catch (ReflectiveOperationException e) {
			return false;
		}
	}

	@Unique
	private static void spdcoop$reflect() {
		if (spdcoop$tried) return;
		spdcoop$tried = true;
		try {
			Class<?> tool = Class.forName("com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar$Tool");
			Class<?> slotTool = Class.forName("com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar$QuickslotTool");
			spdcoop$fieldQuick = field(Toolbar.class, "btnQuick");
			spdcoop$fieldWait = field(Toolbar.class, "btnWait");
			spdcoop$fieldSearch = field(Toolbar.class, "btnSearch");
			spdcoop$fieldInventory = field(Toolbar.class, "btnInventory");
			spdcoop$fieldBase = field(tool, "base");
			spdcoop$frame = method(tool, "frame", int.class, int.class, int.class, int.class);
			spdcoop$border = method(slotTool, "border", int.class, int.class);
			spdcoop$enable = method(tool, "enable", boolean.class);
		} catch (ReflectiveOperationException e) {
			spdcoop$frame = null;
		}
	}

	@Unique
	private static Field field(Class<?> owner, String name) throws NoSuchFieldException {
		Field f = owner.getDeclaredField(name);
		f.setAccessible(true);
		return f;
	}

	@Unique
	private static Method method(Class<?> owner, String name, Class<?>... args) throws NoSuchMethodException {
		Method m = owner.getDeclaredMethod(name, args);
		m.setAccessible(true);
		return m;
	}
}