package io.github.jes5199.pistonbreaking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import io.github.jes5199.pistonbreaking.ChainRule.Back;
import io.github.jes5199.pistonbreaking.ChainRule.Bent;
import io.github.jes5199.pistonbreaking.ChainRule.Cell;
import io.github.jes5199.pistonbreaking.ChainRule.Front;
import io.github.jes5199.pistonbreaking.ChainRule.Reason;
import io.github.jes5199.pistonbreaking.ChainRule.Result;
import io.github.jes5199.pistonbreaking.ChainRule.Straight;
import io.github.jes5199.pistonbreaking.ExpanderPath.Dir;
import io.github.jes5199.pistonbreaking.ExpanderPath.Part;
import io.github.jes5199.pistonbreaking.ExpanderPath.Vec;

/** EXPANDERS.md D24, D25: when a Back, loose expanders and a Front make a piston. */
class ChainRuleTest {
    private static final int MAX = 32;

    /** A little world: what is where, anything else is "other". */
    private static final class World {
        final Map<Vec, Cell> cells = new HashMap<>();

        World put(int x, int y, int z, Cell cell) {
            cells.put(new Vec(x, y, z), cell);
            return this;
        }

        /** The lookup as seen from (x, y, z). */
        Function<Vec, Cell> from(int x, int y, int z) {
            return v -> cells.getOrDefault(new Vec(v.x() + x, v.y() + y, v.z() + z), ChainRule.OTHER);
        }

        Function<Vec, Cell> lookup() {
            return from(0, 0, 0);
        }
    }

    private static Back back(Dir d) {
        return new Back(d);
    }

    private static Front front(Dir d) {
        return new Front(d, false);
    }

    private static Straight straight(Dir along) {
        return new Straight(along);
    }

    private static Bent bent(Dir a, Dir b) {
        return new Bent(a, b);
    }

    @Test
    void aBackAndAFrontWithNothingBetweenAreAChainOfNoExpanders() {
        Result r = ChainRule.walk(new World().put(0, 0, 0, back(Dir.UP)).put(0, 1, 0, front(Dir.UP)).lookup(), MAX);
        assertTrue(r.ok(), "A back with a front on it: " + r);
        assertEquals(List.of(), r.chain().parts());
        assertEquals(new Vec(0, 1, 0), r.chain().front());
    }

    @Test
    void straightExpandersInALineMakeStraightParts() {
        World w = new World().put(0, 0, 0, back(Dir.EAST)).put(1, 0, 0, straight(Dir.EAST)).put(2, 0, 0, straight(Dir.WEST)).put(3, 0, 0, front(Dir.EAST));
        Result r = ChainRule.walk(w.lookup(), MAX);
        assertTrue(r.ok(), "Two straight expanders: " + r);
        assertEquals(List.of(Part.straight(), Part.straight()), r.chain().parts());
        assertEquals(List.of(new Vec(1, 0, 0), new Vec(2, 0, 0)), r.chain().expanders());
        assertEquals(new Vec(3, 0, 0), r.chain().front());
    }

    @Test
    void aBentExpanderTurnsTheChainEitherEndIn() {
        for (Bent elbow : List.of(bent(Dir.WEST, Dir.NORTH), bent(Dir.NORTH, Dir.WEST))) {
            // Facing east, then a bend north (its ends west, toward the back, and north), then a straight going north, then the front facing north.
            World w = new World().put(0, 0, 0, back(Dir.EAST)).put(1, 0, 0, elbow).put(1, 0, -1, straight(Dir.NORTH)).put(1, 0, -2, front(Dir.NORTH));
            Result r = ChainRule.walk(w.lookup(), MAX);
            assertTrue(r.ok(), "A bend north, given as " + elbow + ": " + r);
            assertEquals(List.of(Part.bend(Dir.NORTH), Part.straight()), r.chain().parts());
            assertEquals(ExpanderPath.unfold(Dir.EAST, r.chain().parts()).get(3).pos(), r.chain().front(), "The front isn't where the path puts the head");
        }
    }

