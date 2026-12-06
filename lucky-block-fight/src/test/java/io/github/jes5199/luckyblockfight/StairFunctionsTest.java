package io.github.jes5199.luckyblockfight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

class StairFunctionsTest {
    private static String resource(String path) throws IOException {
        try (InputStream in = StairFunctionsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path + " is missing");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** The vanilla blocks that have extra stairs, without the "minecraft:" in front. */
    private static Set<String> stairBases() throws IOException {
        Set<String> bases = new HashSet<>();
        for (String line : resource("/luckyblockfight/extra_stair_bases.txt").split("\n")) {
            if (!line.isBlank()) {
                assertTrue(line.strip().startsWith("minecraft:"), line);
                bases.add(line.strip().substring("minecraft:".length()));
            }
        }
        // Guards the tests below against passing because the list didn't load.
        assertTrue(bases.size() > 300, "only " + bases.size() + " stair bases were read");
        assertTrue(bases.contains("obsidian"));
        return bases;
    }

    @Test
    void everyFunctionBelongsToStairsThatExist() throws IOException {
        Set<String> bases = stairBases();
        for (String base : StairFunctions.all().keySet()) {
            assertTrue(bases.contains(base), "there are no " + base + " stairs");
        }
    }

    @Test
    void everyFunctionIsUsedOnce() {
        Set<StairFunctions.Function> used = EnumSet.noneOf(StairFunctions.Function.class);
        for (StairFunctions.Function function : StairFunctions.all().values()) {
            assertTrue(used.add(function), function + " is given to two kinds of stairs");
        }
        Set<StairFunctions.Function> expected = EnumSet.allOf(StairFunctions.Function.class);
        expected.remove(StairFunctions.Function.NONE);
        assertEquals(expected, used);
    }

    @Test
    void knownStairs() {
        assertEquals(StairFunctions.Function.BOUNCE, StairFunctions.of("slime_block"));
        assertEquals(StairFunctions.Function.POWER, StairFunctions.of("redstone_block"));
        assertEquals(StairFunctions.Function.CRAFTING, StairFunctions.of("crafting_table"));
        assertEquals(StairFunctions.Function.MELT, StairFunctions.of("ice"));
        // Packed ice never melts in vanilla either.
        assertEquals(StairFunctions.Function.NONE, StairFunctions.of("packed_ice"));
        assertEquals(StairFunctions.Function.NONE, StairFunctions.of("obsidian"));
        assertEquals(StairFunctions.Function.NONE, StairFunctions.of("no_such_block"));
    }

    @Test
    void onlyTheFourTablesOpenScreens() {
        Set<StairFunctions.Function> screens = EnumSet.noneOf(StairFunctions.Function.class);
        for (StairFunctions.Function function : StairFunctions.Function.values()) {
            if (StairFunctions.opensScreen(function)) {
                screens.add(function);
            }
        }
        assertEquals(EnumSet.of(StairFunctions.Function.CRAFTING, StairFunctions.Function.LOOM,
                StairFunctions.Function.CARTOGRAPHY, StairFunctions.Function.SMITHING), screens);
        assertFalse(StairFunctions.opensScreen(StairFunctions.Function.NONE));
    }

    /** The block tags that carry a base block's function over to its stairs. */
    @Test
    void functionTagsNameStairsThatExist() throws IOException {
        Set<String> bases = stairBases();
        Pattern stairs = Pattern.compile("\"luckyblockfight:([a-z0-9_]+)_stairs\"");
        String[] tags = {"soul_fire_base_blocks", "soul_speed_blocks", "infiniburn_overworld", "infiniburn_end"};
        for (String tag : tags) {
            Matcher matcher = stairs.matcher(resource("/data/minecraft/tags/block/" + tag + ".json"));
            int found = 0;
            while (matcher.find()) {
                found++;
                assertTrue(bases.contains(matcher.group(1)), tag + " names " + matcher.group(1) + " stairs, which don't exist");
            }
            assertTrue(found > 0, tag + " names no stairs");
        }
    }
}
