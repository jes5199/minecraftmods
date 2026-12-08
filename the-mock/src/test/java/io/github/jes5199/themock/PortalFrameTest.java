package io.github.jes5199.themock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.github.jes5199.themock.PortalFrame.Cell;

/** The portal frame's shape, as jes drew it and said "yes" to. */
class PortalFrameTest {
    /** A frame with plain obsidian everywhere jes allows it, and nothing in the opening. */
    private static Cell[][] cheapestFrame() {
        Cell[][] frame = new Cell[PortalFrame.WIDTH][PortalFrame.HEIGHT];
        for (int across = 0; across < PortalFrame.WIDTH; across++) {
            for (int up = 0; up < PortalFrame.HEIGHT; up++) {
                if (PortalFrame.mustBeCrying(across, up)) {
                    frame[across][up] = Cell.CRYING_OBSIDIAN;
                } else if (PortalFrame.isFrame(across, up)) {
                    frame[across][up] = Cell.OBSIDIAN;
                } else {
                    frame[across][up] = Cell.OPEN;
                }
            }
        }
        return frame;
    }

    private static PortalFrame.Cells of(Cell[][] frame) {
        return (across, up) -> frame[across][up];
    }

    @Test
    void theDrawingIsFourWideAndFiveTall() {
        assertEquals(4, PortalFrame.WIDTH);
        assertEquals(5, PortalFrame.HEIGHT);
        assertEquals(PortalFrame.HEIGHT, PortalFrame.SHAPE.size(), "The drawing has the wrong number of rows");
        for (String row : PortalFrame.SHAPE) {
            assertEquals(PortalFrame.WIDTH, row.length(), "The row " + row + " is the wrong width");
            assertTrue(row.matches("[Co.]+"), "The row " + row + " has a letter that means nothing");
        }
    }

    @Test
    void thereAreFourteenFrameBlocksEightOfThemCryingAndSixOpenings() {
        assertEquals(14, PortalFrame.frameCells().size(), "Frame places");
        assertEquals(6, PortalFrame.openingCells().size(), "Opening places");
        int crying = 0;
        for (int[] cell : PortalFrame.frameCells()) {
            assertTrue(PortalFrame.isFrame(cell[0], cell[1]), cell[0] + ", " + cell[1] + " is listed as frame but isn't");
            assertFalse(PortalFrame.isOpening(cell[0], cell[1]), cell[0] + ", " + cell[1] + " is both frame and opening");
            if (PortalFrame.mustBeCrying(cell[0], cell[1])) {
                crying++;
            }
        }
        assertEquals(8, crying, "Places that must be crying obsidian");
        for (int[] cell : PortalFrame.openingCells()) {
            assertTrue(PortalFrame.isOpening(cell[0], cell[1]), cell[0] + ", " + cell[1] + " is listed as opening but isn't");
            assertFalse(PortalFrame.mustBeCrying(cell[0], cell[1]), "An opening place must be crying obsidian");
        }
    }

    /** "the whole bottom row is allowed to be obsidian except the leftmost" */
    @Test
    void theBottomRowMayBeObsidianExceptTheLeftmost() {
        assertTrue(PortalFrame.mustBeCrying(0, 0), "The bottom left block may be plain obsidian");
        for (int across = 1; across < PortalFrame.WIDTH; across++) {
            assertTrue(PortalFrame.isFrame(across, 0), "The bottom row has a gap " + across + " across");
            assertFalse(PortalFrame.mustBeCrying(across, 0), "The bottom row must be crying obsidian " + across + " across");
        }
    }

    /** "the right wall can be all obsidian except the second from the bottom" */
    @Test
    void theRightWallMayBeObsidianExceptTheSecondFromTheBottom() {
        int right = PortalFrame.WIDTH - 1;
        for (int up = 0; up < PortalFrame.HEIGHT; up++) {
            assertTrue(PortalFrame.isFrame(right, up), "The right wall has a gap " + up + " up");
            assertEquals(up == 1, PortalFrame.mustBeCrying(right, up), "Whether the right wall must be crying obsidian " + up + " up");
        }
    }

    @Test
    void theRestOfTheFrameMustBeCryingObsidian() {
        for (int up = 0; up < PortalFrame.HEIGHT; up++) {
            assertTrue(PortalFrame.mustBeCrying(0, up), "The left wall may be plain obsidian " + up + " up");
        }
        for (int across = 0; across < PortalFrame.WIDTH - 1; across++) {
            assertTrue(PortalFrame.mustBeCrying(across, PortalFrame.HEIGHT - 1), "The top row may be plain obsidian " + across + " across");
        }
    }

    @Test
    void theOpeningIsTwoWideAndThreeTall() {
        for (int across = 0; across < PortalFrame.WIDTH; across++) {
            for (int up = 0; up < PortalFrame.HEIGHT; up++) {
                boolean inside = across >= 1 && across <= 2 && up >= 1 && up <= 3;
                assertEquals(inside, PortalFrame.isOpening(across, up), "Whether " + across + ", " + up + " is in the opening");
            }
        }
    }

