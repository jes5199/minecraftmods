package io.github.jes5199.pistonbreaking;

/**
 * When a push splits an open piston, kept apart from the game's classes so that unit tests can
 * read it. A facing and a push are each one step in one direction, such as {0, 1, 0} for up.
 *
 * <p>jes (tg 23214): "we want an open piston that gets pushed from the side by another piston to
 * snap the open piston into the two parts and move the half". Pushed end-on, into its head or from
 * behind its body, an open piston stays as the game has it: it can't be moved.
 */
public final class SplitRule {
    private SplitRule() {
    }

    /** Whether a push or pull this way comes from the side of a piston facing that way. */
    public static boolean fromTheSide(int[] facing, int[] push) {
        if (!isStep(facing) || !isStep(push)) {
            return false;
        }
        for (int i = 0; i < 3; i++) {
            if (facing[i] != 0 && push[i] != 0) {
                return false;
            }
        }
        return true;
    }

    private static boolean isStep(int[] step) {
        return step.length == 3 && Math.abs(step[0]) + Math.abs(step[1]) + Math.abs(step[2]) == 1;
    }
}
