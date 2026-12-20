package io.github.jes5199.pistonbreaking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

/** Checks that everything the game reads from the jar is there and names our own pictures. */
class AssetsTest {
    private static final String[] HALVES = {"piston_back", "piston_front", "sticky_piston_front"};
    private static final String[] FACINGS = {"up", "down", "north", "south", "east", "west"};

    @Test
    void eachHalfHasALookForEveryWayItFacesAndAName() throws IOException {
        String names = text("/assets/pistonbreaking/lang/en_us.json");
        for (String half : HALVES) {
            String states = text("/assets/pistonbreaking/blockstates/" + half + ".json");
            for (String facing : FACINGS) {
                assertTrue(states.contains("\"facing=" + facing + "\""), half + " has no look facing " + facing);
            }
            assertTrue(states.contains("\"pistonbreaking:block/" + half + "\""), half + "'s block state doesn't use its model");
            assertTrue(text("/assets/pistonbreaking/items/" + half + ".json").contains("\"pistonbreaking:block/" + half + "\""), half + " has no item model");
            text("/assets/pistonbreaking/models/block/" + half + ".json");
            assertTrue(names.contains("\"block.pistonbreaking." + half + "\""), half + " has no name");
        }
    }

    @Test
    void theModelsUseOnlyThisModsOwnPictures() throws IOException {
        for (String half : HALVES) {
            String model = text("/assets/pistonbreaking/models/block/" + half + ".json");
            assertTrue(!model.contains("minecraft:"), half + "'s model uses something of the game's: " + model);
        }
        String[] pictures = {"piston_back_side", "piston_back_bottom", "piston_back_open", "piston_front_face", "sticky_piston_front_face",
            "piston_front_inner", "piston_front_plate_side", "piston_front_rod"};
        for (String picture : pictures) {
            BufferedImage image;
            try (InputStream in = AssetsTest.class.getResourceAsStream("/assets/pistonbreaking/textures/block/" + picture + ".png")) {
                assertTrue(in != null, "Missing picture: " + picture);
                image = ImageIO.read(in);
            }
            assertEquals(16, image.getWidth(), picture + " is the wrong size");
            assertEquals(16, image.getHeight(), picture + " is the wrong size");
        }
    }

    @Test
    void breakingAPistonGivesABackAndTheRightFront() throws IOException {
        String piston = text("/data/minecraft/loot_table/blocks/piston.json");
        String sticky = text("/data/minecraft/loot_table/blocks/sticky_piston.json");
        assertTrue(piston.contains("\"pistonbreaking:piston_back\"") && piston.contains("\"pistonbreaking:piston_front\"") && !piston.contains("\"minecraft:piston\""),
                "A piston doesn't break into a back and a front: " + piston);
        assertTrue(sticky.contains("\"pistonbreaking:piston_back\"") && sticky.contains("\"pistonbreaking:sticky_piston_front\"") && !sticky.contains("\"minecraft:sticky_piston\""),
                "A sticky piston doesn't break into a back and a sticky front: " + sticky);
        for (String half : HALVES) {
            assertTrue(text("/data/pistonbreaking/loot_table/blocks/" + half + ".json").contains("\"pistonbreaking:" + half + "\""), half + " doesn't drop itself");
        }
        String pickaxe = text("/data/minecraft/tags/block/mineable/pickaxe.json");
        for (String half : HALVES) {
            assertTrue(pickaxe.contains("\"pistonbreaking:" + half + "\""), half + " isn't quickest to break with a pickaxe");
        }
    }

    private static String text(String path) throws IOException {
        try (InputStream in = AssetsTest.class.getResourceAsStream(path)) {
            assertTrue(in != null, "Missing from the jar: " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
