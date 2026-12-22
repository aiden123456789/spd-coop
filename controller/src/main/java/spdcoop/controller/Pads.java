package spdcoop.controller;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.watabou.input.ControllerHandler;
import com.watabou.noosa.Game;
import com.watabou.utils.GameSettings;
import java.util.HashMap;
import java.util.Map;
import org.lwjgl.glfw.GLFW;
import spdcoop.controller.logic.PadMap;
import spdcoop.controller.logic.PadNames;
import spdcoop.controller.logic.PadReader;
import spdcoop.controller.sdl.PadDevice;
import spdcoop.controller.sdl.SdlPads;

/**
 * Where controller input comes in. SDL 3 reads every controller. If it cannot start on this computer,
 * the game's own controller library is used instead, with the same button map.
 */
public final class Pads {
	private static final String SAVED = "spdcoop_pad_map_";

	private static SdlPads sdl;
	private static boolean tried;
	/** Input that comes from the game's own library, or from the developer keys. */
	private static final Map<String, Float> given = new HashMap<>();
	private static PadDevice givenDevice;

	private static final Map<String, PadMap> maps = new HashMap<>();
	private static final PadReader reader = new PadReader();
	private static final PadDriver driver = new PadDriver();

	private Pads() {}

	/** Starts SDL. Returns false if this computer has to do without. */
	public static boolean start() {
		if (tried) return sdl != null;
		if (Gdx.graphics == null) return false; // a server, or a check: nobody plays here
		tried = true;
		try {
			sdl = new SdlPads();
			System.out.println("Controllers: SDL 3");
		} catch (Throwable t) { // also a library that is missing or does not fit
			System.err.println("Controllers: SDL 3 is not available, using the game's own library (" + t + ")");
		}
		return sdl != null;
	}

	public static boolean usesSdl() { return sdl != null; }

	/** The controller in use, or null. */
	public static PadDevice device() {
		PadDevice d = sdl == null ? null : sdl.device();
		return d != null && !(givenDevice != null && !given.isEmpty()) ? d : givenDevice != null ? givenDevice : d;
	}

	/** Called every frame, before the game looks at its input. */
	public static void frame() {
		if (sdl != null) {
			try {
				sdl.update(Game.elapsed);
			} catch (Throwable t) {
				sdl = null;
				Game.reportException(new IllegalStateException("Controllers stopped working", t));
			}
		}
		PadDevice d = device();
		// Another window is in front: the controller is not for us.
		Map<String, Float> inputs = d == null || !focused() ? Map.of() : d.inputs();
		reader.update(inputs, d == null ? map(PadDevice.GAMEPAD, true) : map(d.profile(), d.known()), Game.elapsed);
		if (inputs.values().stream().anyMatch(v -> v >= PadReader.DOWN)) ControllerHandler.controllerActive = true;
		if (WndPadButtons.capture(inputs)) {
			driver.rest();
			return;
		}
		driver.frame(reader);
	}

	private static boolean focused() {
		try {
			return GLFW.glfwGetWindowAttrib(GLFW.glfwGetCurrentContext(), GLFW.GLFW_FOCUSED) == GLFW.GLFW_TRUE;
		} catch (Throwable t) {
			return true;
		}
	}

	public static void rumble(int milliseconds) {
		if (sdl != null) sdl.rumble(1, milliseconds);
	}

	// ---- button maps, kept with the game's settings

	/** The button map for this kind of controller, as saved. */
	public static PadMap map(String profile, boolean known) {
		return maps.computeIfAbsent(profile, p -> PadMap.read(GameSettings.getString(SAVED + p, "", 4000), known));
	}

	/** Keeps it for the next time the game starts. */
	public static void save(String profile, PadMap map) { GameSettings.put(SAVED + profile, map.write()); }

	// ---- input from elsewhere

	/** An input of the game's own library or of the developer keys, by its name in the button map. */
	public static void give(String input, float value) {
		if (givenDevice == null) givenDevice = new PadDevice("Controller", PadDevice.GAMEPAD, PadNames.Family.OTHER, true, given);
		if (value > 0.02f) given.put(input, value);
		else given.remove(input);
	}

	public static void giveAxis(int axis, float value) {
		give("a" + axis + "+", Math.max(0, value));
		give("a" + axis + "-", Math.max(0, -value));
	}

	/** The input for one of the game's own button codes, or null. */
	public static String inputFor(int key) {
		return switch (key) {
			case Input.Keys.BUTTON_A -> "b0";
			case Input.Keys.BUTTON_B -> "b1";
			case Input.Keys.BUTTON_X -> "b2";
			case Input.Keys.BUTTON_Y -> "b3";
			case Input.Keys.BUTTON_SELECT -> "b4";
			case Input.Keys.BUTTON_START -> "b6";
			case Input.Keys.BUTTON_THUMBL -> "b7";
			case Input.Keys.BUTTON_THUMBR -> "b8";
			case Input.Keys.BUTTON_L1 -> "b9";
			case Input.Keys.BUTTON_R1 -> "b10";
			case Input.Keys.BUTTON_L2 -> "a4+";
			case Input.Keys.BUTTON_R2 -> "a5+";
			case Input.Keys.DPAD_UP + 1000 -> "b11";
			case Input.Keys.DPAD_DOWN + 1000 -> "b12";
			case Input.Keys.DPAD_LEFT + 1000 -> "b13";
			case Input.Keys.DPAD_RIGHT + 1000 -> "b14";
			default -> null;
		};
	}
}
