package spdcoop.client;

import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.input.GameAction;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PointF;
import java.util.ArrayList;
import java.util.List;
import spdcoop.net.Messages;
import spdcoop.realtime.ui.PaneBar;

/**
 * The other players, one below the other, each a button to watch them: their face, health and experience. A compass round the face
 * points to them, or to the stairs that lead to their floor. Whoever has fallen is a skull.
 */
final class PartyPortraits extends Component {
	private static final float ROW = 30;
	private final List<Portrait> rows = new ArrayList<>();
	private List<Messages.Party.Member> shown = List.of();

	private IconButton chat;

	@Override
	protected void createChildren() {
		chat = new IconButton(Icons.SCROLL_COLOR.get()) {
			@Override protected void onClick() {
				if (!GameScene.showingWindow()) GameScene.show(new WndChat());
			}
			@Override public GameAction keyAction() { return ChatKey.ACTION; }
			@Override protected String hoverText() { return "Write to the others"; }
		};
		add(chat);
		chat.visible = chat.active = false;
	}

	@Override
	public void update() {
		super.update();
		chat.visible = chat.active = NetGame.company();
		List<Messages.Party.Member> now = NetGame.friends();
		if (chat.top() == 0) chat.setRect(x, y, 16, 16);
		if (now.equals(shown)) return;
		shown = now;
		while (rows.size() > now.size()) {
			Portrait p = rows.remove(rows.size() - 1);
			p.destroy();
			remove(p);
		}
		while (rows.size() < now.size()) {
			Portrait p = new Portrait();
			add(p);
			p.setRect(x, y + rows.size() * ROW, Portrait.WIDTH, 24);
			rows.add(p);
		}
		for (int i = 0; i < now.size(); i++) rows.get(i).show(now.get(i));
		chat.setRect(x, y + rows.size() * ROW, 16, 16);
	}

	/** How far down the portraits and the button under them reach. */
	@Override public float bottom() { return y + rows.size() * ROW + (chat.visible ? chat.height() : 0); }

	static final class Portrait extends Component {
		static final float WIDTH = 70;
		private static final float FACE_W = 18, FACE_H = 20, BARS = 44;
		private static final int FRAME = 0xFFA3A695, INSIDE = 0xFF31332B, DEAD = 0x999999;

		private ColorBlock frame, inside;
		private Image face, compass;
		private Button press;
		private RenderedTextBlock name, afk;
		private PaneBar health, exp;
		private String look = "";
		private Messages.Party.Member who;

		@Override
		protected void createChildren() {
			add(frame = new ColorBlock(FACE_W, FACE_H, FRAME));
			add(inside = new ColorBlock(FACE_W - 2, FACE_H - 2, INSIDE));
			add(name = PixelScene.renderTextBlock(6));
			add(afk = PixelScene.renderTextBlock("AFK", 6));
			afk.hardlight(CharSprite.NEUTRAL);
			afk.visible = false;
			add(health = PaneBar.health());
			add(exp = PaneBar.exp());
			compass = Icons.COMPASS.get();
			compass.origin.set(compass.width / 2, FACE_H / 2 + 4); // goes round just outside the frame
			compass.color(0xFFDD66);
			compass.visible = false;
			add(compass);
			add(press = new Button() {
				@Override protected void onClick() {
					if (who.depth() != Dungeon.depth) GLog.i("%s is on another floor.", who.name());
					else if (who.alive()) NetGame.watch(who.heroId());
				}
				@Override protected String hoverText() { return who == null || !who.alive() ? null : "Watch " + who.name(); }
			});
		}

		@Override
		protected void layout() {
			frame.x = x;
			frame.y = y;
			press.setRect(x, y, width, height);
			inside.x = x + 1;
			inside.y = y + 1;
			float left = x + FACE_W + 3;
			name.setPos(left, y);
			PixelScene.align(name);
			afk.setPos(name.right() + 3, y);
			PixelScene.align(afk);
			health.setRect(left, y + 8, BARS, 6);
			exp.setRect(left, y + 14, BARS, 5);
			if (face != null) {
				face.x = x + (FACE_W - face.width()) / 2;
				face.y = y + (FACE_H - face.height()) / 2;
				PixelScene.align(face);
			}
			compass.x = x + FACE_W / 2 - compass.origin.x;
			compass.y = y + FACE_H / 2 - compass.origin.y;
		}

		void show(Messages.Party.Member m) {
			who = m;
			boolean here = m.depth() == Dungeon.depth;
			name.text(here ? m.name() : m.name() + ", floor " + m.depth());
			name.hardlight(m.alive() ? 0xFFFFFF : DEAD);
			afk.visible = m.afk();
			health.level(m.hpMax() <= 0 ? 0 : m.alive() ? m.hp() / (float) m.hpMax() : 0);
			exp.level(m.expMax() <= 0 ? 0 : m.exp() / (float) m.expMax());
			String now = m.alive() ? m.heroClass() + m.armorTier() : "skull";
			if (!now.equals(look)) {
				look = now;
				if (face != null) {
					face.killAndErase();
					remove(face);
				}
				addToBack(face = face(m));
				sendToBack(inside);
				sendToBack(frame);
			}
			layout();
		}

		static Image face(Messages.Party.Member m) {
			if (m.alive()) {
				try {
					return HeroSprite.avatar(HeroClass.valueOf(m.heroClass()), Math.max(0, Math.min(6, m.armorTier())));
				} catch (IllegalArgumentException e) {
					return Icons.PLUS.get(); // a hero this version does not know
				}
			}
			Image skull = Icons.SKULL.get();
			skull.scale.set(1.5f);
			return skull;
		}

		@Override
		public void update() {
			super.update();
			int cell = who == null || Dungeon.level == null ? -1 : NetGame.wayTo(who);
			compass.visible = cell >= 0;
			if (cell < 0) return;
			PointF to = DungeonTilemap.tileCenterToWorld(cell), from = Camera.main.center().offset(Camera.main.scroll);
			// Right on top of each other there is no way to point.
			compass.visible = Math.abs(to.x - from.x) + Math.abs(to.y - from.y) > DungeonTilemap.SIZE;
			compass.angle = (float) Math.toDegrees(Math.atan2(to.x - from.x, from.y - to.y));
		}
	}
}
