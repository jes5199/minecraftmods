package io.github.jes5199.themock;

import java.util.ArrayList;
import java.util.List;

/**
 * The shape of the frame for a portal to the Mock, kept apart from the game's classes so that
 * unit tests can read it. The rules are jes's, and THE-MOCK.md quotes them.
 *
 * <p>"the portal must be made of crying obsidian", in the pattern he drew. "the whole bottom row
 * is allowed to be obsidian except the leftmost. the right wall can be all obsidian except the
 * second from the bottom". The frame is 4 wide and 5 tall, and jes said "yes" to this grid.
 *
 * <p>This class knows the frame as jes drew it, seen from the front. A frame seen from behind is
 * the same frame flipped left to right, and whoever asks deals with that by counting
 * {@code across} from the other side.
 */
public final class PortalFrame {
    /** What can be at a place in a would-be frame. */
    public enum Cell {
        CRYING_OBSIDIAN,
        OBSIDIAN,
        /** Nothing there. */
        OPEN,
        /** Anything else, a portal that is already lit included. */
        OTHER
    }

    public static final int WIDTH = 4;
    public static final int HEIGHT = 5;

    /** As jes confirmed (tg 21779), top row first: C must be crying obsidian, o obsidian or crying, . the opening. */
    public static final List<String> SHAPE = List.of(
            "CCCo",
            "C..o",
            "C..o",
            "C..C",
            "Cooo");

    /**
     * What is at a place in a would-be frame: across counts 0..3 from the frame's left side as
     * drawn, up counts 0..4 from the bottom row.
     */
    public interface Cells {
        Cell at(int across, int up);
    }

    private PortalFrame() {
    }

    /** The letter jes's drawing has at this place, or a space for anywhere outside the drawing. */
    private static char drawn(int across, int up) {
        if (across < 0 || across >= WIDTH || up < 0 || up >= HEIGHT) {
            return ' ';
        }
        // The drawing's first row is the top, and up counts from the bottom.
        return SHAPE.get(HEIGHT - 1 - up).charAt(across);
    }

    /** Whether this is one of the 14 places a frame block goes. */
    public static boolean isFrame(int across, int up) {
        char letter = drawn(across, up);
        return letter == 'C' || letter == 'o';
    }

    /** Whether this is one of the 8 places that must be crying obsidian. */
    public static boolean mustBeCrying(int across, int up) {
        return drawn(across, up) == 'C';
    }

    /** Whether this is one of the 6 places you walk through. */
    public static boolean isOpening(int across, int up) {
        return drawn(across, up) == '.';
    }

    /** The 14 places a frame block goes, each as {across, up}. */
    public static List<int[]> frameCells() {
        List<int[]> cells = new ArrayList<>();
        for (int up = 0; up < HEIGHT; up++) {
            for (int across = 0; across < WIDTH; across++) {
                if (isFrame(across, up)) {
                    cells.add(new int[] {across, up});
                }
            }
        }
        return cells;
    }

    /** The 6 places you walk through, each as {across, up}. */
    public static List<int[]> openingCells() {
        List<int[]> cells = new ArrayList<>();
        for (int up = 0; up < HEIGHT; up++) {
            for (int across = 0; across < WIDTH; across++) {
                if (isOpening(across, up)) {
                    cells.add(new int[] {across, up});
                }
            }
        }
        return cells;
    }

    /** True when every frame place holds what it must and every opening place is OPEN. */
    public static boolean matches(Cells cells) {
        return problem(cells) == null;
    }

    /** First problem found, in words a player or a test failure can read, or null when matches. */
    public static String problem(Cells cells) {
        for (int up = 0; up < HEIGHT; up++) {
            for (int across = 0; across < WIDTH; across++) {
                Cell found = cells.at(across, up);
                String where = "the place " + (across + 1) + " across and " + (up + 1) + " up";
                if (mustBeCrying(across, up)) {
                    if (found != Cell.CRYING_OBSIDIAN) {
                        return where + " must be crying obsidian, and it is " + name(found);
                    }
                } else if (isFrame(across, up)) {
                    if (found != Cell.CRYING_OBSIDIAN && found != Cell.OBSIDIAN) {
                        return where + " must be obsidian or crying obsidian, and it is " + name(found);
                    }
                } else if (found != Cell.OPEN) {
                    return where + " is in the opening and must be empty, and it is " + name(found);
                }
            }
        }
        return null;
    }

    private static String name(Cell cell) {
        if (cell == null) {
            return "unknown";
        }
        switch (cell) {
            case CRYING_OBSIDIAN:
                return "crying obsidian";
            case OBSIDIAN:
                return "plain obsidian";
            case OPEN:
                return "empty";
            default:
                return "something else";
        }
    }
}