    @Test
    void aVerticalBend() {
        World w = new World().put(0, 0, 0, back(Dir.SOUTH)).put(0, 0, 1, bent(Dir.UP, Dir.NORTH)).put(0, 1, 1, front(Dir.UP));
        Result r = ChainRule.walk(w.lookup(), MAX);
        assertTrue(r.ok(), "A bend up: " + r);
        assertEquals(List.of(Part.bend(Dir.UP)), r.chain().parts());
    }

    @Test
    void theFrontMustFaceTheWayTheChainArrives() {
        World w = new World().put(0, 0, 0, back(Dir.EAST)).put(1, 0, 0, straight(Dir.EAST)).put(2, 0, 0, front(Dir.UP));
        assertEquals(Reason.MISALIGNED, ChainRule.walk(w.lookup(), MAX).reason());
        // Facing the way the back faces isn't enough after a bend.
        w = new World().put(0, 0, 0, back(Dir.EAST)).put(1, 0, 0, bent(Dir.WEST, Dir.SOUTH)).put(1, 0, 1, front(Dir.EAST));
        assertEquals(Reason.MISALIGNED, ChainRule.walk(w.lookup(), MAX).reason());
    }

    @Test
    void aStraightExpanderLyingAcrossTheChainDoesNotFit() {
        World w = new World().put(0, 0, 0, back(Dir.EAST)).put(1, 0, 0, straight(Dir.UP)).put(2, 0, 0, front(Dir.EAST));
        assertEquals(Reason.MISALIGNED, ChainRule.walk(w.lookup(), MAX).reason());
    }

    @Test
    void aBendWithNoEndTowardTheChainDoesNotFit() {
        // Its ends are north and up: neither is west, back toward the back.
        World w = new World().put(0, 0, 0, back(Dir.EAST)).put(1, 0, 0, bent(Dir.NORTH, Dir.UP)).put(1, 1, 0, front(Dir.UP));
        assertEquals(Reason.MISALIGNED, ChainRule.walk(w.lookup(), MAX).reason());
        // Its other end leads the wrong way: the front is where a bend north would lead, but it turns south.
        w = new World().put(0, 0, 0, back(Dir.EAST)).put(1, 0, 0, bent(Dir.WEST, Dir.SOUTH)).put(1, 0, -1, front(Dir.NORTH));
        assertEquals(Reason.GAP, ChainRule.walk(w.lookup(), MAX).reason());
    }

    @Test
    void aGapStopsTheChain() {
        World w = new World().put(0, 0, 0, back(Dir.EAST)).put(1, 0, 0, straight(Dir.EAST)).put(3, 0, 0, straight(Dir.EAST)).put(4, 0, 0, front(Dir.EAST));
        assertEquals(Reason.GAP, ChainRule.walk(w.lookup(), MAX).reason());
        w = new World().put(0, 0, 0, back(Dir.EAST)).put(1, 0, 0, back(Dir.EAST));
        assertEquals(Reason.GAP, ChainRule.walk(w.lookup(), MAX).reason(), "A back on a back");
    }

    @Test
    void theWalkStartsOnlyAtABack() {
        assertEquals(Reason.NOT_A_BACK, ChainRule.walk(new World().put(0, 0, 0, front(Dir.EAST)).lookup(), MAX).reason());
    }

    @Test
    void theLengthLimitCountsExpanders() {
        World w = new World().put(0, 0, 0, back(Dir.UP));
        for (int y = 1; y <= 4; y++) {
            w.put(0, y, 0, straight(Dir.UP));
        }
        w.put(0, 5, 0, front(Dir.UP));
        assertTrue(ChainRule.walk(w.lookup(), 4).ok(), "Four expanders, the most allowed");
        Result over = ChainRule.walk(w.lookup(), 3);
        assertEquals(Reason.TOO_LONG, over.reason());
        assertEquals(4, over.chain().parts().size(), "Too long, the chain is still given, to say how long");
    }

