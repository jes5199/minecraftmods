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
}
