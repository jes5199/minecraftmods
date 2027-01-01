package io.github.jes5199.scarierskies;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** CloudFaces on made-up maps and faces. */
class CloudFacesTest {
    static final int WHITE = 0xFFFFFFFF;
    static final int BLACK = 0xFF000000;
    static final int PURPLE = 0xFFE079FA;

    /** A width x height map with the given rectangles filled: {u, v, w, h}, wrapping. */
    static boolean[] map(int width, int height, int[]... rects) {
        boolean[] cells = new boolean[width * height];
        for (int[] r : rects) {
            for (int dv = 0; dv < r[3]; dv++) {
                for (int du = 0; du < r[2]; du++) {
                    cells[Math.floorMod(r[1] + dv, height) * width + Math.floorMod(r[0] + du, width)] = true;
                }
            }
        }
        return cells;
    }

    /** An 8x8 face of {@code ground}, with the listed pixels {x, y} set to {@code feature}. */
    static int[] face(int ground, int feature, int[]... pixels) {
        int[] f = new int[64];
        java.util.Arrays.fill(f, ground);
        for (int[] p : pixels) {
            f[p[1] * 8 + p[0]] = feature;
        }
        return f;
    }

    static CloudFaces.Face plainFace(String name) {
        return new CloudFaces.Face(name, face(WHITE, BLACK, new int[] {2, 3}, new int[] {5, 3}), false);
    }

    static int count(boolean[] cells) {
        int n = 0;
        for (boolean c : cells) {
            n += c ? 1 : 0;
        }
        return n;
    }

    @Test
    void blobsJoinAcrossTheMapsEdges() {
        // One strip crossing the east-west seam, one crossing the north-south seam, one in the middle.
        boolean[] cells = map(10, 10, new int[] {8, 1, 4, 1}, new int[] {5, 8, 1, 4}, new int[] {3, 5, 2, 2});
        int[] blobs = CloudFaces.labelBlobs(cells, 10, 10);
        assertEquals(blobs[1 * 10 + 8], blobs[1 * 10 + 1], "the strip at v=1 is one blob across u=9|0");
        assertEquals(blobs[8 * 10 + 5], blobs[0 * 10 + 5], "the strip at u=5 is one blob across v=9|0");
        assertNotEquals(blobs[1 * 10 + 8], blobs[5 * 10 + 3], "separate blobs get separate numbers");
        assertEquals(-1, blobs[0], "an empty cell is in no blob");
        Set<Integer> distinct = new HashSet<>();
        for (int b : blobs) {
            if (b >= 0) {
                distinct.add(b);
            }
        }
        assertEquals(3, distinct.size(), "three blobs");
    }

    @Test
    void cornersDoNotJoinBlobs() {
        boolean[] cells = map(6, 6, new int[] {1, 1, 1, 1}, new int[] {2, 2, 1, 1});
        int[] blobs = CloudFaces.labelBlobs(cells, 6, 6);
        assertNotEquals(blobs[1 * 6 + 1], blobs[2 * 6 + 2], "cells touching only at a corner are different blobs");
    }

    @Test
    void aFaceFitsASquareThatCrossesTheSeam() {
        // An 8x8 square whose cells are u 16..19,0..3 and v 18,19,0..5 on a 20x20 map.
        boolean[] cells = map(20, 20, new int[] {16, 18, 8, 8});
        Map<Integer, CloudFaces.Square> squares = CloudFaces.faceSquares(cells, CloudFaces.labelBlobs(cells, 20, 20), 20, 20);
        assertEquals(Map.of(0, new CloudFaces.Square(16, 18, 8)), squares);
    }

    @Test
    void theFaceSizeIsEightOrSixOrNone() {
        assertEquals(8, CloudFaces.faceSize(12));
        assertEquals(8, CloudFaces.faceSize(8));
        assertEquals(6, CloudFaces.faceSize(7));
        assertEquals(6, CloudFaces.faceSize(6));
        assertEquals(0, CloudFaces.faceSize(5));
        assertEquals(0, CloudFaces.faceSize(1));
    }

