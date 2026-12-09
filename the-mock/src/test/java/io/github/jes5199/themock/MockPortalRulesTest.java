package io.github.jes5199.themock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

/** Where a portal to the Mock works and where it leads. */
class MockPortalRulesTest {
    /** "since the Sift doesn't exist yet, we should be able to get to the Mock from the overworld" */
    @Test
    void thePortalWorksInTheOverworldUntilTheSiftExists() {
        assertEquals("minecraft:overworld", MockPortalRules.PORTAL_WORKS_IN);
        assertTrue(MockPortalRules.canLightIn("minecraft:overworld"), "A frame can't be lit in the Overworld");
    }

    @Test
    void aFrameCanBeLitInTheMockToGetHome() {
        assertEquals("themock:the_mock", MockPortalRules.THE_MOCK);
        assertTrue(MockPortalRules.canLightIn(MockPortalRules.THE_MOCK), "A frame can't be lit in the Mock");
    }

    /** "Mocker portal should only work in" one place, and the way back. */
    @Test
    void aFrameCannotBeLitAnywhereElse() {
        for (String elsewhere : new String[] {"minecraft:the_nether", "minecraft:the_end", "themock:somewhere", "", "overworld"}) {
            assertFalse(MockPortalRules.canLightIn(elsewhere), "A frame can be lit in " + elsewhere);
            assertNull(MockPortalRules.otherSide(elsewhere), "A portal in " + elsewhere + " leads somewhere");
        }
        assertFalse(MockPortalRules.canLightIn(null), "A frame can be lit nowhere at all");
        assertNull(MockPortalRules.otherSide(null), "A portal nowhere at all leads somewhere");
    }

    @Test
    void thePortalLeadsToTheMockAndBack() {
        assertEquals(MockPortalRules.THE_MOCK, MockPortalRules.otherSide(MockPortalRules.PORTAL_WORKS_IN));
        assertEquals(MockPortalRules.PORTAL_WORKS_IN, MockPortalRules.otherSide(MockPortalRules.THE_MOCK));
        for (String start : new String[] {MockPortalRules.PORTAL_WORKS_IN, MockPortalRules.THE_MOCK}) {
            assertEquals(start, MockPortalRules.otherSide(MockPortalRules.otherSide(start)), "There and back from " + start);
        }
    }

    // "okay. we want to make an animated version and we want it tile better so it looks like one
    // big pattern" (jes, 22092).

    @Test
    void neighbouringPortalBlocksShowNeighbouringPiecesOfThePattern() {
        assertEquals(2, MockPortalRules.PATTERN_ACROSS, "The pattern is as wide as the opening");
        assertEquals(3, MockPortalRules.PATTERN_DOWN, "The pattern is as tall as the opening");
        for (int place = -7; place <= 7; place++) {
            int column = MockPortalRules.patternColumn(place);
            int row = MockPortalRules.patternRow(place);
            assertTrue(column >= 0 && column < 2 && row >= 0 && row < 3, "No such piece: " + column + ", " + row + " at " + place);
            assertEquals((column + 1) % 2, MockPortalRules.patternColumn(place + 1), "The block beside " + place + " doesn't show the next column");
            // Row 0 is the top of the picture, so the block underneath shows the next row down.
            assertEquals((row + 1) % 3, MockPortalRules.patternRow(place - 1), "The block under " + place + " doesn't show the next row down");
        }
    }

    // "also we want horizontal portals to work!" (jes, 22096).

    @Test
    void aFlatPortalShowsTheSameBigPattern() throws IOException {
        for (int place = -7; place <= 7; place++) {
            int row = MockPortalRules.patternRowFlat(place);
            assertTrue(row >= 0 && row < 3, "No such row: " + row + " at " + place);
            assertEquals((row + 1) % 3, MockPortalRules.patternRowFlat(place + 1), "The block after " + place + " doesn't show the next row");
        }
        String states = text("/assets/themock/blockstates/mock_portal.json").replaceAll("\\s", "");
        for (int column = 0; column < 2; column++) {
            for (int row = 0; row < 3; row++) {
                String piece = column + "_" + row;
                for (String[] way : new String[][] {{"false", "flat", "mock_portal_"}, {"true", "turned", "mock_portal_turned_"}}) {
                    String model = "mock_portal_" + way[1] + "_" + piece;
                    assertTrue(states.contains("\"axis=y,column=" + column + ",row=" + row + ",turned=" + way[0] + "\":{\"model\":\"themock:block/" + model + "\"}"),
                            "A flat portal block (turned: " + way[0] + ") showing piece " + piece + " has no look");
                    String look = text("/assets/themock/models/block/" + model + ".json");
                    assertTrue(look.contains("\"themock:block/" + way[2] + piece + "\""), model + " doesn't show its piece");
                    assertTrue(look.contains("\"up\"") && look.contains("\"down\""), model + " must show from above and from below");
                }
                // The turned picture is the plain one flipped corner to corner, frame by frame, so
                // that along the long side of the opening the rows still follow each other.
                BufferedImage plain = image("/assets/themock/textures/block/mock_portal_" + piece + ".png");
                BufferedImage turned = image("/assets/themock/textures/block/mock_portal_turned_" + piece + ".png");
                assertTrue(text("/assets/themock/textures/block/mock_portal_turned_" + piece + ".png.mcmeta").contains("\"animation\""), "Turned piece " + piece + " isn't set to move");
                assertEquals(16 * FRAMES, turned.getHeight(), "Turned piece " + piece + " has the wrong number of frames");
                for (int frame = 0; frame < FRAMES; frame++) {
                    for (int y = 0; y < 16; y++) {
                        for (int x = 0; x < 16; x++) {
                            assertEquals(plain.getRGB(y, 16 * frame + x), turned.getRGB(x, 16 * frame + y), "Turned piece " + piece + " is wrong at " + x + ", " + y + " in frame " + frame);
                        }
                    }
                }
            }
        }
    }