    /** D6: an over-long chain says how many expanders it has and the most allowed, in that order, and nothing else does. */
    @Test
    void anOverLongChainSaysHowLongItIsAndTheLimit() throws IOException {
        World w = new World().put(0, 0, 0, back(Dir.UP));
        for (int y = 1; y <= 4; y++) {
            w.put(0, y, 0, straight(Dir.UP));
        }
        w.put(0, 5, 0, front(Dir.UP));
        ChainRule.TooLongMessage said = ChainRule.tooLongMessage(ChainRule.walk(w.lookup(), 3), 3);
        assertNotNull(said, "Four expanders with a limit of three: nothing was said");
        assertEquals(new ChainRule.TooLongMessage("message.pistonbreaking.chain_too_long", 4, 3), said);

        // The words: the key is there, and its two numbers read in the order they are given.
        String names;
        try (InputStream in = ChainRuleTest.class.getResourceAsStream("/assets/pistonbreaking/lang/en_us.json")) {
            assertNotNull(in, "The control: the names file wasn't found");
            names = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        Matcher m = Pattern.compile("\"" + Pattern.quote(said.key()) + "\":\\s*\"([^\"]*)\"").matcher(names);
        assertTrue(m.find(), "No words for " + said.key());
        assertEquals("That piston would have 4 expanders; it can't hold more than 3",
                String.format(m.group(1), said.expanders(), said.max()));

        // Nothing to say: a chain within the limit, and a chain that isn't whole.
        assertNull(ChainRule.tooLongMessage(ChainRule.walk(w.lookup(), 4), 4), "Within the limit");
        World gap = new World().put(0, 0, 0, back(Dir.UP)).put(0, 1, 0, straight(Dir.UP));
        assertNull(ChainRule.tooLongMessage(ChainRule.walk(gap.lookup(), 0), 0), "Not a whole chain");
    }

    @Test
    void aLoopOfBendsEndsTheWalk() {
        // Each bend leads to the next round a square, and the last back to the first: there is no end.
        World w = new World().put(0, 0, 0, back(Dir.EAST))
                .put(1, 0, 0, bent(Dir.WEST, Dir.NORTH)).put(1, 0, -1, bent(Dir.SOUTH, Dir.EAST))
                .put(2, 0, -1, bent(Dir.WEST, Dir.SOUTH)).put(2, 0, 0, bent(Dir.NORTH, Dir.WEST));
        Result r = ChainRule.walk(w.lookup(), MAX);
        assertTrue(!r.ok() && r.chain() == null, "A loop: " + r);
    }

    @Test
    void fromAnyBlockOfAChainTheBackIsFound() {
        World w = new World().put(0, 0, 0, back(Dir.EAST)).put(1, 0, 0, straight(Dir.EAST)).put(2, 0, 0, bent(Dir.WEST, Dir.UP))
                .put(2, 1, 0, straight(Dir.UP)).put(2, 2, 0, front(Dir.UP));
        int[][] blocks = {{0, 0, 0}, {1, 0, 0}, {2, 0, 0}, {2, 1, 0}, {2, 2, 0}};
        for (int[] b : blocks) {
            List<Vec> backs = ChainRule.backsFor(w.from(b[0], b[1], b[2]));
            assertEquals(List.of(new Vec(-b[0], -b[1], -b[2])), backs, "From " + java.util.Arrays.toString(b));
            assertTrue(ChainRule.walk(w.from(0, 0, 0), MAX).ok());
        }
    }

    @Test
    void aBackFacingAwayIsNotFound() {
        World w = new World().put(0, 0, 0, back(Dir.WEST)).put(1, 0, 0, straight(Dir.EAST)).put(2, 0, 0, front(Dir.EAST));
        assertEquals(List.of(), ChainRule.backsFor(w.from(1, 0, 0)));
        assertEquals(List.of(), ChainRule.backsFor(w.from(2, 0, 0)));
    }

    @Test
    void anExpanderBetweenTwoBacksFindsBoth() {
        World w = new World().put(0, 0, 0, back(Dir.EAST)).put(1, 0, 0, straight(Dir.EAST)).put(2, 0, 0, back(Dir.WEST));
        assertEquals(List.of(new Vec(1, 0, 0), new Vec(-1, 0, 0)), ChainRule.backsFor(w.from(1, 0, 0)));
    }

    @Test
    void nothingIsFoundFromOtherBlocks() {
        assertEquals(List.of(), ChainRule.backsFor(new World().lookup()));
        assertNull(ChainRule.walk(new World().lookup(), MAX).chain());
    }
}
