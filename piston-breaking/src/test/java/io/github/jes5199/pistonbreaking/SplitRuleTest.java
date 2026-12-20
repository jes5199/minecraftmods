package io.github.jes5199.pistonbreaking;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SplitRuleTest {
    private static final int[][] STEPS = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    @Test
    void onlyAPushFromTheSideSplitsAPiston() {
        int side = 0;
        for (int[] facing : STEPS) {
            for (int[] push : STEPS) {
                boolean sameAxis = facing[0] * push[0] + facing[1] * push[1] + facing[2] * push[2] != 0;
                assertTrue(SplitRule.fromTheSide(facing, push) != sameAxis,
                        "facing " + java.util.Arrays.toString(facing) + ", pushed " + java.util.Arrays.toString(push));
                side += SplitRule.fromTheSide(facing, push) ? 1 : 0;
            }
        }
        // Each of the 6 facings has 4 sides.
        assertTrue(side == 24, "Pushes from the side: " + side);
    }

    @Test
    void nonsenseIsNotFromTheSide() {
        assertFalse(SplitRule.fromTheSide(new int[] {0, 0, 0}, new int[] {1, 0, 0}), "No facing at all");
        assertFalse(SplitRule.fromTheSide(new int[] {1, 1, 0}, new int[] {0, 0, 1}), "A facing two ways at once");
    }
}
