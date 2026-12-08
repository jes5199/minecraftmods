package io.github.jes5199.themock;

/**
 * jes's rules for the Mocker Dragon, and the choices made where he hasn't said. Nothing here
 * touches the game, so these can be tested without it.
 */
public final class MockerDragonRules {
    /** "if you beat the Mocker Dragon you get two pearls". */
    public static final int PEARLS = 2;
    /** "or a 10% chance to get three". */
    public static final double THIRD_PEARL_CHANCE = 0.1;

    /** The dragon lives over the middle of the Mock. Not from jes: his question 22 is still open. */
    public static final int MIDDLE_X = 0;
    public static final int MIDDLE_Z = 0;
    /** How high over the ground in the middle the dragon appears. */
    public static final int HEIGHT_OVER_GROUND = 40;
    /** If the middle of the Mock has no land, a round floor this many blocks across is built there, at this height. */
    public static final int FLOOR_RADIUS = 8;
    public static final int FLOOR_Y = 96;
    /** A Mocker pearl used on Mock Stone this close to the middle calls the dragon back. */
    public static final int SUMMON_RADIUS = 8;

    /** Where the fight with the Mock's own dragon has got to. */
    public enum Stage {
        /** No dragon yet. One appears as soon as someone is near the middle. */
        WAITING,
        /** The dragon is alive. */
        FIGHTING,
        /** The dragon has been beaten. None appears until it is called back. */
        BEATEN
    }

    private MockerDragonRules() {
    }

    /** How many pearls a beaten dragon drops. The roll is a random number from 0 up to, not including, 1. */
    public static int pearls(double roll) {
        return roll < THIRD_PEARL_CHANCE ? PEARLS + 1 : PEARLS;
    }

    /** Only one dragon: a new one appears only while the Mock is waiting for one. */
    public static boolean shouldAppear(Stage stage) {
        return stage == Stage.WAITING;
    }

    /** A beaten dragon can be called back. A living one can't be doubled. */
    public static boolean canBeCalledBack(Stage stage) {
        return stage == Stage.BEATEN;
    }

    public static boolean nearMiddle(int x, int z) {
        long dx = x - MIDDLE_X;
        long dz = z - MIDDLE_Z;
        return dx * dx + dz * dz <= (long) SUMMON_RADIUS * SUMMON_RADIUS;
    }
}
