package spdcoop.client.split;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Graphics;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.watabou.noosa.Game;
import com.watabou.utils.Point;
import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;

/** Makes this window one part of the screen, without a frame, and an ordinary window again. Drawing thread only. */
public final class SplitWindow {
	private static Panes.Pane pane;
	/** How the window was before. */
	private static Point size;
	private static boolean maximized;
	private static boolean front;

	private SplitWindow() {}

	/** While it is, what happens to the window is not the player's choice and is not remembered. */
	public static boolean active() { return pane != null; }

	private static long handle() { return ((Lwjgl3Graphics) Gdx.graphics).getWindow().getWindowHandle(); }

	/** Developer testing: the windows are where nobody sees them, and count as looked at. */
	static boolean given() { return System.getenv("SPDCOOP_SPLIT_SCREEN") != null; }

	/** All of the screen that this window is on. For developers, SPDCOOP_SPLIT_SCREEN="x y width height" is used instead. */
	static Panes.Pane screen() {
		String given = System.getenv("SPDCOOP_SPLIT_SCREEN");
		if (given != null) return Panes.Pane.read(given);
		long window = handle(), on = GLFW.glfwGetWindowMonitor(window);
		int[] x = {0}, y = {0}, w = {0}, h = {0};
		if (on == 0) {
			GLFW.glfwGetWindowPos(window, x, y);
			GLFW.glfwGetWindowSize(window, w, h);
			int midX = x[0] + w[0] / 2, midY = y[0] + h[0] / 2;
			PointerBuffer all = GLFW.glfwGetMonitors();
			for (int i = 0; all != null && i < all.limit(); i++) {
				Panes.Pane p = area(all.get(i));
				if (p != null && midX >= p.x() && midX < p.x() + p.width() && midY >= p.y() && midY < p.y() + p.height()) return p;
			}
			on = GLFW.glfwGetPrimaryMonitor();
		}
		return area(on);
	}

	private static Panes.Pane area(long monitor) {
		int[] x = {0}, y = {0};
		GLFW.glfwGetMonitorPos(monitor, x, y);
		GLFWVidMode mode = GLFW.glfwGetVideoMode(monitor);
		return mode == null ? null : new Panes.Pane(x[0], y[0], mode.width(), mode.height());
	}

	static void place(Panes.Pane p) {
		if (pane == null) {
			size = SPDSettings.windowResolution();
			maximized = SPDSettings.windowMaximized();
		}
		pane = p;
		apply();
	}

	/** Puts the window where it belongs, whatever has moved it. After this frame, as that brings new input, which a click under way cannot cope with. */
	public static void apply() { Gdx.app.postRunnable(SplitWindow::put); }

	private static void put() {
		if (pane == null) return;
		long w = handle();
		GLFW.glfwSetWindowSizeLimits(w, GLFW.GLFW_DONT_CARE, GLFW.GLFW_DONT_CARE, GLFW.GLFW_DONT_CARE, GLFW.GLFW_DONT_CARE);
		if (GLFW.glfwGetWindowAttrib(w, GLFW.GLFW_MAXIMIZED) == GLFW.GLFW_TRUE) GLFW.glfwRestoreWindow(w);
		GLFW.glfwSetWindowAttrib(w, GLFW.GLFW_DECORATED, GLFW.GLFW_FALSE);
		if (GLFW.glfwGetWindowMonitor(w) != 0) {
			GLFW.glfwSetWindowMonitor(w, 0, pane.x(), pane.y(), pane.width(), pane.height(), GLFW.GLFW_DONT_CARE);
		} else {
			GLFW.glfwSetWindowPos(w, pane.x(), pane.y());
			GLFW.glfwSetWindowSize(w, pane.width(), pane.height());
		}
		GLFW.glfwSetWindowAttrib(w, GLFW.GLFW_FLOATING, front ? GLFW.GLFW_TRUE : GLFW.GLFW_FALSE);
	}

	/** Before everything else on the screen, the taskbar too, for as long as the players look at one of these windows. */
	static void front(boolean on) {
		if (front == on) return;
		front = on;
		if (pane != null) GLFW.glfwSetWindowAttrib(handle(), GLFW.GLFW_FLOATING, on ? GLFW.GLFW_TRUE : GLFW.GLFW_FALSE);
	}

	/** Shows a window that has been hidden so far, and leaves the keyboard to whichever has it. */
	static void show() {
		Gdx.app.postRunnable(() -> {
			GLFW.glfwSetWindowAttrib(handle(), GLFW.GLFW_FOCUS_ON_SHOW, GLFW.GLFW_FALSE);
			GLFW.glfwShowWindow(handle());
		});
	}

	static boolean focused() { return GLFW.glfwGetWindowAttrib(handle(), GLFW.GLFW_FOCUSED) == GLFW.GLFW_TRUE; }

	/** The player's own window again, as it was. */
	static void restore() {
		if (pane == null) return;
		front(false);
		pane = null;
		SPDSettings.windowResolution(size);
		boolean large = maximized;
		Gdx.app.postRunnable(() -> {
			if (pane != null) return; // the next game has begun already
			long w = handle();
			GLFW.glfwSetWindowAttrib(w, GLFW.GLFW_DECORATED, GLFW.GLFW_TRUE);
			GLFW.glfwSetWindowSizeLimits(w, 720, 400, GLFW.GLFW_DONT_CARE, GLFW.GLFW_DONT_CARE);
			Game.platform.updateSystemUI();
			if (large && !SPDSettings.fullscreen()) Gdx.app.postRunnable(() -> GLFW.glfwMaximizeWindow(w));
		});
	}
}
