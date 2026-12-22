package spdcoop.controller.sdl;

import java.util.Map;
import spdcoop.controller.logic.PadNames;

/**
 * The controller in use.
 *
 * @param profile whose button map to use: one for all controllers SDL knows, one for each other model
 * @param known   whether SDL knows its buttons
 * @param inputs  how far each input is pushed, from 0 to 1; only those that are
 */
public record PadDevice(String name, String profile, PadNames.Family family, boolean known, Map<String, Float> inputs) {
	/** The profile of every controller SDL knows. They all have the same buttons in the same places. */
	public static final String GAMEPAD = "gamepad";
}
