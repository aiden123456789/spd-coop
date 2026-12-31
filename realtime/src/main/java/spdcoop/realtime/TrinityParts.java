package spdcoop.realtime;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.Trinity;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.utils.Bundlable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import spdcoop.api.Trinities;

/** Looks into the Trinity ability and its window. */
final class TrinityParts implements Trinities.Parts {
	private static final String[] FORMS = {"bodyForm", "mindForm", "spiritForm"};

	@Override
	public Bundlable held(Trinity t, int form) {
		try {
			Field f = Trinity.class.getDeclaredField(FORMS[form]);
			f.setAccessible(true);
			return (Bundlable) f.get(t);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	@Override
	@SuppressWarnings("unchecked")
	public boolean press(Window w, int button) {
		try {
			Field f = Group.class.getDeclaredField("members");
			f.setAccessible(true);
			for (Gizmo g : new ArrayList<>((List<Gizmo>) f.get(w))) {
				if (!(g instanceof RedButton b) || button-- > 0) continue;
				if (!b.active) return false;
				Method m = b.getClass().getDeclaredMethod("onClick");
				m.setAccessible(true);
				m.invoke(b);
				return true;
			}
			return false;
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
