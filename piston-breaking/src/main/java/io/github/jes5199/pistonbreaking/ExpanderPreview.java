package io.github.jes5199.pistonbreaking;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * D4, the preview, decided without the game's classes so that unit tests can read it: given the
 * piston being looked at, what the player holds and where they look, which blocks get an outline
 * and in what colour. {@code ExpanderPreviewRenderer}, on the client only, draws them.
 *
 * <p>The path comes from {@link ExpanderPath#unfold} and the would-be next part from
 * {@link ExpanderPath#bendToward} and {@link ExpanderPath#check}, the same calls installing
 * makes ({@link Expanders#install}), so the preview shows what a click would do.
 */
public final class ExpanderPreview {
    private ExpanderPreview() {
    }

    /** What the player has in hand, as far as the preview cares. */
    public enum Held {
        NOTHING_USEFUL,
        STRAIGHT_EXPANDER,
        BENT_EXPANDER
    }

    /** The colour of an outline. */
    public enum Look {
        /** A block of the path the piston has now: white. */
        PATH(0xE0FFFFFF),
        /** The part about to be added, and where the head would then stop: green. */
        NEXT(0xE040FF40),
        /** The same, when installing it would be refused (D5, D6): red. */
        REFUSED(0xE0FF3030);

        /** ARGB, as the game's line drawing takes it. */
        public final int argb;

        Look(int argb) {
            this.argb = argb;
        }
    }

    /** One outline: a block relative to the base, what goes there, and its colour. */
    public record Box(ExpanderPath.Vec pos, ExpanderPath.NodeKind kind, Look look) {
    }

    /**
     * The outlines to draw. {@code telescoping} says whether the piston is a telescoping one (with
     * {@code parts}) or the game's own (parts empty); {@code folded} is D7's. The look vector need
     * not be of unit length. Returns no boxes when there is nothing to show: a piston that is out,
     * or the game's piston with no expander in hand.
     */
    public static List<Box> boxes(ExpanderPath.Dir facing, List<ExpanderPath.Part> parts, boolean telescoping, boolean folded,
            Held held, double lookX, double lookY, double lookZ, int maxExpanders) {
        if (!folded) {
            return List.of();
        }
        ExpanderPath.Part next = switch (held) {
            case STRAIGHT_EXPANDER -> ExpanderPath.Part.straight();
            case BENT_EXPANDER -> ExpanderPath.Part.bend(ExpanderPath.bendToward(ExpanderPath.headFacing(facing, parts), lookX, lookY, lookZ));
            case NOTHING_USEFUL -> null;
        };
        if (next == null && !telescoping) {
            return List.of();
        }
        List<Box> boxes = new ArrayList<>();
        if (next == null) {
            List<ExpanderPath.Node> path = ExpanderPath.unfold(facing, parts);
            for (ExpanderPath.Node node : path.subList(1, path.size())) {
                boxes.add(new Box(node.pos(), node.kind(), Look.PATH));
            }
            return Collections.unmodifiableList(boxes);
        }
        // With a part in hand: the path as it would be, the new part and the head beyond it marked.
        List<ExpanderPath.Part> longer = ExpanderPath.plus(parts, next);
        Look added = ExpanderPath.check(facing, longer, maxExpanders) == null ? Look.NEXT : Look.REFUSED;
        List<ExpanderPath.Node> path = ExpanderPath.unfold(facing, longer);
        for (int k = 1; k < path.size(); k++) {
            ExpanderPath.Node node = path.get(k);
            boxes.add(new Box(node.pos(), node.kind(), k <= parts.size() ? Look.PATH : added));
        }
        return Collections.unmodifiableList(boxes);
    }

    /** One part and how many times it comes in a row: "straight ×3" in a tooltip. */
    public record Run(ExpanderPath.Part part, int count) {
    }

    /** D4's shorter preview, for the item's tooltip: the parts with repeats run together. */
    public static List<Run> runs(List<ExpanderPath.Part> parts) {
        List<Run> runs = new ArrayList<>();
        for (ExpanderPath.Part part : parts) {
            int last = runs.size() - 1;
            if (last >= 0 && runs.get(last).part().equals(part)) {
                runs.set(last, new Run(part, runs.get(last).count() + 1));
            } else {
                runs.add(new Run(part, 1));
            }
        }
        return Collections.unmodifiableList(runs);
    }
}
