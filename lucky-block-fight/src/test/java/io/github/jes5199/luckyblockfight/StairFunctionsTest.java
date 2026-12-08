package io.github.jes5199.luckyblockfight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Map;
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

    /** How many kinds of stairs have each function. Anything else in the table is a mistake. */
    @Test
    void everyFunctionBelongsToStairsThatExist() throws IOException {
        Map<StairFunctions.Function, Integer> counts = new EnumMap<>(StairFunctions.Function.class);
        for (String base : stairBases()) {
            counts.merge(StairFunctions.of(base), 1, Integer::sum);
        }
        Map<StairFunctions.Function, Integer> expected = new EnumMap<>(StairFunctions.Function.class);
        for (StairFunctions.Function function : StairFunctions.Function.values()) {
            expected.put(function, 1);
        }
        // Four stages of rust, waxed or not.
        expected.put(StairFunctions.Function.BULB, 8);
        // Stone and deepslate.
        expected.put(StairFunctions.Function.GLOW, 2);
        // Furnace, smoker, blast furnace.
        expected.put(StairFunctions.Function.FURNACE, 3);
        // A barrel, a plain shulker box and 16 colours of them.
        expected.put(StairFunctions.Function.STORAGE, 18);
        int withFunction = 0;
        for (Map.Entry<StairFunctions.Function, Integer> entry : expected.entrySet()) {
            withFunction += entry.getKey() == StairFunctions.Function.NONE ? 0 : entry.getValue();
        }
        expected.put(StairFunctions.Function.NONE, stairBases().size() - withFunction);
        assertEquals(expected, counts);
    }

    @Test
    void familiesAreMatchedByWholeWords() {
        assertEquals(StairFunctions.Function.BULB, StairFunctions.of("copper_bulb"));
        assertEquals(StairFunctions.Function.BULB, StairFunctions.of("waxed_oxidized_copper_bulb"));
        assertEquals(StairFunctions.Function.GLOW, StairFunctions.of("deepslate_redstone_ore"));
        assertEquals(StairFunctions.Function.NONE, StairFunctions.of("xcopper_bulb"));
        assertEquals(StairFunctions.Function.NONE, StairFunctions.of("copper_bulbs"));
        // Wet sponge is its own thing, not a kind of sponge.
        assertEquals(StairFunctions.Function.WET_SPONGE, StairFunctions.of("wet_sponge"));
        assertEquals(StairFunctions.Function.SPONGE, StairFunctions.of("sponge"));
    }

    @Test
    void targetPowerIsStrongestInTheMiddle() {
        assertEquals(15, StairFunctions.targetPower(0.5, 0.5, 1.0, 'z'));
        assertEquals(1, StairFunctions.targetPower(0.0, 0.5, 1.0, 'z'));
        assertEquals(1, StairFunctions.targetPower(1.0, 1.0, 1.0, 'z'));
        // A quarter of the way in from the edge is half strength, rounded up.
        assertEquals(8, StairFunctions.targetPower(0.25, 0.5, 0.0, 'z'));
        assertEquals(8, StairFunctions.targetPower(0.5, 0.75, 0.0, 'z'));
    }

    @Test
    void targetPowerIgnoresDepthIntoTheFaceThatWasHit() {
        assertEquals(15, StairFunctions.targetPower(0.0, 0.5, 0.5, 'x'));
        assertEquals(15, StairFunctions.targetPower(0.5, 1.0, 0.5, 'y'));
        assertEquals(1, StairFunctions.targetPower(0.5, 0.5, 0.0, 'x'));
        assertEquals(1, StairFunctions.targetPower(0.0, 0.5, 0.5, 'y'));
    }

    /** Every model a stair's blockstate file asks for is a file in the mod. */
    @Test
    void stairBlockstatesNameModelsThatExist() throws IOException {
        Pattern model = Pattern.compile("\"model\"\\s*:\\s*\"luckyblockfight:block/([a-z0-9_]+)\"");
        int checked = 0;
        for (String base : stairBases()) {
            String blockstate = resource("/assets/luckyblockfight/blockstates/" + base + "_stairs.json");
            Set<String> models = new HashSet<>();
            Matcher matcher = model.matcher(blockstate);
            while (matcher.find()) {
                models.add(matcher.group(1));
            }
            assertTrue(models.size() >= 3, base + " stairs name only " + models.size() + " models");
            for (String name : models) {
                assertNotNull(StairFunctionsTest.class.getResource("/assets/luckyblockfight/models/block/" + name + ".json"),
                        base + " stairs use the model " + name + ", which is missing");
                checked++;
            }
        }
        assertTrue(checked > 900, "only " + checked + " models were checked");
    }

    /** Lamps and bulbs look different lit, so their blockstate files choose by "lit". */
    @Test
    void lampsAndBulbsHaveLitLooks() throws IOException {
        for (String base : stairBases()) {
            StairFunctions.Function function = StairFunctions.of(base);
            String blockstate = resource("/assets/luckyblockfight/blockstates/" + base + "_stairs.json");
            boolean lit = function == StairFunctions.Function.LAMP || function == StairFunctions.Function.BULB;
            assertEquals(lit, blockstate.contains("lit=true"), base + " stairs");
            assertEquals(function == StairFunctions.Function.BULB, blockstate.contains("powered=true"), base + " stairs");
        }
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

    /** In this version of the game, only blocks listed here count as solid ground in its record of how high the land is. */
    @Test
    void theLuckyBlockIsListedAsSolidGround() throws IOException {
        String land = resource("/data/minecraft/tags/block/blocks_motion_no_leaves.json");
        assertTrue(land.contains("\"luckyblockfight:lucky_block\""), "The game wouldn't count a Lucky Block as solid ground");
        assertFalse(land.contains("\"replace\""), "The tag would replace the game's own list of solid blocks");
        assertFalse(land.contains("button"), "Buttons aren't solid ground");
    }
}
