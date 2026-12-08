package io.github.jes5199.themock;

import java.util.ArrayList;
import java.util.List;

/**
 * The shape of the End portal once this mod is installed, as jes drew it (21761) and explained it
 * (21832, 21833): the stronghold's ring of 12 frames that hold Eyes of Ender, with a purple frame
 * that holds an eye of mocker at each of the 4 corners. Nothing here touches the game.
 */
public final class EndPortalRing {
    /** jes's drawing, seen from above. {@code o} is an eye of ender, {@code *} an eye of mocker, a space the portal itself. */
    public static final List<String> DRAWING = List.of(
            "*ooo*",
            "o   o",
            "o   o",
            "o   o",
            "*ooo*");

    /**
     * The same ring in the letters the game's own pattern uses. {@code v > ^ <} are the game's
     * frames with an eye in, facing the middle. {@code c} is a purple frame with an eye in.
     * {@code ?} is anything.
     */
    public static final String[] PATTERN = {"cvvvc", ">???<", ">???<", ">???<", "c^^^c"};
    public static final char CORNER = 'c';

    /** How high in the stronghold's portal room the frames stand, counted from the room's floor. */
    public static final int HEIGHT_IN_ROOM = 3;
    /** Where the game puts its 12 frames in the portal room, as {across, along}. */
    public static final int[][] SIDES_IN_ROOM = {
            {4, 8}, {5, 8}, {6, 8}, {4, 12}, {5, 12}, {6, 12}, {3, 9}, {3, 10}, {3, 11}, {7, 9}, {7, 10}, {7, 11}};
    /** Where this mod adds its 4 purple frames: the corners the game leaves empty. */
    public static final int[][] CORNERS_IN_ROOM = {{3, 8}, {7, 8}, {3, 12}, {7, 12}};

    public static final int EYES_OF_ENDER = 12;
    public static final int EYES_OF_MOCKER = 4;

    private EndPortalRing() {
    }

    /** The places in the drawing marked with one letter, as {across, down}. */
    public static List<int[]> marked(char mark) {
        List<int[]> places = new ArrayList<>();
        for (int down = 0; down < DRAWING.size(); down++) {
            for (int across = 0; across < DRAWING.get(down).length(); across++) {
                if (DRAWING.get(down).charAt(across) == mark) {
                    places.add(new int[] {across, down});
                }
            }
        }
        return places;
    }
}
