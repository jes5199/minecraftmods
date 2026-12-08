package io.github.jes5199.themock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

/** The End portal's ring as jes drew it, and the files the purple frame needs, checked without the game. */
class EndPortalRingTest {
    /** jes (21761): a ring 5 by 5 with an eye of mocker at each corner and Eyes of Ender along the sides. */
    @Test
    void theRingIsJessDrawing() {
        assertEquals("*ooo*", EndPortalRing.DRAWING.get(0));
        assertEquals("o   o", EndPortalRing.DRAWING.get(1));
        assertEquals("o   o", EndPortalRing.DRAWING.get(2));
        assertEquals("o   o", EndPortalRing.DRAWING.get(3));
        assertEquals("*ooo*", EndPortalRing.DRAWING.get(4));
        assertEquals(12, EndPortalRing.marked('o').size());
        assertEquals(4, EndPortalRing.marked('*').size());
        assertEquals(9, EndPortalRing.marked(' ').size());
        assertEquals(12, EndPortalRing.EYES_OF_ENDER);
        assertEquals(4, EndPortalRing.EYES_OF_MOCKER);
    }

    /** The pattern given to the game asks for a purple frame exactly where the drawing has an eye of mocker. */
    @Test
    void thePatternAsksForTheDrawing() {
        assertEquals(5, EndPortalRing.PATTERN.length);
        for (int down = 0; down < 5; down++) {
            assertEquals(5, EndPortalRing.PATTERN[down].length());
            for (int across = 0; across < 5; across++) {
                char drawn = EndPortalRing.DRAWING.get(down).charAt(across);
                char asked = EndPortalRing.PATTERN[down].charAt(across);
                String where = (across + 1) + " across and " + (down + 1) + " down";
                assertEquals(drawn == '*', asked == EndPortalRing.CORNER, "Purple frame at " + where);
                assertEquals(drawn == 'o', "v^<>".indexOf(asked) >= 0, "One of the game's frames at " + where);
                assertEquals(drawn == ' ', asked == '?', "Anything at all at " + where);
            }
        }
    }

    /** In the stronghold's portal room, the mod's 4 corners and the game's 12 frames make one ring 5 by 5. */
    @Test
    void theCornersCompleteTheStrongholdsRing() {
        assertEquals(12, EndPortalRing.SIDES_IN_ROOM.length);
        assertEquals(4, EndPortalRing.CORNERS_IN_ROOM.length);
        Set<String> ring = new HashSet<>();
        for (int[] at : EndPortalRing.SIDES_IN_ROOM) {
            ring.add(drawnAt(at));
            assertEquals("o", drawnAt(at), "The game's frame at " + at[0] + ", " + at[1] + " in the room");
            assertTrue(ring.size() > 0);
        }
        Set<String> corners = new HashSet<>();
        for (int[] at : EndPortalRing.CORNERS_IN_ROOM) {
            assertEquals("*", drawnAt(at), "The purple frame at " + at[0] + ", " + at[1] + " in the room");
            corners.add(at[0] + "," + at[1]);
        }
        assertEquals(4, corners.size());
        Set<String> all = new HashSet<>();
        for (int[] at : EndPortalRing.SIDES_IN_ROOM) {
            all.add(at[0] + "," + at[1]);
        }
        all.addAll(corners);
        assertEquals(16, all.size());
    }

    /** What jes's drawing has at a place in the portal room, whose ring starts 3 across and 8 along. */
    private static String drawnAt(int[] inRoom) {
        return String.valueOf(EndPortalRing.DRAWING.get(inRoom[1] - 8).charAt(inRoom[0] - 3));
    }

