package io.github.jes5199.scarierskies;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * D8: which mobs' faces go into the clouds, and where on each skin the face is. Pure: the skins are
 * read through {@link Skin}, which the game side ({@code CloudRendererMixin}) and the preview
 * ({@code tools/CarvePreview.java}) each fill in their own way.
 */
public final class MobFaces {
    private MobFaces() {
    }

    /** Skins are laid out for this width; a resource pack's larger skins are read at their scale. */
    public static final int SKIN_WIDTH = 64;

    /** An 8x8 patch of a skin: the texture (a path under the minecraft namespace) and its top-left pixel. */
    public record Patch(String texture, int x, int y) {
    }

    /** A mob's face: the head front, layers drawn over it (hats, glowing eyes), and whether it is a dark face (D6). */
    public record Spec(String name, Patch head, List<Patch> overlays, boolean dark) {
    }

    /** A picture, read pixel by pixel as ARGB. */
    public interface Skin {
        int width();

        int height();

        int argb(int x, int y);
    }

    /** A picture held as an array of ARGB pixels, row-major. */
    public record ArraySkin(int width, int height, int[] pixels) implements Skin {
        @Override
        public int argb(int x, int y) {
            return pixels[y * width + x];
        }
    }

    private static Patch at(String texture, int x, int y) {
        return new Patch("textures/entity/" + texture, x, y);
    }

    /** D8: the faces, in the order D4's hash picks from. */
    public static final List<Spec> SPECS = List.of(
            new Spec("creeper", at("creeper/creeper.png", 8, 8), List.of(), false),
            new Spec("zombie", at("zombie/zombie.png", 8, 8), List.of(at("zombie/zombie.png", 40, 8)), false),
            new Spec("skeleton", at("skeleton/skeleton.png", 8, 8), List.of(at("skeleton/skeleton.png", 40, 8)), false),
            new Spec("spider", at("spider/spider.png", 40, 12), List.of(at("spider/spider_eyes.png", 40, 12)), true),
            new Spec("enderman", at("enderman/enderman.png", 8, 8), List.of(at("enderman/enderman_eyes.png", 8, 8)), true),
            new Spec("blaze", at("blaze/blaze.png", 8, 8), List.of(), false),
            new Spec("wither_skeleton", at("skeleton/wither_skeleton.png", 8, 8), List.of(), false),
            new Spec("husk", at("zombie/husk.png", 8, 8), List.of(at("zombie/husk.png", 40, 8)), false),
            new Spec("stray", at("skeleton/stray.png", 8, 8), List.of(at("skeleton/stray_overlay.png", 40, 8)), false),
            new Spec("drowned", at("zombie/drowned.png", 8, 8), List.of(at("zombie/drowned_outer_layer.png", 40, 8)), false));

    /**
     * The faces whose skins can be read, in {@link #SPECS} order. {@code skins} gives a texture's
     * picture, or null when there is none; a face whose head can't be read is left out, and an
     * overlay that can't be read is skipped.
     */
    public static List<CloudFaces.Face> load(Function<String, Skin> skins) {
        List<CloudFaces.Face> faces = new ArrayList<>();
        for (Spec spec : SPECS) {
            int[] face = patch(skins.apply(spec.head().texture()), spec.head());
            if (face == null) {
                continue;
            }
            for (Patch overlay : spec.overlays()) {
                int[] top = patch(skins.apply(overlay.texture()), overlay);
                if (top != null) {
                    face = over(face, top);
                }
            }
            faces.add(new CloudFaces.Face(spec.name(), face, spec.dark()));
        }
        return faces;
    }

    /**
     * The 8x8 patch of a skin, or null if the skin is missing or too small. A skin wider than 64
     * pixels (a high-resolution pack) is read at its scale, taking the middle pixel of each block.
     */
    public static int[] patch(Skin skin, Patch patch) {
        if (skin == null || skin.width() < SKIN_WIDTH) {
            return null;
        }
        int scale = skin.width() / SKIN_WIDTH;
        int n = CloudFaces.BIG;
        if ((patch.x() + n) * scale > skin.width() || (patch.y() + n) * scale > skin.height()) {
            return null;
        }
        int[] out = new int[n * n];
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                out[y * n + x] = skin.argb((patch.x() + x) * scale + scale / 2, (patch.y() + y) * scale + scale / 2);
            }
        }
        return out;
    }

    /** Draws {@code top} over {@code base} by its alpha. The result is opaque. */
    public static int[] over(int[] base, int[] top) {
        int[] out = new int[base.length];
        for (int i = 0; i < base.length; i++) {
            double a = (top[i] >>> 24) / 255.0;
            int rgb = 0;
            for (int shift = 16; shift >= 0; shift -= 8) {
                int b = (base[i] >> shift) & 0xFF;
                int t = (top[i] >> shift) & 0xFF;
                rgb |= (int) Math.round(b * (1 - a) + t * a) << shift;
            }
            out[i] = 0xFF000000 | rgb;
        }
        return out;
    }
}
