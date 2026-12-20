import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.jes5199.pistonbreaking.ExpanderPath;
import io.github.jes5199.pistonbreaking.ExpanderPath.Dir;
import io.github.jes5199.pistonbreaking.ExpanderPath.Node;
import io.github.jes5199.pistonbreaking.ExpanderPath.NodeKind;
import io.github.jes5199.pistonbreaking.ExpanderPath.Part;

/**
 * Prints, as JSON, the blocks of the telescoping pistons that tools/render_preview.py draws: the
 * brief's three examples and a sticky one part way out. The path is the mod's own
 * {@link ExpanderPath#unfold}, compiled from src/main/java, so the pictures show the path the
 * game will make. Which block state goes at each block of the path follows
 * TelescopingPistonBlockEntity's headState and segmentState; render_preview.py checks that the
 * models those states pick join up along the path.
 *
 *     javac -d OUT src/main/java/io/github/jes5199/pistonbreaking/ExpanderPath.java tools/ExpanderExamples.java
 *     java -cp OUT ExpanderExamples > examples.json
 */
public final class ExpanderExamples {
    private static final Part S = Part.straight();

    private record Example(String name, String title, Dir facing, boolean sticky, List<Part> parts, int progress) {
    }

    private static List<Part> straights(int n) {
        List<Part> parts = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            parts.add(S);
        }
        return parts;
    }

    static final List<Example> EXAMPLES = List.of(
            new Example("example1-eight-straight", "Example 1: eight straight expanders, all the way out", Dir.EAST, false, straights(8), 9),
            // "Left" as the picture is drawn, looking from the south-east: west.
            new Example("example2-up-then-left", "Example 2: facing up, one bend left; the head beside the bend, the base below", Dir.UP, false,
                    List.of(Part.bend(Dir.WEST)), 2),
            new Example("example3-forward3-up-forward2-right-on", "Example 3: forward 3, up, forward 2, right, onward", Dir.EAST, false,
                    // As in the game test forward_three_up_forward_two_right_and_on: facing east, right is south.
                    List.of(S, S, S, Part.bend(Dir.UP), S, S, Part.bend(Dir.SOUTH), S), 9),
            new Example("sticky-part-way-out", "A sticky one, 2 of 4 out, its head stopped on a bend up", Dir.EAST, true,
                    List.of(S, Part.bend(Dir.UP), S), 2));

    public static void main(String[] args) {
        StringBuilder out = new StringBuilder("[\n");
        for (int e = 0; e < EXAMPLES.size(); e++) {
            Example ex = EXAMPLES.get(e);
            if (ExpanderPath.check(ex.facing(), ex.parts(), ExpanderPath.DEFAULT_MAX_EXPANDERS) != null) {
                throw new IllegalStateException(ex.name() + " is a path the game refuses");
            }
            List<Node> path = ExpanderPath.unfold(ex.facing(), ex.parts());
            String prefix = ex.sticky() ? "sticky_" : "";
            out.append("  {\"name\": \"").append(ex.name()).append("\", \"title\": \"").append(ex.title())
                    .append("\", \"progress\": ").append(ex.progress()).append(", \"blocks\": [\n");
            for (int k = 0; k <= ex.progress(); k++) {
                Node node = path.get(k);
                String block;
                String state;
                if (k == 0) {
                    block = prefix + "telescoping_piston";
                    state = "\"facing\": \"" + ex.facing().id() + "\", \"extended\": \"" + (ex.progress() > 0) + "\"";
                } else if (k == ex.progress()) {
                    block = prefix + "telescoping_head";
                    state = "\"facing\": \"" + node.out().id() + "\", \"back\": \"" + node.in().opposite().id() + "\"";
                } else if (node.kind() == NodeKind.ELBOW) {
                    block = "expander_elbow";
                    state = "\"back\": \"" + node.in().opposite().id() + "\", \"front\": \"" + node.out().id() + "\"";
                } else {
                    block = "expander_shaft";
                    state = "\"axis\": \"" + (node.in().x != 0 ? "x" : node.in().y != 0 ? "y" : "z") + "\"";
                }
                out.append("    {\"block\": \"pistonbreaking:").append(block).append("\", \"state\": {").append(state)
                        .append("}, \"pos\": [").append(node.pos().x()).append(", ").append(node.pos().y()).append(", ").append(node.pos().z())
                        .append("], \"role\": \"").append(k == 0 ? "base" : k == ex.progress() ? "head" : node.kind().name().toLowerCase(Locale.ROOT))
                        .append("\", \"in\": \"").append(node.in().id()).append("\", \"out\": \"").append(node.out().id()).append("\"}")
                        .append(k < ex.progress() ? ",\n" : "\n");
            }
            out.append("  ]}").append(e < EXAMPLES.size() - 1 ? ",\n" : "\n");
        }
        System.out.print(out.append("]\n"));
    }
}
