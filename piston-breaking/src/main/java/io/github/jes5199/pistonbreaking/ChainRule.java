package io.github.jes5199.pistonbreaking;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import io.github.jes5199.pistonbreaking.ExpanderPath.Dir;
import io.github.jes5199.pistonbreaking.ExpanderPath.Part;
import io.github.jes5199.pistonbreaking.ExpanderPath.Vec;

/**
 * Whether a Piston Back, loose expanders lying on the ground and a Piston Front make a whole
 * telescoping piston (EXPANDERS.md D23, D24), kept apart from the game's classes so that unit
 * tests can read it. jes: "we want to be able to put piston expanders next to an unconnected
 * piston part and have it on the ground, once both ends are attached it assembles".
 *
 * <p>The world is given as a lookup from a position to what is there. {@link #walk} starts at a
 * Back and follows the expanders to a Front; {@link #backsFor} goes the other way, from any block
 * of a chain, to find the Backs a walk could start at.
 */
public final class ChainRule {
    private ChainRule() {
    }

    /** What a block is, as far as a chain is concerned. */
    public sealed interface Cell permits Back, Front, Straight, Bent, Other {
    }

    /** A lone Piston Back, its open face toward {@code facing}. */
    public record Back(Dir facing) implements Cell {
    }

    /** A lone Piston Front or Sticky Piston Front, facing {@code facing}. */
    public record Front(Dir facing, boolean sticky) implements Cell {
    }

    /** A loose straight expander, lying along the axis of {@code along} (either way along it: {@code along} and its opposite are the same). */
    public record Straight(Dir along) implements Cell {
        boolean lies(Dir d) {
            return d == along || d == along.opposite();
        }
    }

    /** A loose bent expander, with its two ends toward {@code a} and {@code b}. */
    public record Bent(Dir a, Dir b) implements Cell {
        /** The other end, if one end is toward {@code end}; null if neither is. */
        Dir otherEnd(Dir end) {
            if (a == end) {
                return b;
            }
            return b == end ? a : null;
        }
    }

    /** Anything else: air, stone, a piston, an assembled part. */
    public record Other() implements Cell {
    }

    public static final Cell OTHER = new Other();

    /** Why a chain didn't make a piston. */
    public enum Reason {
        /** The block the walk starts at isn't a lone Back. */
        NOT_A_BACK,
        /** Where the next block of the chain should be, there is something else, or nothing. */
        GAP,
        /** There is an expander, or a Front, but it doesn't line up with the way the chain comes into it. */
        MISALIGNED,
        /** It would be a whole piston, but has more expanders than the limit (D6). */
        TOO_LONG,
        /** The path the parts make wouldn't be allowed (D5); a chain of blocks can't really do this, but it is checked. */
        REFUSED
    }

    /**
     * A whole chain. {@code parts} are in the order from the Back, a bend's direction is the
     * way it turns (as installed parts are); {@code expanders} are where the expanders are, and
     * {@code front} where the Front is, all relative to the Back.
     */
    public record Chain(Dir facing, List<Part> parts, boolean sticky, List<Vec> expanders, Vec front) {
    }

    /** What {@link #walk} found: a chain, or why there is none. With TOO_LONG the chain is given too, for saying so. */
    public record Result(Chain chain, Reason reason) {
        public boolean ok() {
            return reason == null;
        }
    }

    /** The lang key for {@link #tooLongMessage}: how many expanders the chain has, then the most allowed. */
    public static final String TOO_LONG_KEY = "message.pistonbreaking.chain_too_long";

    /** What the players nearby are told about a whole chain with too many expanders (D6): the key and its two numbers. */
    public record TooLongMessage(String key, int expanders, int max) {
    }

    /** The message for a walk that found a whole chain with too many expanders, or null if there is nothing to say. */
    public static TooLongMessage tooLongMessage(Result result, int maxExpanders) {
        if (result.reason() != Reason.TOO_LONG || result.chain() == null) {
            return null;
        }
        return new TooLongMessage(TOO_LONG_KEY, result.chain().parts().size(), maxExpanders);
    }

