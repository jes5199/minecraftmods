package io.github.jes5199.scarierskies;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

/** CellPacking on made-up maps. */
class CellPackingTest {
    static final long N = CellPacking.NORTH;
    static final long E = CellPacking.EAST;
    static final long S = CellPacking.SOUTH;
    static final long W = CellPacking.WEST;

    @Test
    void aCellPacksItsColourAndFlagsAsTheGameDoes() {
        int argb = 0xF0FFFFFF; // opaque white: a negative int, as most cloud pixels are
        assertEquals(((long) argb << 4) | 8 | 2, CellPacking.pack(argb, true, false, true, false));
        assertEquals(argb, CellPacking.argb(CellPacking.pack(argb, true, true, true, true)));
        assertEquals(0x12345678, CellPacking.argb(CellPacking.pack(0x12345678, false, true, false, true)));
    }

    @Test
    void faintPixelsAreNoCloud() {
        assertTrue(CellPacking.isCloud(0x0AFFFFFF));
        assertTrue(!CellPacking.isCloud(0x09FFFFFF));
        long[] cells = CellPacking.fromArgb(new int[] {0x09FFFFFF, 0xFFFFFFFF, 0, 0}, 2, 2);
        assertEquals(0L, cells[0]);
        assertTrue(cells[1] != 0L);
    }

    @Test
    void aLoneCellHasAllFourSidesOpenAndNeighboursWrap() {
        // 4x4: a lone cell at (1,1); a pair at (3,3) and (0,3), joined across the east-west seam;
        // and a pair at (2,0) and (2,3), joined across the north-south seam.
        int[] px = new int[16];
        px[1 * 4 + 1] = 0xFFFFFFFF;
        px[3 * 4 + 3] = 0xFFFFFFFF;
        px[3 * 4 + 0] = 0xFFFFFFFF;
        px[0 * 4 + 2] = 0xFFFFFFFF;
        px[3 * 4 + 2] = 0xFFFFFFFF;
        long[] cells = CellPacking.fromArgb(px, 4, 4);
        assertEquals(N | E | S | W, cells[1 * 4 + 1] & CellPacking.FLAGS);
        assertEquals(N | S, cells[3 * 4 + 3] & CellPacking.FLAGS, "(3,3): west is (2,3), east wraps to (0,3)");
        assertEquals(N | E | S, cells[3 * 4 + 0] & CellPacking.FLAGS, "(0,3): west wraps to (3,3)");
        assertEquals(E | S | W, cells[0 * 4 + 2] & CellPacking.FLAGS, "(2,0): north wraps to (2,3)");
        assertEquals(N | E | S | W, cells[1 * 4 + 1] & CellPacking.FLAGS);
    }

    @Test
    void cellsAroundACarvedHoleOpenTheirSidesToIt() {
        // 5x5 all cloud, each cell a different colour; carve (2,2).
        int[] px = new int[25];
        for (int i = 0; i < 25; i++) {
            px[i] = 0xFF000000 | (i * 0x0A0B0C);
        }
        long[] before = CellPacking.fromArgb(px, 5, 5);
        for (long c : before) {
            assertEquals(0L, c & CellPacking.FLAGS, "a full map has no open sides");
        }
        boolean[] keep = new boolean[25];
        Arrays.fill(keep, true);
        keep[2 * 5 + 2] = false;
        long[] after = CellPacking.repack(before, 5, 5, keep);
        assertEquals(0L, after[2 * 5 + 2], "the carved cell is empty");
        assertEquals(S, after[1 * 5 + 2] & CellPacking.FLAGS, "north of the hole: its south side opens");
        assertEquals(N, after[3 * 5 + 2] & CellPacking.FLAGS, "south of the hole: its north side opens");
        assertEquals(E, after[2 * 5 + 1] & CellPacking.FLAGS, "west of the hole: its east side opens");
        assertEquals(W, after[2 * 5 + 3] & CellPacking.FLAGS, "east of the hole: its west side opens");
        for (int i = 0; i < 25; i++) {
            if (i != 12) {
                assertEquals(px[i], CellPacking.argb(after[i]), "colour kept at " + i);
            }
            if (i != 12 && i != 7 && i != 17 && i != 11 && i != 13) {
                assertEquals(before[i], after[i], "untouched at " + i);
            }
        }
    }

