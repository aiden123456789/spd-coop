package spdcoop.loader;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Where the game is and which mods to play with. Comes up on the first start, and with Shift held on any other. As long as there is no game it
 * offers to download it, and keeps looking for one that the player puts beside it.
 */
final class Picker {
	private static final int EDGE = 14, TALLEST = 520, WHERE = 300, LOOK_MILLIS = 1500;

	private static final String GET = "Download";

	private final JFrame frame = new JFrame("spd-coop");
	private final JLabel where = new JLabel();
	private final JButton play = new JButton("Play"), get = new JButton(GET), choose = new JButton("Browse...");
	private final JProgressBar bar = new JProgressBar(0, 100);
	private final Map<String, JCheckBox> ticks = new LinkedHashMap<>();
	private final ModChoice choice;
	private final CompletableFuture<GameLocator.Game> done = new CompletableFuture<>();
	/** Where a game is looked for, and put. */
	private final List<Path> folders;
	private final Set<String> refused = new HashSet<>();
	private final Timer look = new Timer(LOOK_MILLIS, e -> look());
	private boolean looking;
	private Download download;
	private Thread downloading;
	private GameLocator.Game game;

	private Picker(GameLocator.Game found, ModChoice choice, Path mods, List<Path> folders) {
		this.choice = choice;
		this.folders = folders;
		JPanel all = new JPanel(new BorderLayout(0, EDGE));
		all.setBorder(BorderFactory.createEmptyBorder(EDGE, EDGE, EDGE, EDGE));

		JPanel top = new JPanel(new BorderLayout(EDGE, 2));
		top.add(heading("Shattered Pixel Dungeon"), BorderLayout.NORTH);
		JPanel place = new JPanel(new BorderLayout(0, 4));
		place.add(where, BorderLayout.CENTER);
		bar.setStringPainted(true);
		place.add(bar, BorderLayout.SOUTH);
		top.add(place, BorderLayout.CENTER);
		choose.addActionListener(e -> choose());
		get.setToolTipText("From " + Download.PAGE);
		get.addActionListener(e -> {
			if (download == null) download();
			else stop();
		});
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
		buttons.add(get);
		buttons.add(choose);
		top.add(buttons, BorderLayout.EAST);
		all.add(top, BorderLayout.NORTH);

		JPanel list = new JPanel();
		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		for (Requirements.Mod m : choice.shown()) {
			JCheckBox tick = new JCheckBox(m.name());
			tick.setFont(tick.getFont().deriveFont(Font.BOLD));
			tick.addActionListener(e -> {
				choice.set(m.id(), tick.isSelected());
				show();
			});
			ticks.put(m.id(), tick);
			list.add(left(tick));
			JLabel about = new JLabel(text(m.about(), 430));
			about.setBorder(BorderFactory.createEmptyBorder(0, 26, 8, 0));
			list.add(left(about));
		}
		JScrollPane scroll = new JScrollPane(list);
		scroll.setBorder(BorderFactory.createEmptyBorder());
		scroll.getVerticalScrollBar().setUnitIncrement(16);
		JPanel middle = new JPanel(new BorderLayout(0, 6));
		middle.add(heading("Mods"), BorderLayout.NORTH);
		middle.add(scroll, BorderLayout.CENTER);
		middle.add(new JLabel("Hold Shift while starting to come back here."), BorderLayout.SOUTH);
		all.add(middle, BorderLayout.CENTER);

		JPanel bottom = new JPanel(new BorderLayout());
		JButton folder = new JButton("Open Mods Folder");
		folder.setToolTipText("For mods made by others");
		folder.addActionListener(e -> open(mods));
		bottom.add(flow(FlowLayout.LEFT, folder), BorderLayout.WEST);
		play.addActionListener(e -> {
			choice.save();
			done.complete(game);
			frame.dispose();
		});
		bottom.add(flow(FlowLayout.RIGHT, play), BorderLayout.EAST);
		all.add(bottom, BorderLayout.SOUTH);

		frame.setContentPane(all);
		frame.getRootPane().setDefaultButton(play);
		frame.addWindowListener(new WindowAdapter() {
			@Override public void windowClosed(WindowEvent e) {
				look.stop();
				stop();
				tidy();
				done.complete(null);
			}
		});
		frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
		game(found);
		show();
		frame.pack();
		Dimension d = frame.getSize();
		frame.setSize(d.width + 20, Math.min(d.height, TALLEST + 100));
		frame.setLocationRelativeTo(null);
		frame.setVisible(true);
		frame.toFront();
		(game != null ? play : get).requestFocusInWindow();
		look.start();
	}

