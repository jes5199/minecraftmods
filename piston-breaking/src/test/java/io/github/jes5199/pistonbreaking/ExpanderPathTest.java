package io.github.jes5199.pistonbreaking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import io.github.jes5199.pistonbreaking.ExpanderPath.Dir;
import io.github.jes5199.pistonbreaking.ExpanderPath.Node;
import io.github.jes5199.pistonbreaking.ExpanderPath.NodeKind;
import io.github.jes5199.pistonbreaking.ExpanderPath.Part;
import io.github.jes5199.pistonbreaking.ExpanderPath.Problem;
import io.github.jes5199.pistonbreaking.ExpanderPath.Vec;

class ExpanderPathTest {
    private static final int MAX = ExpanderPath.DEFAULT_MAX_EXPANDERS;
    private static final Part S = Part.straight();

    private static Part bend(Dir d) {
        return Part.bend(d);
    }

    private static List<Vec> positions(List<Node> nodes) {
        return nodes.stream().map(Node::pos).toList();
    }

    @Test
    void noPartsIsABaseAndAHead() {
        List<Node> nodes = ExpanderPath.unfold(Dir.NORTH, List.of());
        assertEquals(List.of(new Node(Vec.ORIGIN, Dir.NORTH, Dir.NORTH, NodeKind.BASE), new Node(new Vec(0, 0, -1), Dir.NORTH, Dir.NORTH, NodeKind.HEAD)), nodes);
        assertNull(ExpanderPath.check(Dir.NORTH, List.of(), MAX));
    }

    @Test
    void straightPartsGoOnTheWayThePistonFaces() {
        List<Node> nodes = ExpanderPath.unfold(Dir.EAST, List.of(S, S, S));
        assertEquals(List.of(new Vec(0, 0, 0), new Vec(1, 0, 0), new Vec(2, 0, 0), new Vec(3, 0, 0), new Vec(4, 0, 0)), positions(nodes));
        assertEquals(List.of(NodeKind.BASE, NodeKind.STRAIGHT, NodeKind.STRAIGHT, NodeKind.STRAIGHT, NodeKind.HEAD), nodes.stream().map(Node::kind).toList());
        for (Node node : nodes) {
            assertEquals(Dir.EAST, node.in());
            assertEquals(Dir.EAST, node.out());
        }
        assertEquals(Dir.EAST, ExpanderPath.headFacing(Dir.EAST, List.of(S, S, S)));
        assertNull(ExpanderPath.check(Dir.EAST, List.of(S, S, S), MAX));
    }

    @Test
    void aBendFromAHorizontalFacingTurnsAllFourWays() {
        // The elbow is at the bend's own block; the head is one block on in the new direction.
        for (Dir turn : List.of(Dir.UP, Dir.DOWN, Dir.NORTH, Dir.SOUTH)) {
            List<Node> nodes = ExpanderPath.unfold(Dir.EAST, List.of(bend(turn)));
            assertEquals(3, nodes.size());
            assertEquals(new Node(new Vec(1, 0, 0), Dir.EAST, turn, NodeKind.ELBOW), nodes.get(1));
            assertEquals(new Node(new Vec(1 + turn.x, turn.y, turn.z), turn, turn, NodeKind.HEAD), nodes.get(2));
            assertEquals(turn, ExpanderPath.headFacing(Dir.EAST, List.of(bend(turn))));
            assertNull(ExpanderPath.check(Dir.EAST, List.of(bend(turn)), MAX), "bend " + turn);
        }
    }

    @Test
    void aBendAlongTheShaftIsRefused() {
        assertEquals(Problem.BEND_NOT_AT_RIGHT_ANGLES, ExpanderPath.check(Dir.EAST, List.of(bend(Dir.EAST)), MAX));
        assertEquals(Problem.BEND_NOT_AT_RIGHT_ANGLES, ExpanderPath.check(Dir.EAST, List.of(bend(Dir.WEST)), MAX));
        assertEquals(Problem.BEND_NOT_AT_RIGHT_ANGLES, ExpanderPath.check(Dir.UP, List.of(S, bend(Dir.NORTH), bend(Dir.SOUTH)), MAX));
    }

    @Test
    void bendsFromAVerticalFacingAndBackUp() {
        for (Dir turn : List.of(Dir.NORTH, Dir.SOUTH, Dir.EAST, Dir.WEST)) {
            List<Part> parts = List.of(bend(turn));
            assertNull(ExpanderPath.check(Dir.UP, parts, MAX));
            assertEquals(new Vec(turn.x, 1, turn.z), ExpanderPath.unfold(Dir.UP, parts).get(2).pos());
        }
        // Facing north, turn up, then north again: a step.
        List<Part> step = List.of(bend(Dir.UP), bend(Dir.NORTH));
        assertEquals(List.of(new Vec(0, 0, 0), new Vec(0, 0, -1), new Vec(0, 1, -1), new Vec(0, 1, -2)), positions(ExpanderPath.unfold(Dir.NORTH, step)));
        assertEquals(Dir.NORTH, ExpanderPath.headFacing(Dir.NORTH, step));
        assertNull(ExpanderPath.check(Dir.NORTH, step, MAX));
    }