    @Test
    void aCarvedMapPacksAsTheGameWouldPackTheCarvedPicture() {
        // Round trip: carving the packed cells must give exactly what the game would read from a
        // picture with those pixels made clear.
        int w = 16;
        int h = 16;
        int[] px = new int[w * h];
        java.util.Random rng = new java.util.Random(26_3);
        for (int i = 0; i < px.length; i++) {
            px[i] = rng.nextInt(3) == 0 ? 0 : (0xFF << 24) | rng.nextInt(0x1000000);
        }
        boolean[] keep = new boolean[w * h];
        int[] carvedPicture = px.clone();
        for (int i = 0; i < px.length; i++) {
            keep[i] = rng.nextInt(4) != 0;
            if (!keep[i]) {
                carvedPicture[i] = 0;
            }
        }
        assertArrayEquals(CellPacking.fromArgb(carvedPicture, w, h), CellPacking.repack(CellPacking.fromArgb(px, w, h), w, h, keep));
    }

    @Test
    void eastAndWestWrapByTheHeightAsInTheGame() {
        // A 3-wide, 2-tall map, all cloud. The game wraps columns by the height (2): the east
        // neighbour of column 1 is column 0, which is cloud, and of column 2 is column 1.
        int[] px = new int[6];
        Arrays.fill(px, 0xFFFFFFFF);
        long[] cells = CellPacking.fromArgb(px, 3, 2);
        for (long c : cells) {
            assertEquals(0L, c & CellPacking.FLAGS);
        }
        // Clear column 0: column 1's east neighbour (wrapped by 2 to column 0) is now empty, and
        // column 2's west neighbour is column 1, still cloud.
        boolean[] keep = {false, true, true, false, true, true};
        long[] after = CellPacking.repack(cells, 3, 2, keep);
        assertEquals(E | W, after[1] & CellPacking.FLAGS, "column 1: west is column 0, east wraps to column 0");
        assertEquals(0L, after[2] & CellPacking.FLAGS, "column 2: east is column 3 mod 2 = 1, west is 1");
    }

    @Test
    void onAMapTallerThanWideAColumnWrappedOffTheMapIsEmpty() {
        // A 2-wide, 3-tall map, all cloud. Wrapping by the height (3), column 1's east neighbour is
        // column 2 and column 0's west neighbour is column 2 too: off the map, so counted as empty
        // (the game would fail to read such a picture). North and south wrap by the height as usual.
        int[] px = new int[6];
        Arrays.fill(px, 0xFFFFFFFF);
        long[] cells = CellPacking.fromArgb(px, 2, 3);
        for (int v = 0; v < 3; v++) {
            assertEquals(W, cells[v * 2 + 0] & CellPacking.FLAGS, "(0," + v + "): west wraps to column 2, off the map; east is column 1");
            assertEquals(E, cells[v * 2 + 1] & CellPacking.FLAGS, "(1," + v + "): east is column 2, off the map; west is column 0");
        }
        // Carve (1,1): its row neighbour (0,1) opens its east side, and (1,0), (1,2) open towards it.
        boolean[] keep = {true, true, true, false, true, true};
        long[] after = CellPacking.repack(cells, 2, 3, keep);
        assertEquals(0L, after[1 * 2 + 1]);
        assertEquals(E | W, after[1 * 2 + 0] & CellPacking.FLAGS, "(0,1): east is the carved cell");
        assertEquals(E | S, after[0 * 2 + 1] & CellPacking.FLAGS, "(1,0): south is the carved cell");
        assertEquals(N | E, after[2 * 2 + 1] & CellPacking.FLAGS, "(1,2): north is the carved cell");
    }
}
