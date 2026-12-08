package io.github.jes5199.themock;

/**
 * The numbers behind a Mockerman, kept apart from the game's classes so that unit tests can read
 * them. The rules themselves are jes's, and THE-MOCK.md quotes them.
 */
public final class MockermanRules {
    /** "move twice as fast as an Enderman" */
    public static final int SPEED_FACTOR = 2;
    /** An Enderman's walking speed. A game test checks this against a real Enderman. */
    public static final double ENDERMAN_CALM_SPEED = 0.3F;
    /** What the game adds to an Enderman's speed while it is chasing something. */
    public static final double ENDERMAN_CHASE_BONUS = 0.15F;
    /** "there's a one in ten chance that a Mockerman gives you" a Mocker pearl. */
    public static final double PEARL_CHANCE = 0.1;

    private MockermanRules() {
    }

    /** How fast a Mockerman walks when nothing has its attention. */
    public static double calmSpeed() {
        return SPEED_FACTOR * ENDERMAN_CALM_SPEED;
    }

    /**
     * A Mockerman is an Enderman underneath, so the game already adds one chase bonus. This is
     * the rest of what it takes to make the chase twice as fast too.
     */
    public static double extraChaseBonus() {
        return (SPEED_FACTOR - 1) * ENDERMAN_CHASE_BONUS;
    }

    /** How fast a Mockerman runs at whatever it is chasing. */
    public static double chaseSpeed() {
        return calmSpeed() + ENDERMAN_CHASE_BONUS + extraChaseBonus();
    }
}
