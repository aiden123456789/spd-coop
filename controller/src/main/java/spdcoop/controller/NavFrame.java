package spdcoop.controller;

import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Group;

/** A yellow frame drawn around the button the direction pad frames, four 1 px blocks. */
final class NavFrame {
	private static final int COLOUR = 0xFFFFDD44;

	private final Group parent;
	private final ColorBlock[] blocks = new ColorBlock[4];
	private Group layer;

	NavFrame(Group parent) {
		this.parent = parent;
	}

	Group group() {
		return parent;
	}

	void hide() {
		if (layer != null) layer.visible = false;
	}

	void show(Button current) {
		if (layer == null || layer.parent == null) {
			// one child group, added once: windows opened later are members after it, so they
			// draw over the frame and a stale menu frame can never sit on top of an open window
			layer = new Group();
			parent.add(layer);
		}
		layer.visible = true;
		for (int i = 0; i < 4; i++) {
			if (blocks[i] == null) {
				blocks[i] = new ColorBlock(1, 1, COLOUR);
				layer.add(blocks[i]);
			}
		}
		float x = current.left() - 1, y = current.top() - 1, w = current.width() + 2, h = current.height() + 2;
		place(blocks[0], x, y, w, 1);
		place(blocks[1], x, y + h - 1, w, 1);
		place(blocks[2], x, y, 1, h);
		place(blocks[3], x + w - 1, y, 1, h);
	}

	private static void place(ColorBlock b, float x, float y, float w, float h) {
		b.x = x;
		b.y = y;
		b.size(w, h);
	}
}