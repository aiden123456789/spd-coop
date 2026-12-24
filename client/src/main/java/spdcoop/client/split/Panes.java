package spdcoop.client.split;

import java.util.ArrayList;
import java.util.List;

/** How a screen is shared out among the players on this computer. */
public final class Panes {
	public record Pane(int x, int y, int width, int height) {
		static Pane read(String s) {
			String[] n = s.trim().split(" ");
			return new Pane(Integer.parseInt(n[0]), Integer.parseInt(n[1]), Integer.parseInt(n[2]), Integer.parseInt(n[3]));
		}
		String write() { return x + " " + y + " " + width + " " + height; }
	}

	private Panes() {}

	/** Two are side by side, or one above the other if {@code stacked}. Three and four have two rows; the lowest pane of three has all its row. */
	public static List<Pane> share(Pane screen, int players, boolean stacked) {
		List<Pane> out = new ArrayList<>();
		if (players <= 1) return List.of(screen);
		int rows = players > 2 || stacked ? 2 : 1;
		for (int r = 0, left = players; r < rows; r++) {
			int across = rows == 1 ? players : players == 2 ? 1 : Math.min(2, left);
			int y = screen.y() + screen.height() * r / rows, bottom = screen.y() + screen.height() * (r + 1) / rows;
			for (int c = 0; c < across; c++) {
				int x = screen.x() + screen.width() * c / across, right = screen.x() + screen.width() * (c + 1) / across;
				out.add(new Pane(x, y, right - x, bottom - y));
			}
			left -= across;
		}
		return out;
	}
}