    @Test
    void eachBlobGetsAFaceAsBigAsFitsOrNone() {
        // A 9x9 blob, a 7x7 blob, and a 5x5 blob with a long arm (many cells, but no 6x6 square).
        boolean[] cells = map(40, 40, new int[] {1, 1, 9, 9}, new int[] {20, 1, 7, 7},
                new int[] {1, 20, 5, 5}, new int[] {6, 20, 20, 3});
        int[] blobs = CloudFaces.labelBlobs(cells, 40, 40);
        Map<Integer, CloudFaces.Square> squares = CloudFaces.faceSquares(cells, blobs, 40, 40);
        assertEquals(2, squares.size(), "the 5-wide blob gets no face");
        assertEquals(new CloudFaces.Square(1, 1, 8), squares.get(blobs[1 * 40 + 1]), "9x9: an 8x8 face, rounding north-west");
        assertEquals(new CloudFaces.Square(20, 1, 6), squares.get(blobs[1 * 40 + 20]), "7x7: a 6x6 face");
        assertFalse(squares.containsKey(blobs[20 * 40 + 1]), "5x5 with an arm: no face");
    }

    @Test
    void theFaceSitsInTheMiddleOfTheBlobsLargestSquare() {
        // A blob made of a 4x4 lump joined to a 12x12 square: the face goes in the big square's middle.
        boolean[] cells = map(40, 40, new int[] {0, 0, 4, 4}, new int[] {4, 2, 12, 12});
        Map<Integer, CloudFaces.Square> squares = CloudFaces.faceSquares(cells, CloudFaces.labelBlobs(cells, 40, 40), 40, 40);
        assertEquals(Map.of(0, new CloudFaces.Square(6, 4, 8)), squares);
    }

    @Test
    void theMobIsChosenByTheSquaresPositionAndAlwaysTheSame() {
        Set<Integer> seen = new HashSet<>();
        for (int u = 0; u < 64; u++) {
            for (int v = 0; v < 64; v++) {
                int i = CloudFaces.mobIndex(u, v, 10);
                assertEquals(i, CloudFaces.mobIndex(u, v, 10), "the same square, the same mob");
                assertTrue(i >= 0 && i < 10, "an index into the faces: " + i);
                seen.add(i);
            }
        }
        assertEquals(10, seen.size(), "every face gets used somewhere");
        // The prototype's hash, in 64-bit arithmetic as Python's unbounded ints give it.
        long h = (3L * 73856093L) ^ (5L * 19349663L) ^ 0x5F3759DFL;
        assertEquals((int) ((h & 0x7FFFFFFFL) % 7), CloudFaces.mobIndex(3, 5, 7));

        boolean[] cells = map(64, 64, new int[] {2, 2, 9, 9}, new int[] {30, 30, 8, 8}, new int[] {50, 4, 6, 6});
        List<CloudFaces.Face> faces = List.of(plainFace("a"), plainFace("b"), plainFace("c"));
        CloudFaces.Result first = CloudFaces.carve(cells, 64, 64, faces);
        CloudFaces.Result second = CloudFaces.carve(cells, 64, 64, faces);
        assertEquals(first.placements(), second.placements(), "carving twice places the same faces");
        assertArrayEquals(first.cells(), second.cells());
        for (CloudFaces.Placement p : first.placements()) {
            assertEquals(faces.get(CloudFaces.mobIndex(p.square().u(), p.square().v(), 3)).name(), p.mob());
        }
    }

    @Test
    void anOrdinaryFaceLosesItsDarkPixels() {
        // White skin, black eyes, a grey-dark mouth, and a light grey patch that should stay.
        int[] f = face(WHITE, BLACK, new int[] {2, 3}, new int[] {5, 3});
        f[6 * 8 + 3] = 0xFF303030;
        f[6 * 8 + 4] = 0xFF303030;
        f[1 * 8 + 1] = 0xFFC0C0C0;
        boolean[] keep = CloudFaces.keepMask(f, 8, false);
        for (int i = 0; i < 64; i++) {
            boolean feature = i == 3 * 8 + 2 || i == 3 * 8 + 5 || i == 6 * 8 + 3 || i == 6 * 8 + 4;
            assertEquals(!feature, keep[i], "pixel " + (i % 8) + "," + (i / 8));
        }
    }

    @Test
    void aDarkFaceLosesItsBrightEyes() {
        int[] f = face(BLACK, PURPLE, new int[] {1, 4}, new int[] {6, 4});
        f[0] = 0xFF202020; // a little texture in the dark, kept
        boolean[] keep = CloudFaces.keepMask(f, 8, true);
        assertEquals(62, count(keep), "only the two eyes are cut");
        assertFalse(keep[4 * 8 + 1], "left eye cut");
        assertFalse(keep[4 * 8 + 6], "right eye cut");
        // The same face as an ordinary one would lose everything but the eyes.
        assertEquals(2, count(CloudFaces.keepMask(f, 8, false)));
    }