    /** The changes to the game's own code are declared, and each names a class that exists. */
    @Test
    void theChangesToTheGamesCodeAreDeclared() throws IOException {
        String declared = text("/themock.mixins.json");
        assertTrue(declared.contains("\"package\": \"io.github.jes5199.themock.mixin\""), "The changes are looked for in the wrong package");
        for (String change : new String[] {"EndPortalFrameBlockMixin", "PortalRoomMixin", "FlintAndSteelItemMixin"}) {
            assertTrue(declared.contains("\"" + change + "\""), change + " is not declared");
            assertTrue(Files.exists(Path.of("src/main/java/io/github/jes5199/themock/mixin/" + change + ".java")), change + " is declared and doesn't exist");
        }
        assertTrue(declared.replaceAll("\\s+", "").contains("\"defaultRequire\":1"), "A change that finds nothing to change should stop the game, not pass in silence");
        String mod = Files.readString(Path.of("src/main/templates/META-INF/neoforge.mods.toml"));
        assertTrue(mod.contains("\n[[mixins]]\nconfig=\"${mod_id}.mixins.json\""), "The mod doesn't tell the game about its changes");
    }

    @Test
    void thePurpleFrameHasItsFiles() throws IOException {
        String looks = text("/assets/themock/blockstates/mocker_portal_frame.json");
        for (String eye : new String[] {"false", "true"}) {
            for (String facing : new String[] {"north", "south", "east", "west"}) {
                assertTrue(looks.contains("\"eye=" + eye + ",facing=" + facing + "\""), "The frame has no look for eye=" + eye + ", facing=" + facing);
            }
        }
        assertTrue(text("/assets/themock/models/block/mocker_portal_frame.json").contains("minecraft:block/end_portal_frame\""), "The empty frame doesn't have a frame's shape");
        String filled = text("/assets/themock/models/block/mocker_portal_frame_filled.json");
        assertTrue(filled.contains("minecraft:block/end_portal_frame_filled") && filled.contains("themock:block/mocker_portal_frame_eye"), "The filled frame shows no eye of mocker");
        assertTrue(text("/assets/themock/items/mocker_portal_frame.json").contains("themock:block/mocker_portal_frame"), "The frame has no item model");
        assertTrue(text("/assets/themock/lang/en_us.json").contains("\"block.themock.mocker_portal_frame\": \"Mocker Portal Frame\""), "The frame has no name");
        for (String tag : new String[] {"dragon_immune", "blocks_motion_no_leaves", "features_cannot_replace"}) {
            String listed = text("/data/minecraft/tags/block/" + tag + ".json");
            assertTrue(listed.contains("\"themock:mocker_portal_frame\""), "The purple frame is missing from the tag " + tag);
            assertFalse(listed.contains("\"replace\""), "The tag " + tag + " would replace the game's own list");
        }
        for (String part : new String[] {"top", "side"}) {
            BufferedImage picture = image("/assets/themock/textures/block/mocker_portal_frame_" + part + ".png");
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    int colour = picture.getRGB(x, y);
                    assertEquals(255, colour >>> 24, "The frame's " + part + " has a hole at " + x + ", " + y);
                    assertTrue(((colour >> 16) & 0xFF) > ((colour >> 8) & 0xFF) && (colour & 0xFF) > ((colour >> 16) & 0xFF),
                            "The frame's " + part + " isn't purple at " + x + ", " + y);
                }
            }
        }
        BufferedImage eye = image("/assets/themock/textures/block/mocker_portal_frame_eye.png");
        for (int y = 4; y < 12; y++) {
            for (int x = 4; x < 12; x++) {
                assertEquals(255, eye.getRGB(x, y) >>> 24, "The eye in the frame has a hole at " + x + ", " + y);
            }
        }
    }

    private static String text(String path) throws IOException {
        try (InputStream in = EndPortalRingTest.class.getResourceAsStream(path)) {
            assertTrue(in != null, "Missing file " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static BufferedImage image(String path) throws IOException {
        try (InputStream in = EndPortalRingTest.class.getResourceAsStream(path)) {
            assertTrue(in != null, "Missing picture " + path);
            return ImageIO.read(in);
        }
    }
}
