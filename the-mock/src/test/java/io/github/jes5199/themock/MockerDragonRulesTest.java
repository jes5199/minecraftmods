package io.github.jes5199.themock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import io.github.jes5199.themock.MockerDragonRules.Stage;

/** jes's rules for the Mocker Dragon, and the files it needs, checked without the game. */
class MockerDragonRulesTest {
    /** "if you beat the Mocker Dragon you get two pearls, or a 10% chance to get three" */
    @Test
    void aBeatenDragonGivesTwoPearlsOrThreeOneTimeInTen() {
        assertEquals(2, MockerDragonRules.PEARLS);
        assertEquals(3, MockerDragonRules.pearls(0.0));
        assertEquals(3, MockerDragonRules.pearls(0.0999));
        assertEquals(2, MockerDragonRules.pearls(0.1));
        assertEquals(2, MockerDragonRules.pearls(0.5));
        assertEquals(2, MockerDragonRules.pearls(0.9999));
        int three = 0;
        for (int i = 0; i < 1000; i++) {
            int pearls = MockerDragonRules.pearls(i / 1000.0);
            assertTrue(pearls == 2 || pearls == 3, "A dragon gave " + pearls + " pearls");
            three += pearls == 3 ? 1 : 0;
        }
        assertEquals(100, three);
    }

    @Test
    void thereIsOneDragonAtATime() {
        assertTrue(MockerDragonRules.shouldAppear(Stage.WAITING), "No dragon appears in a new Mock");
        assertFalse(MockerDragonRules.shouldAppear(Stage.FIGHTING), "A second dragon appears while the first lives");
        assertFalse(MockerDragonRules.shouldAppear(Stage.BEATEN), "The dragon comes back without being called");
    }

    @Test
    void onlyABeatenDragonCanBeCalledBack() {
        assertTrue(MockerDragonRules.canBeCalledBack(Stage.BEATEN), "A beaten dragon can't be called back");
        assertFalse(MockerDragonRules.canBeCalledBack(Stage.FIGHTING), "A living dragon can be doubled");
        assertFalse(MockerDragonRules.canBeCalledBack(Stage.WAITING), "A dragon that is on its way can be called again");
    }

    @Test
    void theDragonIsCalledFromTheMiddle() {
        assertTrue(MockerDragonRules.nearMiddle(0, 0), "The middle isn't near the middle");
        assertTrue(MockerDragonRules.nearMiddle(8, 0) && MockerDragonRules.nearMiddle(0, -8), "8 blocks from the middle is too far");
        assertFalse(MockerDragonRules.nearMiddle(9, 0), "9 blocks from the middle is near enough");
        assertFalse(MockerDragonRules.nearMiddle(6, 6), "The corner of the square counts as near");
        assertFalse(MockerDragonRules.nearMiddle(2000000000, 2000000000), "A place very far away counts as near");
    }

    /** The skin covers the whole picture, so no part of the dragon can show a hole, and it is blue and purple. */
    @Test
    void theDragonHasItsOwnBlueAndPurpleSkin() throws IOException {
        BufferedImage skin = image("/assets/themock/textures/entity/mocker_dragon/mocker_dragon.png");
        BufferedImage eyes = image("/assets/themock/textures/entity/mocker_dragon/mocker_dragon_eyes.png");
        assertEquals(256, skin.getWidth());
        assertEquals(256, skin.getHeight());
        assertEquals(256, eyes.getWidth());
        assertEquals(256, eyes.getHeight());
        int glowing = 0;
        int blue = 0;
        int purple = 0;
        for (int y = 0; y < 256; y++) {
            for (int x = 0; x < 256; x++) {
                int colour = skin.getRGB(x, y);
                assertEquals(255, colour >>> 24, "The dragon's skin has a hole at " + x + ", " + y);
                int red = (colour >> 16) & 0xFF;
                int green = (colour >> 8) & 0xFF;
                int deep = colour & 0xFF;
                assertTrue(deep >= red && deep >= green, "The dragon's skin isn't blue or purple at " + x + ", " + y);
                purple += red > green ? 1 : 0;
                blue += red <= green ? 1 : 0;
                glowing += (eyes.getRGB(x, y) >>> 24) == 255 ? 1 : 0;
            }
        }
        assertTrue(blue > 5000 && purple > 5000, "The dragon should be both blue and purple: " + blue + " blue pixels and " + purple + " purple");
        assertEquals(16, glowing);
    }

