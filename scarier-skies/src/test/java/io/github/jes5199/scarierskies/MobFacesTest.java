package io.github.jes5199.scarierskies;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** MobFaces on made-up skins. */
class MobFacesTest {
    /** A skin of one colour, with an optional block of another. */
    static MobFaces.ArraySkin skin(int w, int h, int ground) {
        int[] px = new int[w * h];
        Arrays.fill(px, ground);
        return new MobFaces.ArraySkin(w, h, px);
    }

    @Test
    void facesWhoseSkinsAreMissingAreLeftOut() {
        Map<String, MobFaces.Skin> skins = new HashMap<>();
        skins.put("textures/entity/creeper/creeper.png", skin(64, 32, 0xFF00FF00));
        skins.put("textures/entity/enderman/enderman.png", skin(64, 32, 0xFF000000));
        List<CloudFaces.Face> faces = MobFaces.load(skins::get);
        assertEquals(List.of("creeper", "enderman"), faces.stream().map(CloudFaces.Face::name).toList());
        assertFalse(faces.get(0).dark());
        assertTrue(faces.get(1).dark(), "the enderman is a dark face");
        assertEquals(0xFF000000, faces.get(1).argb()[0], "a missing overlay is skipped");
    }

    @Test
    void theHeadFrontIsReadAndOverlaysDrawnOverIt() {
        MobFaces.ArraySkin zombie = skin(64, 64, 0);
        for (int y = 8; y < 16; y++) {
            for (int x = 8; x < 16; x++) {
                zombie.pixels()[y * 64 + x] = 0xFF00A000 | (y - 8) << 4 | (x - 8); // the head front
            }
        }
        zombie.pixels()[8 * 64 + 40] = 0xFFFF0000;   // an opaque hat pixel over the face's (0,0)
        zombie.pixels()[9 * 64 + 41] = 0x80FFFFFF;   // a half-clear one over (1,1)
        List<CloudFaces.Face> faces = MobFaces.load(Map.<String, MobFaces.Skin>of("textures/entity/zombie/zombie.png", zombie)::get);
        assertEquals(1, faces.size());
        int[] f = faces.get(0).argb();
        assertEquals(0xFFFF0000, f[0], "hat drawn over");
        assertEquals(0xFF00A000 | 2 << 4 | 3, f[2 * 8 + 3], "clear hat: the face shows");
        int b = 0xA0;
        int expectedGreen = (int) Math.round(b * (1 - 128 / 255.0) + 255 * (128 / 255.0));
        assertEquals(expectedGreen, (f[9] >> 8) & 0xFF, "half-clear hat: mixed");
    }

    @Test
    void theSpidersFaceIsAtFortyTwelve() {
        MobFaces.ArraySkin spider = skin(64, 32, 0xFF101010);
        spider.pixels()[12 * 64 + 40] = 0xFFFF0000;
        List<CloudFaces.Face> faces = MobFaces.load(Map.<String, MobFaces.Skin>of("textures/entity/spider/spider.png", spider)::get);
        assertEquals("spider", faces.get(0).name());
        assertTrue(faces.get(0).dark());
        assertEquals(0xFFFF0000, faces.get(0).argb()[0]);
    }

    @Test
    void aLargerSkinIsReadAtItsScale() {
        MobFaces.ArraySkin hd = skin(128, 64, 0xFF808080);
        // The middle of the 2x2 block for pixel (8,8) is (17,17).
        hd.pixels()[17 * 128 + 17] = 0xFF123456;
        int[] patch = MobFaces.patch(hd, new MobFaces.Patch("x", 8, 8));
        assertEquals(0xFF123456, patch[0]);
        assertEquals(0xFF808080, patch[1]);
    }

    @Test
    void aSkinTooSmallGivesNoFace() {
        assertNull(MobFaces.patch(skin(32, 32, -1), new MobFaces.Patch("x", 8, 8)));
        assertNull(MobFaces.patch(skin(64, 12, -1), new MobFaces.Patch("x", 8, 8)));
        assertNull(MobFaces.patch(null, new MobFaces.Patch("x", 8, 8)));
    }

    @Test
    void overMixesByTheTopsAlpha() {
        assertArrayEquals(new int[] {0xFF0000FF, 0xFFFFFFFF},
                MobFaces.over(new int[] {0xFF0000FF, 0xFF000000}, new int[] {0x00FFFFFF, 0xFFFFFFFF}));
    }
}
