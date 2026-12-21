package io.github.jes5199.scarierskies;

import java.util.List;

/**
 * The whole change to the clouds, in one call: the game's packed cells in, the carved cells out.
 * Pure, so the mod ({@code CloudRendererMixin}), the preview ({@code tools/CarvePreview.java}) and
 * the unit tests all run this same code.
 */
public final class SkyCarver {
    private SkyCarver() {
    }

    /** The carved cells, packed as the game packs them, and the faces carved into them. */
    public record Carved(long[] cells, List<CloudFaces.Placement> placements) {
    }

    public static Carved carve(long[] cells, int width, int height, List<CloudFaces.Face> faces) {
        CloudFaces.Result result = CloudFaces.carve(CellPacking.exists(cells), width, height, faces);
        if (result.placements().isEmpty()) {
            return new Carved(cells, result.placements());
        }
        return new Carved(CellPacking.repack(cells, width, height, result.cells()), result.placements());
    }
}