    @Test
    void aFaceOfOneColourIsNotCut() {
        // D5: with nothing darker or brighter than the rest, there are no features to cut. Without
        // this rule an ordinary face of one colour would lose every pixel.
        assertEquals(64, count(CloudFaces.keepMask(face(WHITE, WHITE), 8, false)), "ordinary");
        assertEquals(64, count(CloudFaces.keepMask(face(BLACK, BLACK), 8, true)), "dark");
    }

    @Test
    void theSixCropTakesColumnsOneToSixAndRowsTwoToSeven() {
        int[] f = new int[64];
        for (int i = 0; i < 64; i++) {
            f[i] = i;
        }
        int[] c = CloudFaces.crop(f, 6);
        assertEquals(36, c.length);
        assertEquals(2 * 8 + 1, c[0], "top-left is column 1, row 2");
        assertEquals(7 * 8 + 6, c[35], "bottom-right is column 6, row 7");
        assertArrayEquals(f, CloudFaces.crop(f, 8), "8 is the whole face");
    }

    @Test
    void theFacesTopRowLiesAlongTheSouthEdgeAndItsLeftOnTheWest() {
        // One 8x8 blob at u 4..11, v 4..11. The face is white with only its top-left pixel and its
        // whole bottom row dark.
        boolean[] cells = map(16, 16, new int[] {4, 4, 8, 8});
        int[] f = face(WHITE, BLACK, new int[] {0, 0});
        for (int x = 0; x < 8; x++) {
            f[7 * 8 + x] = BLACK;
        }
        CloudFaces.Result r = CloudFaces.carve(cells, 16, 16, List.of(new CloudFaces.Face("t", f, false)));
        assertEquals(List.of(new CloudFaces.Placement(0, new CloudFaces.Square(4, 4, 8), "t")), r.placements());
        boolean[] expected = cells.clone();
        expected[11 * 16 + 4] = false;           // face (0,0): south-west corner of the square
        for (int u = 4; u < 12; u++) {
            expected[4 * 16 + u] = false;       // face row 7: the north edge
        }
        assertArrayEquals(expected, r.cells());
        assertEquals(11 * 16 + 4, CloudFaces.cellOf(new CloudFaces.Square(4, 4, 8), 0, 0, 16, 16));
        assertEquals(4 * 16 + 11, CloudFaces.cellOf(new CloudFaces.Square(4, 4, 8), 7, 7, 16, 16));
    }

    @Test
    void aSixFaceIsTheCropLaidTheSameWay() {
        // A 6x6 blob; the face's only dark pixel is at column 1, row 2: the crop's top-left.
        boolean[] cells = map(16, 16, new int[] {2, 3, 6, 6});
        int[] f = face(WHITE, BLACK, new int[] {1, 2});
        CloudFaces.Result r = CloudFaces.carve(cells, 16, 16, List.of(new CloudFaces.Face("t", f, false)));
        boolean[] expected = cells.clone();
        expected[8 * 16 + 2] = false; // south-west corner of u 2..7, v 3..8
        assertArrayEquals(expected, r.cells());
    }

    @Test
    void aMapWithNoBlobBigEnoughIsLeftAlone() {
        boolean[] cells = map(30, 30, new int[] {1, 1, 5, 5}, new int[] {10, 10, 5, 12}, new int[] {20, 2, 9, 1});
        CloudFaces.Result r = CloudFaces.carve(cells, 30, 30, List.of(plainFace("a")));
        assertTrue(r.placements().isEmpty());
        assertArrayEquals(cells, r.cells());
    }

    @Test
    void noFacesMeansNoCarving() {
        boolean[] cells = map(30, 30, new int[] {1, 1, 10, 10});
        CloudFaces.Result r = CloudFaces.carve(cells, 30, 30, List.of());
        assertTrue(r.placements().isEmpty());
        assertArrayEquals(cells, r.cells());
    }

    @Test
    void aFullSkyStillGetsOneFace() {
        boolean[] cells = map(12, 12, new int[] {0, 0, 12, 12});
        CloudFaces.Result r = CloudFaces.carve(cells, 12, 12, List.of(plainFace("a")));
        assertEquals(1, r.placements().size());
        assertEquals(144 - 2, count(r.cells()), "the two eyes");
    }

    /** A grey of the given level, r = g = b. */
    static int grey(int level) {
        return 0xFF000000 | level << 16 | level << 8 | level;
    }

