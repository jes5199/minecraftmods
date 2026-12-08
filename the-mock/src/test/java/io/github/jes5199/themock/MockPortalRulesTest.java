package io.github.jes5199.themock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Where a portal to the Mock works and where it leads. */
class MockPortalRulesTest {
    /** "since the Sift doesn't exist yet, we should be able to get to the Mock from the overworld" */
    @Test
    void thePortalWorksInTheOverworldUntilTheSiftExists() {
        assertEquals("minecraft:overworld", MockPortalRules.PORTAL_WORKS_IN);
        assertTrue(MockPortalRules.canLightIn("minecraft:overworld"), "A frame can't be lit in the Overworld");
    }

    @Test
    void aFrameCanBeLitInTheMockToGetHome() {
        assertEquals("themock:the_mock", MockPortalRules.THE_MOCK);
        assertTrue(MockPortalRules.canLightIn(MockPortalRules.THE_MOCK), "A frame can't be lit in the Mock");
    }

    /** "Mocker portal should only work in" one place, and the way back. */
    @Test
    void aFrameCannotBeLitAnywhereElse() {
        for (String elsewhere : new String[] {"minecraft:the_nether", "minecraft:the_end", "themock:somewhere", "", "overworld"}) {
            assertFalse(MockPortalRules.canLightIn(elsewhere), "A frame can be lit in " + elsewhere);
            assertNull(MockPortalRules.otherSide(elsewhere), "A portal in " + elsewhere + " leads somewhere");
        }
        assertFalse(MockPortalRules.canLightIn(null), "A frame can be lit nowhere at all");
        assertNull(MockPortalRules.otherSide(null), "A portal nowhere at all leads somewhere");
    }

    @Test
    void thePortalLeadsToTheMockAndBack() {
        assertEquals(MockPortalRules.THE_MOCK, MockPortalRules.otherSide(MockPortalRules.PORTAL_WORKS_IN));
        assertEquals(MockPortalRules.PORTAL_WORKS_IN, MockPortalRules.otherSide(MockPortalRules.THE_MOCK));
        for (String start : new String[] {MockPortalRules.PORTAL_WORKS_IN, MockPortalRules.THE_MOCK}) {
            assertEquals(start, MockPortalRules.otherSide(MockPortalRules.otherSide(start)), "There and back from " + start);
        }
    }
}
