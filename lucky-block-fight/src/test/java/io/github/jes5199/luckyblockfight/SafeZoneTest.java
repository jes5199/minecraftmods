package io.github.jes5199.luckyblockfight;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SafeZoneTest {
    @Test
    void fiveHeartsOrFewerMayEnter() {
        assertTrue(SafeZone.mayEnter(10.0F));
        assertTrue(SafeZone.mayEnter(9.5F));
        assertTrue(SafeZone.mayEnter(1.0F));
    }

    @Test
    void moreThanFiveHeartsMayNotEnter() {
        assertFalse(SafeZone.mayEnter(10.5F));
        assertFalse(SafeZone.mayEnter(11.0F));
        assertFalse(SafeZone.mayEnter(20.0F));
    }

    @Test
    void healingPastFiveHeartsMeansLeaving() {
        assertFalse(SafeZone.mustLeave(10.0F));
        assertTrue(SafeZone.mustLeave(10.5F));
        assertTrue(SafeZone.mustLeave(20.0F));
    }
}