    @Test
    void theCutsFallExactlyAtTheirThresholds() {
        // From black (0) to grey 100, a grey's brightness is its level / 100: 40 is exactly 0.4, 55 exactly 0.55.
        int[] f = face(grey(100), BLACK, new int[] {0, 0});
        f[1] = grey(40);
        f[2] = grey(39);
        f[3] = grey(55);
        f[4] = grey(54);
        boolean[] ordinary = CloudFaces.keepMask(f, 8, false);
        assertTrue(ordinary[1], "ordinary: exactly 0.4 is not darker than 0.4, so it stays");
        assertFalse(ordinary[2], "ordinary: 0.39 is cut");
        boolean[] dark = CloudFaces.keepMask(f, 8, true);
        assertFalse(dark[3], "dark: exactly 0.55 is bright enough to cut");
        assertTrue(dark[4], "dark: 0.54 stays");
    }

    @Test
    void aFaceNearlyOneColourIsNotCut() {
        // Blue one step higher: the brightness differs by 0.114 of 255, under one step, so there are no features.
        int[] f = face(grey(100), 0xFF646465, new int[] {2, 3}, new int[] {5, 3});
        assertEquals(64, count(CloudFaces.keepMask(f, 8, false)), "ordinary");
        assertEquals(64, count(CloudFaces.keepMask(f, 8, true)), "dark");
        // Two grey steps apart is a feature: the ordinary face loses its darker pixels.
        int[] g = face(grey(100), grey(98), new int[] {2, 3}, new int[] {5, 3});
        assertEquals(62, count(CloudFaces.keepMask(g, 8, false)), "two steps apart: the two darker pixels are cut");
    }

    @Test
    void equalLargestSquaresGoToTheNorthernmostThenTheWesternmost() {
        // Two 8x8 squares in one blob, joined by strips one cell wide (no bigger square): the
        // northern one wins although it is further east.
        boolean[] cells = map(40, 40, new int[] {20, 2, 8, 8}, new int[] {2, 10, 8, 8},
                new int[] {22, 10, 1, 3}, new int[] {10, 12, 13, 1});
        int[] blobs = CloudFaces.labelBlobs(cells, 40, 40);
        assertEquals(blobs[2 * 40 + 20], blobs[10 * 40 + 2], "the two squares are one blob");
        assertEquals(Map.of(blobs[2 * 40 + 20], new CloudFaces.Square(20, 2, 8)), CloudFaces.faceSquares(cells, blobs, 40, 40));
        // Both on the same rows: the western one wins. (The scan meets it first too, so this half
        // can't tell the smallest-u rule from keeping the first found.)
        cells = map(40, 40, new int[] {20, 2, 8, 8}, new int[] {2, 2, 8, 8}, new int[] {10, 5, 10, 1});
        blobs = CloudFaces.labelBlobs(cells, 40, 40);
        assertEquals(blobs[2 * 40 + 20], blobs[2 * 40 + 2], "the two squares are one blob");
        assertEquals(Map.of(blobs[2 * 40 + 2], new CloudFaces.Square(2, 2, 8)), CloudFaces.faceSquares(cells, blobs, 40, 40));
    }

    @Test
    void aFaceMustHaveSixtyFourPixels() {
        assertThrows(IllegalArgumentException.class, () -> new CloudFaces.Face("short", new int[63], false));
        assertThrows(IllegalArgumentException.class, () -> new CloudFaces.Face("long", new int[65], false));
        assertEquals(64, new CloudFaces.Face("right", new int[64], false).argb().length, "the control: 64 is accepted");
    }

    @Test
    void brightnessIgnoresAlpha() {
        assertEquals(CloudFaces.luminance(0xFFFFFFFF), CloudFaces.luminance(0x00FFFFFF), "clear white is as bright as white");
        assertEquals(CloudFaces.luminance(0xFF808080), CloudFaces.luminance(0x10808080));
        // A white face with a faint black mark and a faint white patch: the mark is cut, the patch stays.
        int[] f = face(WHITE, 0x20000000, new int[] {2, 3});
        f[1 * 8 + 1] = 0x20FFFFFF;
        boolean[] keep = CloudFaces.keepMask(f, 8, false);
        assertFalse(keep[3 * 8 + 2], "the faint black mark is dark, and cut");
        assertTrue(keep[1 * 8 + 1], "the faint white patch is bright, and stays");
    }
}