    private static final int FRAMES = 32;

    /** The whole pattern at one moment, 32 by 48, put together from the six pieces as the game shows them. */
    private static int[][] whole(BufferedImage[][] pieces, int frame) {
        int[][] picture = new int[48][32];
        for (int y = 0; y < 48; y++) {
            for (int x = 0; x < 32; x++) {
                picture[y][x] = pieces[x / 16][y / 16].getRGB(x % 16, 16 * frame + y % 16);
            }
        }
        return picture;
    }

    private static int step(int one, int other) {
        int most = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            most = Math.max(most, Math.abs(((one >> shift) & 0xFF) - ((other >> shift) & 0xFF)));
        }
        return most;
    }

    @Test
    void thePortalsSurfaceIsOneBigMovingPatternWithNoSeams() throws IOException {
        String states = text("/assets/themock/blockstates/mock_portal.json");
        BufferedImage[][] pieces = new BufferedImage[2][3];
        Set<String> different = new HashSet<>();
        for (int column = 0; column < 2; column++) {
            for (int row = 0; row < 3; row++) {
                String piece = "mock_portal_" + column + "_" + row;
                for (String[] way : new String[][] {{"x", "ns"}, {"z", "ew"}}) {
                    String model = "mock_portal_" + way[1] + "_" + column + "_" + row;
                    assertTrue(states.replaceAll("\\s", "").contains("\"axis=" + way[0] + ",column=" + column + ",row=" + row + "\":{\"model\":\"themock:block/" + model + "\"}"),
                            "A portal block facing " + way[1] + " showing piece " + column + ", " + row + " has no look");
                    assertTrue(text("/assets/themock/models/block/" + model + ".json").contains("\"themock:block/" + piece + "\""), model + " doesn't show " + piece);
                }
                String moving = text("/assets/themock/textures/block/" + piece + ".png.mcmeta");
                assertTrue(moving.contains("\"animation\"") && moving.contains("\"frametime\": 2"), piece + " isn't set to move");
                BufferedImage image = image("/assets/themock/textures/block/" + piece + ".png");
                assertEquals(16, image.getWidth(), piece + " is the wrong width");
                assertEquals(16 * FRAMES, image.getHeight(), piece + " should be " + FRAMES + " frames, one under another");
                pieces[column][row] = image;
                StringBuilder first = new StringBuilder();
                for (int y = 0; y < 16 * FRAMES; y++) {
                    for (int x = 0; x < 16; x++) {
                        int alpha = image.getRGB(x, y) >>> 24;
                        assertTrue(alpha > 0 && alpha < 255, piece + " should be half see-through at " + x + ", " + y);
                        first.append(image.getRGB(x, y)).append(',');
                    }
                }
                different.add(first.toString());
            }
        }
        assertEquals(6, different.size(), "Two blocks of the portal show the same picture, so it isn't one big pattern");

        // No seams: the colour never jumps more between two blocks, or round from one edge of the
        // pattern to the other, than it does between two pixels inside a block. And it never jumps
        // more from the last frame to the first than between two frames that follow each other.
        int inside = 0, seam = 0, between = 0, loop = 0, moved = 0;
        for (int frame = 0; frame < FRAMES; frame++) {
            int[][] now = whole(pieces, frame);
            int[][] next = whole(pieces, (frame + 1) % FRAMES);
            for (int y = 0; y < 48; y++) {
                for (int x = 0; x < 32; x++) {
                    int right = step(now[y][x], now[y][(x + 1) % 32]);
                    int down = step(now[y][x], now[(y + 1) % 48][x]);
                    if (x % 16 == 15) seam = Math.max(seam, right); else inside = Math.max(inside, right);
                    if (y % 16 == 15) seam = Math.max(seam, down); else inside = Math.max(inside, down);
                    int later = step(now[y][x], next[y][x]);
                    moved += later > 0 ? 1 : 0;
                    if (frame == FRAMES - 1) loop = Math.max(loop, later); else between = Math.max(between, later);
                }
            }
        }
        assertTrue(inside > 0 && moved > 32 * 48 * FRAMES / 2, "The pattern is flat or still: " + moved + " pixel changes");
        assertTrue(seam <= inside, "There is a seam between blocks: a jump of " + seam + ", and inside a block the most is " + inside);
        assertTrue(loop <= between, "The film jerks when it starts again: a jump of " + loop + ", and between other frames the most is " + between);
    }

    private static String text(String path) throws IOException {
        try (InputStream in = MockPortalRulesTest.class.getResourceAsStream(path)) {
            assertTrue(in != null, "Missing from the jar: " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static BufferedImage image(String path) throws IOException {
        try (InputStream in = MockPortalRulesTest.class.getResourceAsStream(path)) {
            assertTrue(in != null, "Missing from the jar: " + path);
            return ImageIO.read(in);
        }
    }
}