	/** Waits for the player. Null if they closed the window. */
	static GameLocator.Game ask(GameLocator.Game found, ModChoice choice, Path mods, List<Path> folders) {
		CompletableFuture<Picker> open = new CompletableFuture<>();
		SwingUtilities.invokeLater(() -> {
			try {
				open.complete(new Picker(found, choice, mods, folders));
			} catch (RuntimeException | Error e) {
				open.completeExceptionally(e);
			}
		});
		return open.join().done.join();
	}

	private void game(GameLocator.Game g) {
		game = g;
		where.setText(text(g != null ? g.jar().toString() : download != null ? "Downloading version " + GameLocator.versions() + "..."
				: "Not found. Download version " + GameLocator.versions() + " for free, or browse to your copy.", WHERE));
		play.setEnabled(g != null);
		get.setVisible(g == null);
		get.setText(download == null ? GET : "Cancel");
		choose.setEnabled(download == null);
		bar.setVisible(download != null);
	}

	private void download() {
		Download d = download = new Download();
		bar.setValue(0);
		game(null);
		downloading = new Thread(() -> {
			GameLocator.Game got = null;
			String wrong = null;
			try {
				got = GameLocator.check(d.into(folders, part -> SwingUtilities.invokeLater(() -> bar.setValue((int) (part * 100)))));
			} catch (IOException | GameLocator.NotFound | InterruptedException | RuntimeException e) {
				wrong = e.getMessage() == null ? "There is no connection." : e.getMessage();
			}
			GameLocator.Game g = got;
			String why = wrong;
			SwingUtilities.invokeLater(() -> {
				if (download != d) return; // the player did not want to wait
				download = null;
				game(g);
				if (g != null) play.requestFocusInWindow();
				else GameLocator.showError("The game could not be downloaded.\n" + why + "\n\nYou can also get " + Download.NAME + " at\n" + Download.PAGE
						+ "\nand put it beside this program.");
			});
		}, "download");
		downloading.start();
	}

	/** Java may end right after this, and what has arrived so far should be gone by then. */
	private void tidy() {
		if (downloading == null) return;
		try {
			downloading.join(1000);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	private void stop() {
		if (download == null) return;
		download.stop();
		download = null;
		game(game);
	}

	/** The player may have got the game in the meantime. */
	private void look() {
		if (game != null || download != null || looking) return;
		looking = true;
		new Thread(() -> {
			GameLocator.Game found = null;
			for (Path f : folders) if (found == null) found = GameLocator.beside(f, refused);
			GameLocator.Game g = found;
			SwingUtilities.invokeLater(() -> {
				looking = false;
				if (g != null && game == null && download == null) game(g);
			});
		}, "look").start();
	}

	private void choose() {
		try {
			game(GameLocator.ask(frame));
		} catch (GameLocator.NotFound e) {
			if (!e.nothingChosen) GameLocator.showError(e.getMessage());
		}
	}

	private void show() { ticks.forEach((id, tick) -> tick.setSelected(choice.on(id))); }

	private static void open(Path folder) {
		try {
			Desktop.getDesktop().open(folder.toFile());
		} catch (IOException | RuntimeException e) {
			GameLocator.showError("The folder is " + folder);
		}
	}

	private static JLabel heading(String words) {
		JLabel l = new JLabel(words);
		l.setFont(l.getFont().deriveFont(Font.BOLD, l.getFont().getSize() + 3f));
		return l;
	}

	/** Goes on in the next line where it is too long. */
	private static String text(String words, int width) {
		String safe = words.replace("&", "&amp;").replace("<", "&lt;");
		return "<html><div style='width:" + width * 3 / 4 + "px'>" + safe + "</div></html>";
	}

	private static Component left(JLabel c) { c.setAlignmentX(Component.LEFT_ALIGNMENT); return c; }
	private static Component left(JCheckBox c) { c.setAlignmentX(Component.LEFT_ALIGNMENT); return c; }

	private static JPanel flow(int side, JButton b) {
		JPanel p = new JPanel(new FlowLayout(side, 0, 0));
		p.add(b);
		return p;
	}
}
