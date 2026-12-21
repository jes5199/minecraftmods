package io.github.jes5199.scarierskies;

/**
 * The game's packed cloud cells, written without the game's classes so that unit tests can read it.
 *
 * <p>The game reads its cloud map into one {@code long} per cell, row-major (index
 * {@code v * width + u}). An empty cell is 0. A cell that exists holds its colour and four flags,
 * each set when that neighbour is empty: {@code ((long) argb << 4) | N << 3 | E << 2 | S << 1 | W}.
 * The game draws a side of a cell only where the flag says the neighbour is empty, so after cells
 * are cut away the flags of the cells around them must be worked out again, which
 * {@link #repack} does the same way the game does when it reads the map.
 */
public final class CellPacking {
    private CellPacking() {
    }

    /** A pixel less opaque than this is no cloud, as in the game. */
    public static final int MIN_ALPHA = 10;

    public static final long NORTH = 1L << 3;
    public static final long EAST = 1L << 2;
    public static final long SOUTH = 1L << 1;
    public static final long WEST = 1L;
    /** The four flags together. */
    public static final long FLAGS = 0xFL;

    /** Packs one cell, the same as the game's {@code packCellData}. The flags say which neighbours are empty. */
    public static long pack(int argb, boolean northEmpty, boolean eastEmpty, boolean southEmpty, boolean westEmpty) {
        return ((long) argb << 4)
                | (northEmpty ? NORTH : 0)
                | (eastEmpty ? EAST : 0)
                | (southEmpty ? SOUTH : 0)
                | (westEmpty ? WEST : 0);
    }

    /** The colour a packed cell holds. */
    public static int argb(long cell) {
        return (int) (cell >> 4);
    }

    /** Whether a pixel makes a cloud cell. */
    public static boolean isCloud(int argb) {
        return (argb >>> 24) >= MIN_ALPHA;
    }

    /** Packs a whole picture the way the game reads clouds.png. Used by the preview and the tests. */
    public static long[] fromArgb(int[] argb, int width, int height) {
        boolean[] exists = new boolean[argb.length];
        for (int i = 0; i < argb.length; i++) {
            exists[i] = isCloud(argb[i]);
        }
        long[] cells = new long[argb.length];
        for (int i = 0; i < argb.length; i++) {
            cells[i] = exists[i] ? (long) argb[i] << 4 : 0L;
        }
        return repack(cells, width, height, exists);
    }

    /** Which cells exist. */
    public static boolean[] exists(long[] cells) {
        boolean[] exists = new boolean[cells.length];
        for (int i = 0; i < cells.length; i++) {
            exists[i] = cells[i] != 0L;
        }
        return exists;
    }

    /**
     * The cells again, keeping only those {@code keep} says, each with its colour as it was and its
     * four flags worked out anew from its neighbours. Neighbours wrap around the map's edges.
     *
     * <p>The game finds a cell's east and west neighbours by wrapping the column by the map's
     * <em>height</em>, not its width. On a square map (the game's own is 256 x 256) that is the same
     * thing; it is copied here so that a carved map packs exactly as the game would pack the same
     * picture. Where that column falls outside the map (a map taller than it is wide), the game would
     * fail to read the picture; here the neighbour counts as empty.
     */
    public static long[] repack(long[] cells, int width, int height, boolean[] keep) {
        long[] out = new long[cells.length];
        for (int v = 0; v < height; v++) {
            for (int u = 0; u < width; u++) {
                int i = v * width + u;
                if (!keep[i] || cells[i] == 0L) {
                    continue;
                }
                boolean north = empty(keep, cells, width, u, Math.floorMod(v - 1, height));
                boolean east = empty(keep, cells, width, Math.floorMod(u + 1, height), v);
                boolean south = empty(keep, cells, width, u, Math.floorMod(v + 1, height));
                boolean west = empty(keep, cells, width, Math.floorMod(u - 1, height), v);
                out[i] = (cells[i] & ~FLAGS) | pack(0, north, east, south, west);
            }
        }
        return out;
    }

    private static boolean empty(boolean[] keep, long[] cells, int width, int u, int v) {
        if (u >= width) {
            return true;
        }
        int i = v * width + u;
        return !keep[i] || cells[i] == 0L;
    }
}
