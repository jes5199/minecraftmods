package io.github.jes5199.scarierskies;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Where the faces go in the cloud map and which cells of each face are cut away, decided without
 * the game's classes so that unit tests can read it. The numbered decisions (D1, D2, ...) are the
 * ones in README.md.
 *
 * <p>The map is {@code width} by {@code height} cells, row-major: cell (u, v) is index
 * {@code v * width + u}, u running east and v running south, and both wrap around (the sky
 * repeats). A face is 8 by 8 pixels, row-major, ARGB, row 0 at the top of the head.
 */
public final class CloudFaces {
    private CloudFaces() {
    }

    /** D2: a blob whose largest opaque square is at least this wide gets the whole 8x8 face. */
    public static final int BIG = 8;
    /** D2: otherwise, one at least this wide gets the 6x6 crop. Smaller blobs get no face. */
    public static final int SMALL = 6;
    /** D3: the 6x6 crop takes columns 1-6 and rows 2-7 of the 8x8 head front. */
    public static final int CROP_COLUMN = 1;
    public static final int CROP_ROW = 2;
    /** D5: on an ordinary face, a pixel darker than this (0 = the face's darkest, 1 = its brightest) is cut away. */
    public static final double CARVE_DARKER_THAN = 0.4;
    /** D6: on a dark face, a pixel at least this bright is cut away (the eyes). */
    public static final double CARVE_BRIGHTER_THAN = 0.55;

    /** Squares up to this many cells across are found even where they cross the map's edge. */
    private static final int SEAM = 32;

    /** A mob's face: its name, its 64 pixels (8x8, ARGB, row 0 at the top), and whether it is a dark face (D6). */
    public record Face(String name, int[] argb, boolean dark) {
        public Face {
            if (argb.length != BIG * BIG) {
                throw new IllegalArgumentException("a face has " + BIG * BIG + " pixels, not " + argb.length);
            }
        }
    }

    /** The square a blob's face fills: its north-west cell (u, v) and its size, 8 or 6. */
    public record Square(int u, int v, int size) {
    }

    /** One face put into the clouds. */
    public record Placement(int blob, Square square, String mob) {
    }

    /** The cells that exist after carving, and the faces that were carved. */
    public record Result(boolean[] cells, List<Placement> placements) {
    }

    /** Puts a face into every blob that fits one (D1-D7) and returns the cells left standing. */
    public static Result carve(boolean[] cells, int width, int height, List<Face> faces) {
        boolean[] out = cells.clone();
        List<Placement> placed = new ArrayList<>();
        if (faces.isEmpty()) {
            return new Result(out, placed);
        }
        int[] blobs = labelBlobs(cells, width, height);
        for (Map.Entry<Integer, Square> entry : faceSquares(cells, blobs, width, height).entrySet()) {
            Square square = entry.getValue();
            Face face = faces.get(mobIndex(square.u(), square.v(), faces.size()));
            int k = square.size();
            boolean[] keep = keepMask(crop(face.argb(), k), k, face.dark());
            for (int fy = 0; fy < k; fy++) {
                for (int fx = 0; fx < k; fx++) {
                    out[cellOf(square, fx, fy, width, height)] = keep[fy * k + fx];
                }
            }
            placed.add(new Placement(entry.getKey(), square, face.name()));
        }
        return new Result(out, placed);
    }

    /**
     * D1: the blobs, the groups of cells joined side by side (not corner to corner), across the map's
     * edges too. Returns each cell's blob number, or -1 for an empty cell. Blobs are numbered in the
     * order their first cell comes, row by row.
     */
    public static int[] labelBlobs(boolean[] cells, int width, int height) {
        int[] label = new int[width * height];
        java.util.Arrays.fill(label, -1);
        int next = 0;
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        for (int start = 0; start < cells.length; start++) {
            if (!cells[start] || label[start] >= 0) {
                continue;
            }
            label[start] = next;
            queue.add(start);
            while (!queue.isEmpty()) {
                int i = queue.poll();
                int u = i % width;
                int v = i / width;
                int[] around = {
                        index(u + 1, v, width, height), index(u - 1, v, width, height),
                        index(u, v + 1, width, height), index(u, v - 1, width, height)};
                for (int n : around) {
                    if (cells[n] && label[n] < 0) {
                        label[n] = next;
                        queue.add(n);
                    }
                }
            }
            next++;
        }
        return label;
    }

    /** D2: the size of face a blob gets, from the width of its largest opaque square: 8, 6, or 0 for none. */
    public static int faceSize(int largestSquare) {
        if (largestSquare >= BIG) {
            return BIG;
        }
        if (largestSquare >= SMALL) {
            return SMALL;
        }
        return 0;
    }

