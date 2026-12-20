package io.github.jes5199.pistonbreaking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import io.github.jes5199.pistonbreaking.ExpanderPath.Dir;
import io.github.jes5199.pistonbreaking.ExpanderPath.NodeKind;
import io.github.jes5199.pistonbreaking.ExpanderPath.Part;
import io.github.jes5199.pistonbreaking.ExpanderPath.Vec;
import io.github.jes5199.pistonbreaking.ExpanderPreview.Box;
import io.github.jes5199.pistonbreaking.ExpanderPreview.Held;
import io.github.jes5199.pistonbreaking.ExpanderPreview.Look;

/** D4: which outlines the preview draws, and in what colour. */
class ExpanderPreviewTest {
    private static final int MAX = ExpanderPath.DEFAULT_MAX_EXPANDERS;
    private static final Part S = Part.straight();

    private static List<Box> boxes(Dir facing, List<Part> parts, boolean telescoping, boolean folded, Held held, double x, double y, double z, int max) {
        return ExpanderPreview.boxes(facing, parts, telescoping, folded, held, x, y, z, max);
    }

    @Test
    void aFoldedTelescopingPistonShowsItsPathInWhite() {
        List<Box> got = boxes(Dir.EAST, List.of(S, Part.bend(Dir.UP)), true, true, Held.NOTHING_USEFUL, 0, 0, 0, MAX);
        assertEquals(List.of(
                new Box(new Vec(1, 0, 0), NodeKind.STRAIGHT, Look.PATH),
                new Box(new Vec(2, 0, 0), NodeKind.ELBOW, Look.PATH),
                new Box(new Vec(2, 1, 0), NodeKind.HEAD, Look.PATH)), got);
    }

    @Test
    void thePathIsUnfoldsOwnWithoutTheBase() {
        // Not a copy of the path logic: every block but the base, in unfold's order.
        List<Part> parts = List.of(S, S, S, Part.bend(Dir.UP), S, S, Part.bend(Dir.EAST), S);
        List<ExpanderPath.Node> path = ExpanderPath.unfold(Dir.NORTH, parts);
        List<Box> got = boxes(Dir.NORTH, parts, true, true, Held.NOTHING_USEFUL, 0, 0, 0, MAX);
        assertEquals(path.size() - 1, got.size());
        for (int k = 1; k < path.size(); k++) {
            assertEquals(path.get(k).pos(), got.get(k - 1).pos());
            assertEquals(path.get(k).kind(), got.get(k - 1).kind());
        }
    }

    @Test
    void theGamesPistonShowsNothingUnlessAnExpanderIsHeld() {
        assertEquals(List.of(), boxes(Dir.UP, List.of(), false, true, Held.NOTHING_USEFUL, 0, 1, 0, MAX));
    }

    @Test
    void thePistonsOwnPathIsHiddenWhileItIsOut() {
        // D7: nothing can be added while it is out, and the shaft itself is there to see.
        assertEquals(List.of(), boxes(Dir.UP, List.of(S, S), true, false, Held.NOTHING_USEFUL, 0, 1, 0, MAX));
        assertEquals(List.of(), boxes(Dir.UP, List.of(S, S), true, false, Held.STRAIGHT_EXPANDER, 0, 1, 0, MAX));
    }

    @Test
    void aStraightExpanderOnTheGamesPistonShowsTheNewPartAndHeadInGreen() {
        List<Box> got = boxes(Dir.NORTH, List.of(), false, true, Held.STRAIGHT_EXPANDER, 0, 0, -1, MAX);
        assertEquals(List.of(
                new Box(new Vec(0, 0, -1), NodeKind.STRAIGHT, Look.NEXT),
                new Box(new Vec(0, 0, -2), NodeKind.HEAD, Look.NEXT)), got);
    }

