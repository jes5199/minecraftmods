package io.github.jes5199.luckyblockfight;

/**
 * The rule for the nether, which is a place to hide while hurt: only players with five hearts or
 * fewer may be there. The events that enforce it are in {@link GameEvents}.
 */
public final class SafeZone {
    /** Five hearts. One heart is 2 health. */
    public static final float MAX_HEALTH = 10.0F;

    private SafeZone() {
    }

    public static boolean mayEnter(float health) {
        return health <= MAX_HEALTH;
    }

    public static boolean mustLeave(float health) {
        return !mayEnter(health);
    }
}
