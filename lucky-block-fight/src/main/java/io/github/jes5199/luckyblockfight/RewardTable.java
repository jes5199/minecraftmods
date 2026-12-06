package io.github.jes5199.luckyblockfight;

/**
 * The odds behind {@link Rewards}, as plain arithmetic so they can be tested without a running game.
 *
 * <p>A roll of 0 to 99 picks a group: 45% gear, 30% building blocks, 25% lucky blocks. Every
 * boosted item takes {@value #BOOST_PERCENT_EACH}% of its own out of the building blocks' share,
 * so four boosted items leave 26% for the other building blocks.
 */
public final class RewardTable {
    public enum Kind { GEAR, BOOSTED, BUILDING_BLOCKS, LUCKY_BLOCKS }

    /** Every item in the boosted_rewards tag gets this many rolls in 100. */
    public static final int BOOST_PERCENT_EACH = 1;
    public static final int GEAR_PERCENT = 45;
    public static final int BUILDING_BLOCKS_PERCENT = 30;

    private RewardTable() {
    }

    /**
     * Which group a roll of 0 to 99 gives.
     *
     * @param boostedCount how many items are boosted
     */
    public static Kind kind(int roll, int boostedCount) {
        if (roll < GEAR_PERCENT) {
            return Kind.GEAR;
        }
        if (boostedIndex(roll, boostedCount) >= 0) {
            return Kind.BOOSTED;
        }
        return roll < GEAR_PERCENT + BUILDING_BLOCKS_PERCENT ? Kind.BUILDING_BLOCKS : Kind.LUCKY_BLOCKS;
    }

    /**
     * Which boosted item a roll of 0 to 99 gives, or -1 for none. Boosted items never take more
     * than the building blocks' share, so with too many of them the last ones get no boost.
     */
    public static int boostedIndex(int roll, int boostedCount) {
        int index = Math.floorDiv(roll - GEAR_PERCENT, BOOST_PERCENT_EACH);
        int boosted = Math.min(Math.max(boostedCount, 0), BUILDING_BLOCKS_PERCENT / BOOST_PERCENT_EACH);
        return index >= 0 && index < boosted ? index : -1;
    }
}