    @Test
    void aBentExpanderTurnsTowardTheLookAsInstallingDoes() {
        // The path now ends going up; the player looks mostly west and a little down.
        List<Part> parts = List.of(S, Part.bend(Dir.UP));
        List<Box> got = boxes(Dir.EAST, parts, true, true, Held.BENT_EXPANDER, -0.9, -0.3, 0.1, MAX);
        Dir turn = ExpanderPath.bendToward(Dir.UP, -0.9, -0.3, 0.1);
        assertEquals(Dir.WEST, turn);
        assertEquals(List.of(
                new Box(new Vec(1, 0, 0), NodeKind.STRAIGHT, Look.PATH),
                new Box(new Vec(2, 0, 0), NodeKind.ELBOW, Look.PATH),
                new Box(new Vec(2, 1, 0), NodeKind.ELBOW, Look.NEXT),
                new Box(new Vec(1, 1, 0), NodeKind.HEAD, Look.NEXT)), got);
    }

    @Test
    void aBendLookingAlongTheShaftStillTurnsAtRightAngles() {
        // Looking straight up a shaft going up: every way at right angles is as close; down, up, north... in the game's order, so north.
        List<Box> got = boxes(Dir.UP, List.of(), false, true, Held.BENT_EXPANDER, 0, 1, 0, MAX);
        assertEquals(new Box(new Vec(0, 1, 0), NodeKind.ELBOW, Look.NEXT), got.get(0));
        assertEquals(new Box(new Vec(0, 1, -1), NodeKind.HEAD, Look.NEXT), got.get(1));
    }

    @Test
    void aPartThatWouldCrossThePathIsRed() {
        // East, bend north, bend west, bend south: the next head would land on the first straight's block... and the base.
        List<Part> parts = List.of(Part.bend(Dir.NORTH), Part.bend(Dir.WEST));
        assertEquals(ExpanderPath.Problem.THROUGH_BASE, ExpanderPath.check(Dir.EAST, ExpanderPath.plus(parts, Part.bend(Dir.SOUTH)), MAX));
        List<Box> got = boxes(Dir.EAST, parts, true, true, Held.BENT_EXPANDER, 0, 0, 1, MAX);
        assertEquals(List.of(Look.PATH, Look.PATH, Look.REFUSED, Look.REFUSED), got.stream().map(Box::look).toList());
        assertEquals(new Vec(0, 0, 0), got.get(3).pos());
    }

    @Test
    void aPartOverTheLengthLimitIsRed() {
        // D6, with the limit the synced config gives: 2 parts held, a limit of 2, a third refused.
        List<Box> atLimit = boxes(Dir.SOUTH, List.of(S, S), true, true, Held.STRAIGHT_EXPANDER, 0, 0, 1, 2);
        assertEquals(List.of(Look.PATH, Look.PATH, Look.REFUSED, Look.REFUSED), atLimit.stream().map(Box::look).toList());
        List<Box> under = boxes(Dir.SOUTH, List.of(S, S), true, true, Held.STRAIGHT_EXPANDER, 0, 0, 1, 3);
        assertEquals(List.of(Look.PATH, Look.PATH, Look.NEXT, Look.NEXT), under.stream().map(Box::look).toList());
    }

    @Test
    void theThreeColoursDiffer() {
        assertTrue(Look.PATH.argb != Look.NEXT.argb && Look.NEXT.argb != Look.REFUSED.argb && Look.PATH.argb != Look.REFUSED.argb);
        assertEquals(0xFF, (Look.REFUSED.argb >> 16) & 0xFF, "Refused isn't red");
    }

    @Test
    void theTooltipRunsRepeatsTogether() {
        Part up = Part.bend(Dir.UP);
        assertEquals(List.of(new ExpanderPreview.Run(S, 3), new ExpanderPreview.Run(up, 2), new ExpanderPreview.Run(S, 1)),
                ExpanderPreview.runs(List.of(S, S, S, up, up, S)));
        assertEquals(List.of(), ExpanderPreview.runs(List.of()));
        assertEquals(List.of(new ExpanderPreview.Run(up, 1), new ExpanderPreview.Run(Part.bend(Dir.DOWN), 1)), ExpanderPreview.runs(List.of(up, Part.bend(Dir.DOWN))));
    }
}
