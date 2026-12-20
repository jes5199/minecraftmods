package io.github.jes5199.pistonbreaking;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SnapRuleTest {
    private static final int[][] STEPS = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    private static int[] plus(int[] a, int[] b) {
        return new int[] {a[0] + b[0], a[1] + b[1], a[2] + b[2]};
    }

    @Test
    void aFrontOnTheBacksFacePointingTheSameWayFits() {
        int[] back = {3, -2, 7};
        for (int[] facing : STEPS) {
            assertTrue(SnapRule.fits(back, facing, plus(back, facing), facing), "A front in front of a back facing " + java.util.Arrays.toString(facing) + " doesn't fit");
        }
    }

    @Test
    void anythingElseDoesNotFit() {
        int[] back = {0, 64, 0};
        for (int[] facing : STEPS) {
            for (int[] other : STEPS) {
                if (other != facing) {
                    assertFalse(SnapRule.fits(back, facing, plus(back, facing), other), "A front pointing another way fits");
                    assertFalse(SnapRule.fits(back, facing, plus(back, other), facing), "A front beside or behind the back fits");
                }
            }
            assertFalse(SnapRule.fits(back, facing, plus(plus(back, facing), facing), facing), "A front a block away fits");
            assertFalse(SnapRule.fits(back, facing, back, facing), "A front in the same place as the back fits");
        }
        assertFalse(SnapRule.fits(back, new int[] {1, 1, 0}, new int[] {1, 65, 0}, new int[] {1, 1, 0}), "A slanting facing fits");
        assertFalse(SnapRule.fits(back, new int[] {0, 0, 0}, back, new int[] {0, 0, 0}), "No facing at all fits");
    }
}