    /**
     * D24. Starts at the Back at the origin and steps out the way it faces. Each block must have
     * an end toward the block it was come into from: a straight one lies along the way the walk
     * goes, which goes on; a bent one has one end back toward the walk, and the walk turns to its
     * other end. The walk must end at a Front facing the way the walk goes as it arrives. Zero
     * expanders is a plain Back and Front. {@code maxExpanders} is D6's limit.
     */
    public static Result walk(Function<Vec, Cell> lookup, int maxExpanders) {
        if (!(lookup.apply(Vec.ORIGIN) instanceof Back back)) {
            return new Result(null, Reason.NOT_A_BACK);
        }
        Dir going = back.facing();
        Vec pos = Vec.ORIGIN;
        List<Part> parts = new ArrayList<>();
        List<Vec> expanders = new ArrayList<>();
        Set<Vec> seen = new HashSet<>();
        seen.add(pos);
        // A chain can't be longer than the most any setting allows; this stops a walk round a loop too.
        while (parts.size() <= ExpanderPath.MAX_MAX_EXPANDERS) {
            pos = pos.plus(going);
            if (!seen.add(pos)) {
                return new Result(null, Reason.REFUSED);
            }
            Cell cell = lookup.apply(pos);
            if (cell instanceof Front front) {
                if (front.facing() != going) {
                    return new Result(null, Reason.MISALIGNED);
                }
                Chain chain = new Chain(back.facing(), List.copyOf(parts), front.sticky(), List.copyOf(expanders), pos);
                if (parts.size() > maxExpanders) {
                    return new Result(chain, Reason.TOO_LONG);
                }
                if (ExpanderPath.check(back.facing(), chain.parts(), maxExpanders) != null) {
                    return new Result(null, Reason.REFUSED);
                }
                return new Result(chain, null);
            } else if (cell instanceof Straight straight) {
                if (!straight.lies(going)) {
                    return new Result(null, Reason.MISALIGNED);
                }
                parts.add(Part.straight());
            } else if (cell instanceof Bent bent) {
                Dir out = bent.otherEnd(going.opposite());
                if (out == null || !out.perpendicularTo(going)) {
                    return new Result(null, Reason.MISALIGNED);
                }
                parts.add(Part.bend(out));
                going = out;
            } else {
                return new Result(null, Reason.GAP);
            }
            expanders.add(pos);
        }
        return new Result(null, Reason.TOO_LONG);
    }

    /**
     * D25. From a block that has just come into place, the places of the Backs a chain through it
     * could start from, relative to it: the block itself if it is a Back; else following the
     * chain back, behind a Front, or out of either end of an expander, through expanders that
     * line up, to a Back whose open face is toward the last block. At most two (an expander's two
     * ends); none if no chain can be through it.
     */
    public static List<Vec> backsFor(Function<Vec, Cell> lookup) {
        Cell start = lookup.apply(Vec.ORIGIN);
        List<Vec> backs = new ArrayList<>();
        if (start instanceof Back) {
            backs.add(Vec.ORIGIN);
        } else if (start instanceof Front front) {
            addBack(backs, lookup, front.facing().opposite());
        } else if (start instanceof Straight straight) {
            addBack(backs, lookup, straight.along());
            addBack(backs, lookup, straight.along().opposite());
        } else if (start instanceof Bent bent) {
            addBack(backs, lookup, bent.a());
            addBack(backs, lookup, bent.b());
        }
        return backs;
    }

    /** Walks back from the origin going {@code going}, toward the Back. */
    private static void addBack(List<Vec> backs, Function<Vec, Cell> lookup, Dir going) {
        Vec pos = Vec.ORIGIN;
        Set<Vec> seen = new HashSet<>();
        seen.add(pos);
        for (int steps = 0; steps <= ExpanderPath.MAX_MAX_EXPANDERS + 1; steps++) {
            pos = pos.plus(going);
            if (!seen.add(pos)) {
                return;
            }
            Cell cell = lookup.apply(pos);
            if (cell instanceof Back back) {
                if (back.facing() == going.opposite() && !backs.contains(pos)) {
                    backs.add(pos);
                }
                return;
            } else if (cell instanceof Straight straight) {
                if (!straight.lies(going)) {
                    return;
                }
            } else if (cell instanceof Bent bent) {
                Dir out = bent.otherEnd(going.opposite());
                if (out == null) {
                    return;
                }
                going = out;
            } else {
                return;
            }
        }
    }
}
