package io.github.jes5199.themock;

/**
 * Where a portal to the Mock works and where it leads, kept apart from the game's classes so that
 * unit tests can read it. Dimensions are named the way the game names them, like
 * "minecraft:overworld".
 */
public final class MockPortalRules {
    /**
     * The one line to change when the Sift exists. jes: "you have to be in the Sift to make a
     * portal to the Mock", and "Mocker portal should only work in the Sift". The Sift isn't in
     * the game yet, so until then: "we should be able to get to the Mock from the overworld".
     */
    public static final String PORTAL_WORKS_IN = "minecraft:overworld";

    public static final String THE_MOCK = "themock:the_mock";

    private MockPortalRules() {
    }

    /** A frame can be lit in {@link #PORTAL_WORKS_IN}, and in the Mock itself so there is a way home. */
    public static boolean canLightIn(String dimension) {
        return otherSide(dimension) != null;
    }

    /** Where a portal in this dimension leads: there and back between the two, and null anywhere else. */
    public static String otherSide(String dimension) {
        if (PORTAL_WORKS_IN.equals(dimension)) {
            return THE_MOCK;
        }
        if (THE_MOCK.equals(dimension)) {
            return PORTAL_WORKS_IN;
        }
        return null;
    }

    /**
     * "we want it tile better so it looks like one big pattern" (jes, 22092). The lit surface is
     * one picture this many blocks across and down, the size of the opening, and each portal
     * block shows one piece of it.
     */
    public static final int PATTERN_ACROSS = 2;
    public static final int PATTERN_DOWN = 3;

    /** Which column of the pattern a block shows, from where it is along the portal. */
    public static int patternColumn(int along) {
        return Math.floorMod(along, PATTERN_ACROSS);
    }

    /**
     * Which row of the pattern a block of a portal lying flat shows, from where it is along the
     * opening's long side. The pictures on a flat block run the way the count does, so the next
     * block along shows the next row.
     */
    public static int patternRowFlat(int along) {
        return Math.floorMod(along, PATTERN_DOWN);
    }

    /** Which row of the pattern a block shows. Row 0 is the top, so a higher block has a lower row. */
    public static int patternRow(int height) {
        return Math.floorMod(-height, PATTERN_DOWN);
    }
}