    /**
     * D1, D2: for each blob that fits a face, the square the face fills: the middle of the blob's
     * largest opaque square (rounding toward the north-west), ties broken by the smallest v, then the
     * smallest u. Squares may cross the map's edges. Keyed by blob number.
     */
    public static Map<Integer, Square> faceSquares(boolean[] cells, int[] blobs, int width, int height) {
        int most = Math.min(width, height);
        int tw = width + Math.min(SEAM, width);
        int th = height + Math.min(SEAM, height);
        int[] prev = new int[tw];
        int[] row = new int[tw];
        // Per blob: {largest side, v, u} of the best square so far.
        Map<Integer, int[]> best = new TreeMap<>();
        for (int y = 0; y < th; y++) {
            for (int x = 0; x < tw; x++) {
                if (!cells[index(x, y, width, height)]) {
                    row[x] = 0;
                    continue;
                }
                int side = (x == 0 || y == 0) ? 1 : 1 + Math.min(prev[x], Math.min(row[x - 1], prev[x - 1]));
                row[x] = side;
                int s = Math.min(side, most);
                int k = faceSize(s);
                if (k == 0) {
                    continue;
                }
                // The k-square in the middle of the s-square whose south-east cell is (x, y).
                int off = (s - k) / 2;
                int u0 = Math.floorMod(x - s + 1 + off, width);
                int v0 = Math.floorMod(y - s + 1 + off, height);
                int blob = blobs[v0 * width + u0];
                int[] b = best.get(blob);
                if (b == null || s > b[0] || (s == b[0] && (v0 < b[1] || (v0 == b[1] && u0 < b[2])))) {
                    best.put(blob, new int[] {s, v0, u0});
                }
            }
            int[] t = prev;
            prev = row;
            row = t;
        }
        Map<Integer, Square> squares = new TreeMap<>();
        best.forEach((blob, b) -> squares.put(blob, new Square(b[2], b[1], faceSize(b[0]))));
        return squares;
    }

    /** D4: which face a square gets, from a hash of its position. The same square always gets the same face. */
    public static int mobIndex(int u, int v, int count) {
        long h = ((long) u * 73856093L) ^ ((long) v * 19349663L) ^ 0x5F3759DFL;
        return (int) ((h & 0x7FFFFFFFL) % count);
    }

    /** D3: the face cut to k x k: the whole face for 8, columns 1-6 and rows 2-7 for 6, else the middle. */
    public static int[] crop(int[] face, int k) {
        if (k >= BIG) {
            return face.clone();
        }
        int dx = k == SMALL ? CROP_COLUMN : (BIG - k) / 2;
        int dy = k == SMALL ? CROP_ROW : (BIG - k) / 2;
        int[] out = new int[k * k];
        for (int y = 0; y < k; y++) {
            for (int x = 0; x < k; x++) {
                out[y * k + x] = face[(y + dy) * BIG + x + dx];
            }
        }
        return out;
    }

    /** The brightness the eye sees in a pixel, 0-255 (Rec. 601 weights). Alpha is ignored. */
    public static double luminance(int argb) {
        return 0.299 * ((argb >> 16) & 0xFF) + 0.587 * ((argb >> 8) & 0xFF) + 0.114 * (argb & 0xFF);
    }

    /**
     * D5, D6: which pixels of a k x k face stay as cloud (true) and which are cut away (false).
     * Brightness is measured from the face's own darkest pixel (0) to its brightest (1). An ordinary
     * face loses its dark pixels (eyes, mouth); a dark face loses its bright ones (the eyes). A face
     * of one colour all over has no features and loses nothing.
     */
    public static boolean[] keepMask(int[] face, int k, boolean dark) {
        double lo = Double.MAX_VALUE;
        double hi = -Double.MAX_VALUE;
        for (int p : face) {
            double l = luminance(p);
            lo = Math.min(lo, l);
            hi = Math.max(hi, l);
        }
        boolean[] keep = new boolean[k * k];
        if (hi - lo < 1.0) {
            java.util.Arrays.fill(keep, true); // one colour all over: no features to cut
            return keep;
        }
        double span = hi - lo;
        for (int i = 0; i < k * k; i++) {
            double t = (luminance(face[i]) - lo) / span;
            keep[i] = dark ? t < CARVE_BRIGHTER_THAN : t >= CARVE_DARKER_THAN;
        }
        return keep;
    }

    /**
     * D7: the cell that pixel (fx, fy) of a face goes to. Columns run east; rows run north, so the
     * face's top row lies along the square's south edge. Someone facing north and looking up sees
     * south at the top of their view, so the face reads upright and unmirrored to them.
     */
    public static int cellOf(Square square, int fx, int fy, int width, int height) {
        return index(square.u() + fx, square.v() + square.size() - 1 - fy, width, height);
    }

    private static int index(int u, int v, int width, int height) {
        return Math.floorMod(v, height) * width + Math.floorMod(u, width);
    }
}
