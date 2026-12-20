package io.github.jes5199.pistonbreaking;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/** Checks that everything the game reads from the jar is there and names the game's piston pictures. */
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
    void theModelsUseTheGamesOwnPistonPictures() throws IOException {
        // The halves name the game's piston pictures, so they look like the game's piston. No
        // picture of the game's is copied into this mod. tools/render_preview.py checks in CI
        // that every name below is a picture the game has.
        Set<String> allowed = Set.of("minecraft:block/piston_side", "minecraft:block/piston_bottom", "minecraft:block/piston_inner",
                "minecraft:block/piston_top", "minecraft:block/piston_top_sticky");
        Pattern texture = Pattern.compile("\"(?:particle|side|bottom|inside|platform|unsticky)\"\\s*:\\s*\"([^\"]+)\"");
        for (String half : HALVES) {
            String model = text("/assets/pistonbreaking/models/block/" + half + ".json");
            Matcher m = texture.matcher(model);
            int found = 0;
            while (m.find()) {
                found++;
                assertTrue(allowed.contains(m.group(1)), half + "'s model names a picture that isn't one of the game's piston pictures: " + m.group(1));
            }
            assertTrue(found >= 2, half + "'s model names no pictures: " + model);
        }
        assertTrue(text("/assets/pistonbreaking/models/block/sticky_piston_front.json").contains("\"minecraft:block/piston_top_sticky\""),
                "The sticky front doesn't have the sticky face");
        assertTrue(AssetsTest.class.getResource("/assets/pistonbreaking/textures") == null, "This mod has pictures of its own again");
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