    @Test
    void nothingOutsideTheDrawingIsPartOfTheFrame() {
        for (int[] outside : new int[][] {{-1, 0}, {4, 0}, {0, -1}, {0, 5}, {4, 5}}) {
            assertFalse(PortalFrame.isFrame(outside[0], outside[1]), outside[0] + ", " + outside[1] + " is frame");
            assertFalse(PortalFrame.mustBeCrying(outside[0], outside[1]), outside[0] + ", " + outside[1] + " must be crying");
            assertFalse(PortalFrame.isOpening(outside[0], outside[1]), outside[0] + ", " + outside[1] + " is opening");
        }
    }

    @Test
    void theCheapestFrameIsAPortal() {
        assertNull(PortalFrame.problem(of(cheapestFrame())), "The frame with obsidian wherever jes allows it has a problem");
        assertTrue(PortalFrame.matches(of(cheapestFrame())), "The frame with obsidian wherever jes allows it isn't a portal");
    }

    @Test
    void aFrameAllOfCryingObsidianIsAPortal() {
        Cell[][] frame = cheapestFrame();
        for (int[] cell : PortalFrame.frameCells()) {
            frame[cell[0]][cell[1]] = Cell.CRYING_OBSIDIAN;
        }
        assertTrue(PortalFrame.matches(of(frame)), "A frame all of crying obsidian isn't a portal: " + PortalFrame.problem(of(frame)));
    }

    /** "dots can be normal obsidian but the 0s must be crying obsidian" */
    @Test
    void plainObsidianWhereCryingIsNeededIsNotAPortal() {
        int tried = 0;
        for (int[] cell : PortalFrame.frameCells()) {
            if (!PortalFrame.mustBeCrying(cell[0], cell[1])) {
                continue;
            }
            tried++;
            Cell[][] frame = cheapestFrame();
            frame[cell[0]][cell[1]] = Cell.OBSIDIAN;
            String problem = PortalFrame.problem(of(frame));
            assertFalse(PortalFrame.matches(of(frame)), "Plain obsidian at " + cell[0] + ", " + cell[1] + " still made a portal");
            assertNotNull(problem, "Plain obsidian at " + cell[0] + ", " + cell[1] + " has no problem to report");
            String where = "the place " + (cell[0] + 1) + " across and " + (cell[1] + 1) + " up";
            assertTrue(problem.contains(where) && problem.contains("must be crying obsidian") && problem.contains("plain obsidian"),
                    "The problem with plain obsidian at " + cell[0] + ", " + cell[1] + " reads: " + problem);
        }
        assertEquals(8, tried, "Places tried");
    }

    @Test
    void aMissingFrameBlockIsNotAPortal() {
        for (int[] cell : PortalFrame.frameCells()) {
            for (Cell wrong : new Cell[] {Cell.OPEN, Cell.OTHER}) {
                Cell[][] frame = cheapestFrame();
                frame[cell[0]][cell[1]] = wrong;
                assertFalse(PortalFrame.matches(of(frame)), wrong + " at " + cell[0] + ", " + cell[1] + " still made a portal");
                assertNotNull(PortalFrame.problem(of(frame)), wrong + " at " + cell[0] + ", " + cell[1] + " has no problem to report");
            }
        }
    }

    @Test
    void aBlockedOpeningIsNotAPortal() {
        for (int[] cell : PortalFrame.openingCells()) {
            for (Cell wrong : new Cell[] {Cell.OTHER, Cell.OBSIDIAN, Cell.CRYING_OBSIDIAN}) {
                Cell[][] frame = cheapestFrame();
                frame[cell[0]][cell[1]] = wrong;
                String problem = PortalFrame.problem(of(frame));
                assertFalse(PortalFrame.matches(of(frame)), wrong + " in the opening at " + cell[0] + ", " + cell[1] + " still made a portal");
                assertNotNull(problem, wrong + " in the opening has no problem to report");
                assertTrue(problem.contains("opening"), "The problem with a blocked opening reads: " + problem);
            }
        }
    }

    /**
     * The shape isn't the same both ways round, so a frame seen from behind has to be read from
     * the other side. Read from the wrong side, the cheapest frame is not a portal.
     */
    @Test
    void theCheapestFrameSeenFromBehindIsNotAPortalUntilItIsFlipped() {
        Cell[][] frame = cheapestFrame();
        PortalFrame.Cells fromBehind = (across, up) -> frame[PortalFrame.WIDTH - 1 - across][up];
        assertFalse(PortalFrame.matches(fromBehind), "The frame reads the same from both sides");
        PortalFrame.Cells flippedBack = (across, up) -> fromBehind.at(PortalFrame.WIDTH - 1 - across, up);
        assertTrue(PortalFrame.matches(flippedBack), "Flipping the frame twice didn't give the frame back");
    }
}