    @Test
    void severalBends() {
        List<Part> parts = List.of(S, bend(Dir.SOUTH), S, bend(Dir.EAST), bend(Dir.DOWN));
        List<Node> nodes = ExpanderPath.unfold(Dir.EAST, parts);
        assertEquals(List.of(new Vec(0, 0, 0), new Vec(1, 0, 0), new Vec(2, 0, 0), new Vec(2, 0, 1), new Vec(2, 0, 2), new Vec(3, 0, 2), new Vec(3, -1, 2)), positions(nodes));
        assertEquals(List.of(NodeKind.BASE, NodeKind.STRAIGHT, NodeKind.ELBOW, NodeKind.STRAIGHT, NodeKind.ELBOW, NodeKind.ELBOW, NodeKind.HEAD), nodes.stream().map(Node::kind).toList());
        assertEquals(new Node(new Vec(2, 0, 1), Dir.SOUTH, Dir.SOUTH, NodeKind.STRAIGHT), nodes.get(3));
        assertEquals(new Node(new Vec(3, 0, 2), Dir.EAST, Dir.DOWN, NodeKind.ELBOW), nodes.get(5));
        assertEquals(Dir.DOWN, ExpanderPath.headFacing(Dir.EAST, parts));
        assertNull(ExpanderPath.check(Dir.EAST, parts, MAX));
    }

    @Test
    void aLongWindingPathIn3D() {
        // A helix-like climb: east, north, west, south, each turn going up a level, 30 parts.
        List<Part> parts = new ArrayList<>();
        Dir[] ring = {Dir.NORTH, Dir.UP, Dir.WEST, Dir.UP, Dir.SOUTH, Dir.UP, Dir.EAST, Dir.UP};
        int i = 0;
        while (parts.size() < 30) {
            parts.add(S);
            parts.add(bend(ring[i++ % ring.length]));
        }
        assertEquals(30, parts.size());
        assertNull(ExpanderPath.check(Dir.EAST, parts, MAX));
        List<Node> nodes = ExpanderPath.unfold(Dir.EAST, parts);
        assertEquals(32, nodes.size());
        // Every step is to a neighbouring block, the way the last block went out.
        for (int n = 1; n < nodes.size(); n++) {
            Node prev = nodes.get(n - 1);
            Node next = nodes.get(n);
            assertEquals(prev.pos().plus(prev.out()), next.pos(), "step " + n);
            assertEquals(prev.out(), next.in(), "step " + n);
        }
        assertEquals(Problem.TOO_LONG, ExpanderPath.check(Dir.EAST, parts, 29));
    }

    @Test
    void theLengthLimitCountsExpanders() {
        List<Part> parts = new ArrayList<>();
        for (int n = 0; n < MAX; n++) {
            parts.add(S);
        }
        assertNull(ExpanderPath.check(Dir.UP, parts, MAX));
        parts.add(S);
        assertEquals(Problem.TOO_LONG, ExpanderPath.check(Dir.UP, parts, MAX));
    }

    @Test
    void aPathThatCrossesItselfIsRefused() {
        // East, then a square loop back over the first expander's block: north, west, south.
        List<Part> loop = List.of(S, S, bend(Dir.NORTH), bend(Dir.WEST), bend(Dir.SOUTH));
        assertEquals(Problem.CROSSES_ITSELF, ExpanderPath.check(Dir.EAST, loop, MAX));
        // The head itself landing on an expander counts too.
        List<Part> headOnShaft = List.of(S, S, bend(Dir.UP), bend(Dir.WEST), bend(Dir.DOWN));
        assertEquals(Problem.CROSSES_ITSELF, ExpanderPath.check(Dir.EAST, headOnShaft, MAX));
        // The control: one block further out it doesn't cross.
        assertNull(ExpanderPath.check(Dir.EAST, List.of(S, S, bend(Dir.UP), S, bend(Dir.WEST), bend(Dir.DOWN)), MAX));
    }

    @Test
    void aPathThroughTheBaseIsRefused() {
        // East one, up, west, down: the head lands on the base.
        assertEquals(Problem.THROUGH_BASE, ExpanderPath.check(Dir.EAST, List.of(bend(Dir.UP), bend(Dir.WEST), bend(Dir.DOWN)), MAX));
        // And a shaft that goes on through it and out the back.
        assertEquals(Problem.THROUGH_BASE, ExpanderPath.check(Dir.EAST, List.of(bend(Dir.UP), bend(Dir.WEST), bend(Dir.DOWN), S, S), MAX));
    }

