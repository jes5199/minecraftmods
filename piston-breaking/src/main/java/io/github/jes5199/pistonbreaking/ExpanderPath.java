package io.github.jes5199.pistonbreaking;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The path a telescoping piston's head takes, worked out without the game's classes so that unit
 * tests can read it ("Keep path calculation separate from world mutation"). EXPANDERS.md holds the
 * decisions; D-numbers below point at them.
 *
 * <p>A piston facing {@code facing} with parts p1..pN unfolds into N + 2 blocks: the base at the
 * origin, one block for each expander, then the head one block beyond the last. The shaft goes
 * into the first expander's block in the direction the piston faces. A straight expander lets it
 * carry on; a bent one is an elbow, where the shaft turns toward the part's bend direction, so the
 * next block is that way.
 */
public final class ExpanderPath {
    /** D6: the length limit when the server config says nothing, and the range it may say. */
    public static final int DEFAULT_MAX_EXPANDERS = 32;
    public static final int MIN_MAX_EXPANDERS = 1;
    public static final int MAX_MAX_EXPANDERS = 256;

    private ExpanderPath() {
    }

    /** The six directions, in the game's own order (down, up, north, south, west, east), so that {@code ordinal()} matches its Direction. */
    public enum Dir {
        DOWN(0, -1, 0),
        UP(0, 1, 0),
        NORTH(0, 0, -1),
        SOUTH(0, 0, 1),
        WEST(-1, 0, 0),
        EAST(1, 0, 0);

        public final int x;
        public final int y;
        public final int z;

        Dir(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public Dir opposite() {
            return of(-x, -y, -z);
        }

        public boolean perpendicularTo(Dir other) {
            return x * other.x + y * other.y + z * other.z == 0;
        }

        /** The lower-case name, such as "up", the same as the game's. */
        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Dir byId(String id) {
            return valueOf(id.toUpperCase(Locale.ROOT));
        }

        /** The direction of this one step, or an exception if it isn't one step along one axis. */
        public static Dir of(int x, int y, int z) {
            for (Dir d : values()) {
                if (d.x == x && d.y == y && d.z == z) {
                    return d;
                }
            }
            throw new IllegalArgumentException("Not a direction: " + x + ", " + y + ", " + z);
        }
    }

    /** A block position relative to the base. */
    public record Vec(int x, int y, int z) {
        public static final Vec ORIGIN = new Vec(0, 0, 0);

        public Vec plus(Dir d) {
            return new Vec(x + d.x, y + d.y, z + d.z);
        }
    }

    public enum PartType {
        STRAIGHT,
        BEND
    }

    /** One installed expander. A bend's direction is absolute, in the frame the piston faces now (D9). */
    public record Part(PartType type, Dir bend) {
        public Part {
            if ((type == PartType.BEND) != (bend != null)) {
                throw new IllegalArgumentException("A bend needs a direction and a straight part has none: " + type + " " + bend);
            }
        }

        public static Part straight() {
            return new Part(PartType.STRAIGHT, null);
        }

        public static Part bend(Dir toward) {
            return new Part(PartType.BEND, toward);
        }

        /** "straight", or "bend_" and a direction, such as "bend_up". Saved in worlds and items: don't change it. */
        public String id() {
            return type == PartType.STRAIGHT ? "straight" : "bend_" + bend.id();
        }

        public static Part byId(String id) {
            if (id.equals("straight")) {
                return straight();
            }
            if (id.startsWith("bend_")) {
                return bend(Dir.byId(id.substring("bend_".length())));
            }
            throw new IllegalArgumentException("Not an expander part: " + id);
        }

        public Part rotated(Dir from, Dir to) {
            return type == PartType.STRAIGHT ? this : bend(rotate(bend, from, to));
        }
    }

    /** What sits at each block of the unfolded path. */
    public enum NodeKind {
        BASE,
        STRAIGHT,
        ELBOW,
        HEAD
    }

    /**
     * One block of the unfolded path. {@code in} is the way the shaft comes into it and {@code out}
     * the way it leaves; they differ only at an elbow. For the base both are the piston's facing,
     * and for the head both are the way the head faces.
     */
    public record Node(Vec pos, Dir in, Dir out, NodeKind kind) {
    }

    /** Why a path is refused (D5, D6). */
    public enum Problem {
        TOO_LONG,
        BEND_NOT_AT_RIGHT_ANGLES,
        CROSSES_ITSELF,
        THROUGH_BASE
    }