    @Test
    void theDragonHasANameAndCannotEatTheMock() throws IOException {
        assertTrue(text("/assets/themock/lang/en_us.json").contains("\"entity.themock.mocker_dragon\": \"Mocker Dragon\""), "The dragon has no name");
        String immune = text("/data/minecraft/tags/block/dragon_immune.json");
        assertTrue(immune.contains("\"themock:mock_stone\""), "A dragon could fly through the Mock's islands and destroy them");
        assertTrue(immune.contains("\"themock:mock_portal\""), "A dragon could destroy the portal home");
        assertFalse(immune.contains("\"replace\""), "The tag would replace the game's own list of blocks dragons can't break");
        // In this version of the game a block only counts as land, for the record of heights that
        // dragons and others steer by, if it is in this tag.
        String land = text("/data/minecraft/tags/block/blocks_motion_no_leaves.json");
        assertTrue(land.contains("\"themock:mock_stone\""), "The game wouldn't count Mock Stone as land");
        assertFalse(land.contains("\"replace\""), "The tag would replace the game's own list of blocks that count as land");
    }

    /** jes's two recipes (21834), and the files an obsidian slab needs to look, drop and be mined like obsidian. */
    @Test
    void obsidianSlabsHaveTheirRecipesAndFiles() throws IOException {
        String slabs = text("/data/themock/recipe/obsidian_slab.json").replaceAll("\\s+", "");
        assertTrue(slabs.contains("\"pattern\":[\"###\"]") && slabs.contains("\"#\":\"minecraft:obsidian\""), "Slabs should be made from 3 obsidian in a row");
        assertTrue(slabs.contains("\"count\":6") && slabs.contains("\"id\":\"themock:obsidian_slab\""), "3 obsidian should make 6 obsidian slabs");
        String crying = text("/data/themock/recipe/crying_obsidian_from_slabs.json").replaceAll("\\s+", "");
        assertTrue(crying.contains("\"pattern\":[\"#\",\"#\",\"#\"]") && crying.contains("\"#\":\"themock:obsidian_slab\""), "Crying obsidian should be made from 3 slabs on top of each other");
        assertTrue(crying.contains("\"count\":1") && crying.contains("\"id\":\"minecraft:crying_obsidian\""), "3 slabs should make 1 crying obsidian");
        for (String tag : new String[] {"block/slabs", "item/slabs", "block/mineable/pickaxe", "block/needs_diamond_tool", "block/dragon_immune"}) {
            String listed = text("/data/minecraft/tags/" + tag + ".json");
            assertTrue(listed.contains("\"themock:obsidian_slab\""), "The obsidian slab is missing from the tag " + tag);
            assertFalse(listed.contains("\"replace\""), "The tag " + tag + " would replace the game's own list");
        }
        String looks = text("/assets/themock/blockstates/obsidian_slab.json");
        assertTrue(looks.contains("type=bottom") && looks.contains("type=top") && looks.contains("type=double"), "The slab needs a look for each of its three forms");
        assertTrue(text("/assets/themock/models/block/obsidian_slab.json").contains("minecraft:block/obsidian"), "The slab should use the game's obsidian picture");
        assertTrue(text("/assets/themock/models/block/obsidian_slab_top.json").contains("minecraft:block/slab_top"), "The upper slab has no shape");
        assertTrue(text("/assets/themock/items/obsidian_slab.json").contains("themock:block/obsidian_slab"), "The slab has no item model");
        assertTrue(text("/data/themock/loot_table/blocks/obsidian_slab.json").replaceAll("\\s+", "").contains("\"count\":2"), "A double slab should drop 2 slabs");
        assertTrue(text("/assets/themock/lang/en_us.json").contains("\"block.themock.obsidian_slab\": \"Obsidian Slab\""), "The slab has no name");
    }

    private static String text(String path) throws IOException {
        try (InputStream in = MockerDragonRulesTest.class.getResourceAsStream(path)) {
            assertTrue(in != null, "Missing file " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static BufferedImage image(String path) throws IOException {
        try (InputStream in = MockerDragonRulesTest.class.getResourceAsStream(path)) {
            assertTrue(in != null, "Missing picture " + path);
            return ImageIO.read(in);
        }
    }
}
