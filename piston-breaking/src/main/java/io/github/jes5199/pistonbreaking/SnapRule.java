package io.github.jes5199.pistonbreaking;

/**
 * When a front and a back belong together, kept apart from the game's classes so that unit tests
 * can read it. Positions and facings are plain x, y, z numbers; a facing is one step in one
 * direction, such as {0, 1, 0} for up.
 *
 * <p>jes (tg 23204) chose "B": the halves can be placed, and a front put on a back makes a piston.
 */
public final class SnapRule {
    private SnapRule() {
    }

    /**
     * A front fits a back when it sits on the back's open face and points the same way: one step
     * from the back in the way the back faces, facing that way too.
     */
    public static boolean fits(int[] back, int[] backFacing, int[] front, int[] frontFacing) {
        if (!isStep(backFacing) || !isStep(frontFacing)) {
            return false;
        }
        for (int i = 0; i < 3; i++) {
            if (backFacing[i] != frontFacing[i] || front[i] != back[i] + backFacing[i]) {
                return false;
            }
        }
        return true;
    }

    private static boolean isStep(int[] facing) {
        return facing.length == 3 && Math.abs(facing[0]) + Math.abs(facing[1]) + Math.abs(facing[2]) == 1;
    }
}