    /** The whole path, base first and head last: parts.size() + 2 nodes. It does not check the path; see {@link #check}. */
    public static List<Node> unfold(Dir facing, List<Part> parts) {
        List<Node> nodes = new ArrayList<>(parts.size() + 2);
        Vec pos = Vec.ORIGIN;
        nodes.add(new Node(pos, facing, facing, NodeKind.BASE));
        Dir going = facing;
        for (Part part : parts) {
            pos = pos.plus(going);
            Dir out = part.type() == PartType.BEND ? part.bend() : going;
            nodes.add(new Node(pos, going, out, part.type() == PartType.BEND ? NodeKind.ELBOW : NodeKind.STRAIGHT));
            going = out;
        }
        nodes.add(new Node(pos.plus(going), going, going, NodeKind.HEAD));
        return Collections.unmodifiableList(nodes);
    }

    /** The way the head faces at the end of these parts, which is also the way into the next part added. */
    public static Dir headFacing(Dir facing, List<Part> parts) {
        Dir going = facing;
        for (Part part : parts) {
            if (part.type() == PartType.BEND) {
                going = part.bend();
            }
        }
        return going;
    }

    /** What is wrong with this path, or null if nothing is. maxExpanders is D6's limit. */
    public static Problem check(Dir facing, List<Part> parts, int maxExpanders) {
        if (parts.size() > maxExpanders) {
            return Problem.TOO_LONG;
        }
        List<Node> nodes = unfold(facing, parts);
        for (Node node : nodes) {
            if (node.kind() == NodeKind.ELBOW && !node.out().perpendicularTo(node.in())) {
                return Problem.BEND_NOT_AT_RIGHT_ANGLES;
            }
        }
        Set<Vec> seen = new HashSet<>();
        seen.add(Vec.ORIGIN);
        for (Node node : nodes.subList(1, nodes.size())) {
            if (node.pos().equals(Vec.ORIGIN)) {
                return Problem.THROUGH_BASE;
            }
            if (!seen.add(node.pos())) {
                return Problem.CROSSES_ITSELF;
            }
        }
        return null;
    }

    /** The parts with one more on the end, for checking before installing it. */
    public static List<Part> plus(List<Part> parts, Part next) {
        List<Part> longer = new ArrayList<>(parts);
        longer.add(next);
        return List.copyOf(longer);
    }

    /**
     * D9. Turns a direction the way a piston turns when it was configured facing {@code from} and
     * is placed facing {@code to}. Between two horizontal facings it turns about the vertical, so
     * up stays up. Otherwise it is the quarter turn about the axis at right angles to both; from up
     * to down, or down to up, it is the half turn about the east-west axis.
     */
    public static Dir rotate(Dir d, Dir from, Dir to) {
        if (from == to) {
            return d;
        }
        Dir axis;
        if (from == to.opposite()) {
            axis = from.y == 0 ? Dir.UP : Dir.EAST;
            // A half turn about the axis k: v -> 2k(k.v) - v.
            int kv = dot(axis, d);
            return Dir.of(2 * axis.x * kv - d.x, 2 * axis.y * kv - d.y, 2 * axis.z * kv - d.z);
        }
        // A quarter turn about k = from x to, which takes from to to: v -> k x v + k(k.v).
        int kx = from.y * to.z - from.z * to.y;
        int ky = from.z * to.x - from.x * to.z;
        int kz = from.x * to.y - from.y * to.x;
        int kv = kx * d.x + ky * d.y + kz * d.z;
        return Dir.of(ky * d.z - kz * d.y + kx * kv, kz * d.x - kx * d.z + ky * kv, kx * d.y - ky * d.x + kz * kv);
    }

    public static List<Part> rotate(List<Part> parts, Dir from, Dir to) {
        List<Part> turned = new ArrayList<>(parts.size());
        for (Part part : parts) {
            turned.add(part.rotated(from, to));
        }
        return List.copyOf(turned);
    }

    /**
     * D2. Of the four directions at right angles to {@code in}, the one closest to where the
     * player looks. Up and down count. On a tie the first in the game's order wins.
     */
    public static Dir bendToward(Dir in, double lookX, double lookY, double lookZ) {
        Dir best = null;
        double bestDot = Double.NEGATIVE_INFINITY;
        for (Dir d : Dir.values()) {
            if (!d.perpendicularTo(in)) {
                continue;
            }
            double dot = d.x * lookX + d.y * lookY + d.z * lookZ;
            if (dot > bestDot + 1e-9) {
                best = d;
                bestDot = dot;
            }
        }
        return best;
    }

    private static int dot(Dir a, Dir b) {
        return a.x * b.x + a.y * b.y + a.z * b.z;
    }
}
