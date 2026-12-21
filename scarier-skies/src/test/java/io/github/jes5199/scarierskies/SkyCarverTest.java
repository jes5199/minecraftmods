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
}
