package spdcoop.controller.logic;

/**
 * Pure, stateless lookup table for the dungeon crawler mod's controller layout:
 * maps libGDX {@code Input.Keys} button codes to display names, hotbar slots and
 * mode-dependent actions.
 */
public final class PadLayout {

    public static final int A = 96;
    public static final int B = 97;
    public static final int X = 99;
    public static final int Y = 100;
    public static final int L1 = 102;
    public static final int R1 = 103;
    public static final int L2 = 104;
    public static final int R2 = 105;
    public static final int THUMBL = 106;
    public static final int THUMBR = 107;
    public static final int START = 108;
    public static final int SELECT = 109;
    public static final int DPAD_UP = 19;
    public static final int DPAD_DOWN = 20;
    public static final int DPAD_LEFT = 21;
    public static final int DPAD_RIGHT = 22;
    public static final int DPAD_OFFSET = 1000;
    public static final int DPAD_UP_PAD = 1019;
    public static final int DPAD_DOWN_PAD = 1020;
    public static final int DPAD_LEFT_PAD = 1021;
    public static final int DPAD_RIGHT_PAD = 1022;

    /** Targeting mode the action table is resolved against. */
    public enum Mode { TURN_BASED, REAL_TIME_AUTO, REAL_TIME_MANUAL }

    private PadLayout() {
    }

    /** Rule 1: display name of a button code, or {@code null} when unknown. */
    public static String name(int code) {
        switch (code) {
            case A:
                return "A";
            case B:
                return "B";
            case X:
                return "X";
            case Y:
                return "Y";
            case L1:
                return "Left bumper";
            case R1:
                return "Right bumper";
            case L2:
                return "Left trigger";
            case R2:
                return "Right trigger";
            case THUMBL:
                return "Left stick click";
            case THUMBR:
                return "Right stick click";
            case START:
                return "Start";
            case SELECT:
                return "Select";
            case DPAD_UP:
            case DPAD_UP_PAD:
                return "Up";
            case DPAD_DOWN:
            case DPAD_DOWN_PAD:
                return "Down";
            case DPAD_LEFT:
            case DPAD_LEFT_PAD:
                return "Left";
            case DPAD_RIGHT:
            case DPAD_RIGHT_PAD:
                return "Right";
            default:
                return null;
        }
    }

    /** Rule 2: hotbar slot used by a face button while the left bumper is held. */
    public static int hotbarSlot(int code) {
        switch (code) {
            case A:
                return 0;
            case B:
                return 1;
            case X:
                return 2;
            case Y:
                return 3;
            default:
                return -1;
        }
    }

    /** Rule 3: what a button does in the given mode, or {@code null} if context-dependent. */
    public static String action(int code, Mode mode) {
        if (mode == null) {
            return null;
        }
        switch (code) {
            case L1:
            case R1:
                return mode == Mode.TURN_BASED ? "Zoom" : "Previous / next target";
            case L2:
                if (mode == Mode.TURN_BASED) {
                    return "Right-click";
                }
                return mode == Mode.REAL_TIME_AUTO ? "Hold: stop attacking" : "Hold: stay on target";
            case R2:
                return "Click at cursor";
            case THUMBR:
                return mode == Mode.REAL_TIME_AUTO ? "Switch auto / manual" : "Click at cursor";
            case THUMBL:
                return "Wait or pick up";
            case START:
                return "Menu";
            case SELECT:
                return "Journal";
            default:
                return null;
        }
    }

    /** Rule 4: true exactly for the four face buttons. */
    public static boolean isFace(int code) {
        return code == A || code == B || code == X || code == Y;
    }
}