    @Test
    void rotatingTakesTheFacingWhereItGoes() {
        for (Dir from : Dir.values()) {
            for (Dir to : Dir.values()) {
                assertEquals(to, ExpanderPath.rotate(from, from, to), from + " to " + to);
                // A rotation keeps right angles and opposites.
                for (Dir d : Dir.values()) {
                    assertEquals(ExpanderPath.rotate(d, from, to).opposite(), ExpanderPath.rotate(d.opposite(), from, to));
                }
            }
        }
    }

    @Test
    void rotatingBetweenHorizontalFacingsKeepsUpUp() {
        for (Dir from : List.of(Dir.NORTH, Dir.SOUTH, Dir.EAST, Dir.WEST)) {
            for (Dir to : List.of(Dir.NORTH, Dir.SOUTH, Dir.EAST, Dir.WEST)) {
                assertEquals(Dir.UP, ExpanderPath.rotate(Dir.UP, from, to));
                assertEquals(Dir.DOWN, ExpanderPath.rotate(Dir.DOWN, from, to));
            }
        }
        // Facing east, a bend to the right (south); turned to face north, the right is east.
        assertEquals(Dir.EAST, ExpanderPath.rotate(Dir.SOUTH, Dir.EAST, Dir.NORTH));
        assertEquals(Dir.WEST, ExpanderPath.rotate(Dir.SOUTH, Dir.EAST, Dir.SOUTH));
    }

    @Test
    void aRotatedPathIsTheSamePathTurned() {
        List<Part> parts = List.of(S, bend(Dir.SOUTH), S, bend(Dir.UP), bend(Dir.WEST));
        for (Dir to : Dir.values()) {
            List<Part> turned = ExpanderPath.rotate(parts, Dir.EAST, to);
            assertNull(ExpanderPath.check(to, turned, MAX), "turned to " + to);
            List<Node> a = ExpanderPath.unfold(Dir.EAST, parts);
            List<Node> b = ExpanderPath.unfold(to, turned);
            for (int n = 0; n < a.size(); n++) {
                assertEquals(ExpanderPath.rotate(a.get(n).out(), Dir.EAST, to), b.get(n).out(), "node " + n + " turned to " + to);
                assertEquals(a.get(n).kind(), b.get(n).kind());
            }
            assertEquals(ExpanderPath.rotate(ExpanderPath.headFacing(Dir.EAST, parts), Dir.EAST, to), ExpanderPath.headFacing(to, turned));
        }
        // From east to up, the quarter turn about south: up goes west.
        assertEquals(List.of(S, bend(Dir.WEST)), ExpanderPath.rotate(List.of(S, bend(Dir.UP)), Dir.EAST, Dir.UP));
        // From up to down, the half turn about east-west: north goes south, east stays.
        assertEquals(Dir.SOUTH, ExpanderPath.rotate(Dir.NORTH, Dir.UP, Dir.DOWN));
        assertEquals(Dir.EAST, ExpanderPath.rotate(Dir.EAST, Dir.UP, Dir.DOWN));
    }

    @Test
    void theBendGoesTowardWhereThePlayerLooks() {
        // Shaft going east. Looking mostly south and a little up: south.
        assertEquals(Dir.SOUTH, ExpanderPath.bendToward(Dir.EAST, 0.3, 0.2, 0.9));
        // Looking up and along the shaft: the shaft's own way doesn't count, so up.
        assertEquals(Dir.UP, ExpanderPath.bendToward(Dir.EAST, 0.9, 0.4, 0.1));
        assertEquals(Dir.DOWN, ExpanderPath.bendToward(Dir.EAST, -0.5, -0.6, 0.2));
        assertEquals(Dir.NORTH, ExpanderPath.bendToward(Dir.EAST, 0.0, 0.1, -0.5));
        // Shaft going up: only the four horizontals.
        assertEquals(Dir.WEST, ExpanderPath.bendToward(Dir.UP, -0.7, 0.7, 0.1));
        assertEquals(Dir.SOUTH, ExpanderPath.bendToward(Dir.DOWN, 0.1, -0.99, 0.2));
        // The answer is always at right angles to the shaft.
        for (Dir in : Dir.values()) {
            for (Dir look : Dir.values()) {
                assertEquals(true, ExpanderPath.bendToward(in, look.x, look.y, look.z).perpendicularTo(in));
            }
        }
    }

    @Test
    void partsKeepTheirIds() {
        for (Part p : List.of(S, bend(Dir.UP), bend(Dir.DOWN), bend(Dir.NORTH), bend(Dir.SOUTH), bend(Dir.EAST), bend(Dir.WEST))) {
            assertEquals(p, Part.byId(p.id()));
        }
        assertEquals("bend_north", bend(Dir.NORTH).id());
        assertEquals("straight", S.id());
    }
}
