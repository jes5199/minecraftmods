package io.github.jes5199.scarierskies;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

/** The whole carve, packed cells in and out, on made-up maps. */
class SkyCarverTest {
    static int[] picture(int w, int h, int[]... rects) {
        int[] px = new int[w * h];
        for (int[] r : rects) {
            for (int v = r[1]; v < r[1] + r[3]; v++) {
                for (int u = r[0]; u < r[0] + r[2]; u++) {
                    px[Math.floorMod(v, h) * w + Math.floorMod(u, w)] = 0xFFFFFFFF;
                }
            }
        }
        return px;
    }

    static final CloudFaces.Face EYES = CloudFacesTest.plainFace("eyes");

    @Test
    void aMapWithNoBlobBigEnoughComesBackUnchanged() {
        int[] px = picture(32, 32, new int[] {1, 1, 5, 5}, new int[] {12, 3, 5, 20}, new int[] {20, 25, 12, 4});
        long[] cells = CellPacking.fromArgb(px, 32, 32);
        long[] copy = cells.clone();
        SkyCarver.Carved carved = SkyCarver.carve(cells, 32, 32, List.of(EYES));
        assertEquals(0, carved.placements().size());
        assertArrayEquals(copy, carved.cells());
        assertSame(cells, carved.cells(), "nothing to do: the game's own array is handed back");
    }

    @Test
    void theCarvedCellsAreWhatTheGameWouldReadFromTheCarvedPicture() {
        int[] px = picture(32, 32, new int[] {2, 2, 9, 9}, new int[] {28, 20, 7, 7});
        SkyCarver.Carved carved = SkyCarver.carve(CellPacking.fromArgb(px, 32, 32), 32, 32, List.of(EYES));
        assertEquals(2, carved.placements().size());
        // Clear the eye pixels in the picture by hand: eyes at face (2,3) and (5,3).
        int[] cut = px.clone();
        for (CloudFaces.Placement p : carved.placements()) {
            int k = p.square().size();
            int[] crop = CloudFaces.crop(EYES.argb(), k);
            for (int fy = 0; fy < k; fy++) {
                for (int fx = 0; fx < k; fx++) {
                    if (crop[fy * k + fx] != 0xFFFFFFFF) {
                        cut[CloudFaces.cellOf(p.square(), fx, fy, 32, 32)] = 0;
                    }
                }
            }
        }
        assertEquals(4, Arrays.stream(px).filter(c -> c != 0).count() - Arrays.stream(cut).filter(c -> c != 0).count(),
                "two eyes in the 8x8 face, two in the 6x6 (rows 2-7 keep row 3)");
        assertArrayEquals(CellPacking.fromArgb(cut, 32, 32), carved.cells());
    }

    /** A face whose square crosses both seams: its eyes are cut where the map wraps, and the cells beside them open their sides to them across the seam. */
    @Test
    void aFaceAcrossTheCornerIsCutAndPackedAcrossBothSeams() {
        // On a 20x20 map, an 8x8 blob covering u 15..19,0..2 and v 18,19,0..5: the square is (15, 18).
        int[] px = picture(20, 20, new int[] {15, 18, 8, 8});
        SkyCarver.Carved carved = SkyCarver.carve(CellPacking.fromArgb(px, 20, 20), 20, 20, List.of(EYES));
        assertEquals(1, carved.placements().size());
        assertEquals(new CloudFaces.Square(15, 18, 8), carved.placements().get(0).square());
        // Face row 3 lies on v = 18 + 7 - 3, wrapped: 2. Its eyes, at face columns 2 and 5, are u 17 and 20, wrapped: 0.
        int[] cut = px.clone();
        cut[2 * 20 + 17] = 0;
        cut[2 * 20 + 0] = 0;
        assertArrayEquals(CellPacking.fromArgb(cut, 20, 20), carved.cells(), "the cells the game would read from the picture cut by hand");
        long[] c = carved.cells();
        assertEquals(0, c[2 * 20 + 0], "the eye past the east-west seam is gone");
        assertEquals(CellPacking.EAST, c[2 * 20 + 19] & CellPacking.FLAGS, "(19,2): its east wraps to the eye at (0,2)");
        assertEquals(CellPacking.SOUTH, c[1 * 20 + 0] & CellPacking.FLAGS, "(0,1): its south is the eye at (0,2)");
        assertEquals(CellPacking.NORTH, c[3 * 20 + 0] & CellPacking.FLAGS, "(0,3): its north is the eye at (0,2)");
        assertEquals(CellPacking.EAST, c[2 * 20 + 16] & CellPacking.FLAGS, "(16,2): its east is the eye at (17,2)");
        assertEquals(0, c[19 * 20 + 0] & CellPacking.FLAGS, "(0,19): inside the blob across both seams, all sides closed");
    }

    @Test
    void theCellsLeftStandingKeepTheirColours() {
        // A 10x10 blob, every pixel its own opaque colour: after the carve, each cell still standing
        // holds the colour it had, and only the eyes are gone.
        int[] px = picture(20, 20, new int[] {3, 4, 10, 10});
        for (int i = 0; i < px.length; i++) {
            if (px[i] != 0) {
                px[i] = 0xFF000000 | (i * 0x01F3A7 & 0xFFFFFF);
            }
        }
        long[] before = CellPacking.fromArgb(px, 20, 20);
        SkyCarver.Carved carved = SkyCarver.carve(before, 20, 20, List.of(EYES));
        assertEquals(1, carved.placements().size());
        int gone = 0;
        for (int i = 0; i < px.length; i++) {
            if (carved.cells()[i] != 0L) {
                assertEquals(px[i], CellPacking.argb(carved.cells()[i]), "the colour of cell " + i);
            } else if (px[i] != 0) {
                gone++;
            }
        }
        assertEquals(2, gone, "only the two eyes are cut");
    }
}
