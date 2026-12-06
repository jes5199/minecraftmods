package io.github.jes5199.luckyblockfight;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.EnumMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

class RewardTableTest {
    private static Map<RewardTable.Kind, Integer> shares(int boostedCount) {
        Map<RewardTable.Kind, Integer> counts = new EnumMap<>(RewardTable.Kind.class);
        for (RewardTable.Kind kind : RewardTable.Kind.values()) {
            counts.put(kind, 0);
        }
        for (int roll = 0; roll < 100; roll++) {
            counts.merge(RewardTable.kind(roll, boostedCount), 1, Integer::sum);
        }
        return counts;
    }

    @Test
    void fourBoostedItemsComeOutOfTheBuildingBlockShare() {
        Map<RewardTable.Kind, Integer> shares = shares(4);
        assertEquals(45, shares.get(RewardTable.Kind.GEAR).intValue());
        assertEquals(4, shares.get(RewardTable.Kind.BOOSTED).intValue());
        assertEquals(26, shares.get(RewardTable.Kind.BUILDING_BLOCKS).intValue());
        assertEquals(25, shares.get(RewardTable.Kind.LUCKY_BLOCKS).intValue());
    }

    @Test
    void eachBoostedItemGetsOneRollInAHundred() {
        int[] hits = new int[4];
        for (int roll = 0; roll < 100; roll++) {
            int index = RewardTable.boostedIndex(roll, 4);
            assertEquals(index >= 0, RewardTable.kind(roll, 4) == RewardTable.Kind.BOOSTED);
            if (index >= 0) {
                hits[index]++;
            }
        }
        for (int hit : hits) {
            assertEquals(1, hit);
        }
    }

    @Test
    void anEmptyTagLeavesTheOldOdds() {
        Map<RewardTable.Kind, Integer> shares = shares(0);
        assertEquals(45, shares.get(RewardTable.Kind.GEAR).intValue());
        assertEquals(0, shares.get(RewardTable.Kind.BOOSTED).intValue());
        assertEquals(30, shares.get(RewardTable.Kind.BUILDING_BLOCKS).intValue());
        assertEquals(25, shares.get(RewardTable.Kind.LUCKY_BLOCKS).intValue());
    }

    @Test
    void boostedItemsNeverTakeMoreThanTheBuildingBlockShare() {
        Map<RewardTable.Kind, Integer> shares = shares(250);
        assertEquals(45, shares.get(RewardTable.Kind.GEAR).intValue());
        assertEquals(30, shares.get(RewardTable.Kind.BOOSTED).intValue());
        assertEquals(0, shares.get(RewardTable.Kind.BUILDING_BLOCKS).intValue());
        assertEquals(25, shares.get(RewardTable.Kind.LUCKY_BLOCKS).intValue());
        for (int roll = 0; roll < 100; roll++) {
            int index = RewardTable.boostedIndex(roll, 250);
            assertEquals(roll >= 45 && roll < 75 ? roll - 45 : -1, index);
        }
    }

    @Test
    void groupBoundaries() {
        assertEquals(RewardTable.Kind.GEAR, RewardTable.kind(44, 4));
        assertEquals(RewardTable.Kind.BOOSTED, RewardTable.kind(45, 4));
        assertEquals(RewardTable.Kind.BOOSTED, RewardTable.kind(48, 4));
        assertEquals(RewardTable.Kind.BUILDING_BLOCKS, RewardTable.kind(49, 4));
        assertEquals(RewardTable.Kind.BUILDING_BLOCKS, RewardTable.kind(74, 4));
        assertEquals(RewardTable.Kind.LUCKY_BLOCKS, RewardTable.kind(75, 4));
        assertEquals(-1, RewardTable.boostedIndex(-1, 4));
    }
}
