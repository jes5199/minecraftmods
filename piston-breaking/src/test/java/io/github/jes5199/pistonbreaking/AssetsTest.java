package io.github.jes5199.pistonbreaking;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
        // The only pictures of the mod's own are the expanders' and the telescoping mark (EXPANDERS.md
        // D18), drawn by tools/make_expander_textures.py. CI runs it with --check, which also fails
        // on any other picture in the folder.
        String script = Files.readString(Path.of("tools/make_expander_textures.py"));
        for (String picture : OWN_PICTURES) {
            assertTrue(AssetsTest.class.getResource("/assets/pistonbreaking/textures/" + picture) != null, "Missing from the jar: " + picture);
            assertTrue(script.contains("\"" + picture + "\""), picture + " isn't drawn by tools/make_expander_textures.py");
        }
    }

    private static final String[] OWN_PICTURES = {"item/piston_expander.png", "item/bent_piston_expander.png", "block/telescoping_mark.png"};
    private static final String[] TELESCOPING = {"telescoping_piston", "sticky_telescoping_piston"};

    @Test
    void theTelescopingPistonsLookLikeTheGamesPistonsWithAMark() throws IOException {
        String names = text("/assets/pistonbreaking/lang/en_us.json");
        for (String piston : TELESCOPING) {
            String vanilla = piston.startsWith("sticky") ? "minecraft:block/sticky_piston" : "minecraft:block/piston";
            String states = text("/assets/pistonbreaking/blockstates/" + piston + ".json");
            for (String facing : FACINGS) {
                assertTrue(states.contains("\"facing\": \"" + facing + "\""), piston + " has no look facing " + facing);
            }
            assertTrue(states.contains("\"" + vanilla + "\""), piston + " doesn't use the game's model " + vanilla);
            assertTrue(states.contains("\"pistonbreaking:block/telescoping_mark\""), piston + " has no mark");
            String item = text("/assets/pistonbreaking/items/" + piston + ".json");
            assertTrue(item.contains("\"" + vanilla + "_inventory\"") && item.contains("\"pistonbreaking:block/telescoping_mark_inventory\""), piston + "'s item doesn't look like the game's with a mark");
            assertTrue(names.contains("\"block.pistonbreaking." + piston + "\""), piston + " has no name");
        }
        for (String expander : new String[] {"piston_expander", "bent_piston_expander"}) {
            assertTrue(text("/assets/pistonbreaking/items/" + expander + ".json").contains("\"pistonbreaking:item/" + expander + "\""), expander + " has no item model");
            assertTrue(text("/assets/pistonbreaking/models/item/" + expander + ".json").contains("\"pistonbreaking:item/" + expander + "\""), expander + "'s model doesn't use its picture");
            assertTrue(names.contains("\"item.pistonbreaking." + expander + "\""), expander + " has no name");
        }
        for (String problem : new String[] {"too_long", "bend_not_at_right_angles", "crosses_itself", "through_base"}) {
            assertTrue(names.contains("\"message.pistonbreaking.refused." + problem + "\""), "No message for " + problem);
        }
    }

    /** D8 (revised): a telescoping piston falls apart in code, TelescopingPistonBlock.getDrops, so it has no loot table that could drop something as well. */
    @Test
    void aTelescopingPistonHasNoLootTableOfItsOwn() throws IOException {
        String pickaxe = text("/data/minecraft/tags/block/mineable/pickaxe.json");
        for (String piston : TELESCOPING) {
            assertTrue(AssetsTest.class.getResource("/data/pistonbreaking/loot_table/blocks/" + piston + ".json") == null,
                    piston + " has a loot table, so two things would make its drops (D8)");
            assertTrue(pickaxe.contains("\"pistonbreaking:" + piston + "\""), piston + " isn't quickest to break with a pickaxe");
        }
        // The control: the search above finds loot tables that are there.
        assertTrue(AssetsTest.class.getResource("/data/pistonbreaking/loot_table/blocks/piston_back.json") != null, "The control: no loot table found for the back");
    }

    /** D22: the loose expanders drop their own items, look like the shaft and the elbow, and have names. */
    @Test
    void looseExpandersDropThemselvesAndLookLikeTheShaft() throws IOException {
        String names = text("/assets/pistonbreaking/lang/en_us.json");
        String axe = text("/data/minecraft/tags/block/mineable/axe.json");
        String[][] loose = {{"loose_expander", "piston_expander", "pistonbreaking:block/expander_shaft"},
                {"loose_bent_expander", "bent_piston_expander", "pistonbreaking:block/expander_rod_half"}};
        for (String[] l : loose) {
            String loot = text("/data/pistonbreaking/loot_table/blocks/" + l[0] + ".json");
            assertTrue(loot.contains("\"name\": \"pistonbreaking:" + l[1] + "\""), l[0] + " doesn't drop " + l[1] + ": " + loot);
            assertTrue(text("/assets/pistonbreaking/blockstates/" + l[0] + ".json").contains("\"" + l[2] + "\""), l[0] + " doesn't look like " + l[2]);
            assertTrue(names.contains("\"block.pistonbreaking." + l[0] + "\""), l[0] + " has no name");
            assertTrue(axe.contains("\"pistonbreaking:" + l[0] + "\""), l[0] + " isn't quickest to break with an axe");
        }
        String bent = text("/assets/pistonbreaking/blockstates/loose_bent_expander.json");
        for (String facing : FACINGS) {
            assertTrue(bent.contains("\"back\": \"" + facing + "\"") && bent.contains("\"front\": \"" + facing + "\""), "The loose bent expander has no look for an end " + facing);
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

    private static final String[] PARTS = {"telescoping_head", "sticky_telescoping_head", "expander_shaft", "expander_elbow"};

    /** EXPANDERS.md D8, D16, D18: the unfolded blocks have a look, a name, no drop of their own, and name only the game's piston pictures. */
    @Test
    void theUnfoldedBlocksLookLikeTheGamesPistonArm() throws IOException {
        String names = text("/assets/pistonbreaking/lang/en_us.json");
        String pickaxe = text("/data/minecraft/tags/block/mineable/pickaxe.json");
        Set<String> allowed = Set.of("minecraft:block/piston_side", "minecraft:block/piston_bottom", "minecraft:block/piston_top", "minecraft:block/piston_top_sticky");
        Pattern texture = Pattern.compile("\"(?:particle|side|end|platform|unsticky)\"\\s*:\\s*\"([^\"]+)\"");
        Pattern model = Pattern.compile("\"model\"\\s*:\\s*\"pistonbreaking:block/([a-z_]+)\"");
        for (String part : PARTS) {
            String states = text("/assets/pistonbreaking/blockstates/" + part + ".json");
            Matcher used = model.matcher(states);
            int models = 0;
            while (used.find()) {
                models++;
                String json = text("/assets/pistonbreaking/models/block/" + used.group(1) + ".json");
                Matcher m = texture.matcher(json);
                while (m.find()) {
                    assertTrue(allowed.contains(m.group(1)), used.group(1) + " names a picture that isn't one of the game's piston pictures: " + m.group(1));
                }
            }
            assertTrue(models > 0, part + "'s block state names no model of the mod's");
            assertTrue(names.contains("\"block.pistonbreaking." + part + "\""), part + " has no name");
            assertTrue(pickaxe.contains("\"pistonbreaking:" + part + "\""), part + " isn't quickest to break with a pickaxe");
            assertTrue(AssetsTest.class.getResource("/data/pistonbreaking/loot_table/blocks/" + part + ".json") == null, part + " has a loot table, against D8");
        }
        for (String head : new String[] {"telescoping_head", "sticky_telescoping_head"}) {
            String states = text("/assets/pistonbreaking/blockstates/" + head + ".json");
            for (String facing : FACINGS) {
                assertTrue(states.contains("\"facing\": \"" + facing + "\"") && states.contains("\"back\": \"" + facing + "\""), head + " has no look facing or backing " + facing);
            }
        }
    }

    /** Every message and tooltip the code names in full has words in the lang file. Names built from a prefix ("...refused.", "...direction.") are left out. */
    @Test
    void everyMessageTheCodeNamesHasWords() throws IOException {
        String names = text("/assets/pistonbreaking/lang/en_us.json");
        Pattern key = Pattern.compile("\"((?:message|tooltip)\\.pistonbreaking\\.[a-z0-9_.]*[a-z0-9_])\"");
        int found = 0;
        try (java.util.stream.Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                Matcher m = key.matcher(Files.readString(file));
                while (m.find()) {
                    found++;
                    assertTrue(names.contains("\"" + m.group(1) + "\":"), file.getFileName() + " names " + m.group(1) + ", which the lang file doesn't have");
                }
            }
        }
        // The control: the search finds the messages it is there for.
        assertTrue(found >= 10, "Found only " + found + " message names in src/main/java");
    }

    private static String text(String path) throws IOException {
        try (InputStream in = AssetsTest.class.getResourceAsStream(path)) {
            assertTrue(in != null, "Missing from the jar: " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
