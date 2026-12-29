package spdcoop.server;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.ItemButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.ItemSlot;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * What one of the game's windows says and offers, read off the window itself. The host builds
 * every window the rules open, without drawing it, so that its buttons do what they always do;
 * the player sees the words and presses a button by its number.
 */
final class WindowText {
	private static final Field MEMBERS = members();

	private final StringBuilder text = new StringBuilder();
	private final List<Group> buttons = new ArrayList<>();
	private final List<String> labels = new ArrayList<>();
	private final List<Integer> usable = new ArrayList<>();
	private float line = Float.NaN;

	WindowText(Window w) { read(w); }

	/** The words, a blank line between paragraphs. */
	String text() { return text.toString(); }
	List<String> labels() { return labels; }
	/** The numbers of the buttons that can be pressed. */
	List<Integer> usable() { return usable; }

	void press(int i) { call(i, "onClick"); }

	/** Holds the button down, for those where that means something. */
	void hold(int i) { call(i, "onLongClick"); }

	private void call(int i, String what) {
		if (!usable.contains(i)) return;
		Group b = buttons.get(i);
		try {
			method(b.getClass(), what).invoke(b);
		} catch (InvocationTargetException e) {
			if (e.getCause() instanceof RuntimeException r) throw r;
			throw new IllegalStateException(e.getCause());
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	private void read(Group g) {
		for (Gizmo m : members(g)) {
			if (m instanceof RenderedTextBlock t) say(t);
			else if (m instanceof ItemButton b) offer(b, itemName(b.item()), true);
			else if (m instanceof Button b) {
				String label = b instanceof StyledButton s ? s.text() : null;
				if (label == null || label.isBlank()) label = b instanceof ItemSlot s ? itemName(slotItem(s)) : hover(b);
				// Without words it is a small extra, like the "i" that explains an option.
				if (label != null && !label.isBlank()) offer(b, label, b.active);
			} else if (m instanceof Group inner) read(inner);
		}
	}

	private void say(RenderedTextBlock t) {
		String s = t.text();
		if (s == null || s.isBlank()) return;
		// Things side by side, such as a stat and its value, stay on one line.
		if (text.length() > 0) text.append(t.top() == line ? "  " : "\n\n");
		line = t.top();
		text.append(s.strip());
	}

	private void offer(Group b, String label, boolean on) {
		if (on) usable.add(buttons.size());
		buttons.add(b);
		labels.add(label);
	}

	private static String itemName(Item item) { return item == null ? "(empty)" : item.title(); }

	private static Item slotItem(ItemSlot s) {
		try {
			Field f = ItemSlot.class.getDeclaredField("item");
			f.setAccessible(true);
			return (Item) f.get(s);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static String hover(Button b) {
		for (Class<?> k = b.getClass(); k != null; k = k.getSuperclass()) {
			try {
				Method m = k.getDeclaredMethod("hoverText");
				m.setAccessible(true);
				return (String) m.invoke(b);
			} catch (NoSuchMethodException e) {
				// inherited
			} catch (ReflectiveOperationException e) {
				return null; // a tooltip that needs a screen
			}
		}
		return null;
	}

	private static Method method(Class<?> c, String name) {
		for (Class<?> k = c; k != null; k = k.getSuperclass()) {
			try {
				Method m = k.getDeclaredMethod(name);
				m.setAccessible(true);
				return m;
			} catch (NoSuchMethodException e) {
				// inherited
			}
		}
		throw new IllegalStateException(c + " cannot be pressed");
	}

	@SuppressWarnings("unchecked")
	private static List<Gizmo> members(Group g) {
		try {
			List<Gizmo> all = new ArrayList<>((List<Gizmo>) MEMBERS.get(g));
			all.removeIf(m -> m == null || !m.exists || !m.visible);
			return all;
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	private static Field members() {
		try {
			Field f = Group.class.getDeclaredField("members");
			f.setAccessible(true);
			return f;
		} catch (NoSuchFieldException e) {
			throw new ExceptionInInitializerError(e);
		}
	}
}
