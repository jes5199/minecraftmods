package io.github.jes5199.themock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

/** The Mockerman's rules that can be checked without starting the game. */
class MockermanRulesTest {
    @Test
    void walksTwiceAsFastAsAnEnderman() {
        assertEquals(2 * MockermanRules.ENDERMAN_CALM_SPEED, MockermanRules.calmSpeed(), 1e-9);
        assertEquals(0.6, MockermanRules.calmSpeed(), 1e-6);
    }

    @Test
    void chasesTwiceAsFastAsAnEnderman() {
        double endermanChasing = MockermanRules.ENDERMAN_CALM_SPEED + MockermanRules.ENDERMAN_CHASE_BONUS;
        assertEquals(2 * endermanChasing, MockermanRules.chaseSpeed(), 1e-9);
        assertEquals(0.9, MockermanRules.chaseSpeed(), 1e-6);
    }

    @Test
    void theLootTableGivesAMockerPearlOneTimeInTen() throws IOException {
        String table = text("/data/themock/loot_table/entities/mockerman.json");
        assertEquals(0.1, MockermanRules.PEARL_CHANCE, 0.0);
        Matcher chance = Pattern.compile("\"type\":\\s*\"minecraft:random_chance\",\\s*\"chance\":\\s*([0-9.]+)").matcher(table);
        assertTrue(chance.find(), "The Mockerman's loot table has no random chance");
        assertEquals(MockermanRules.PEARL_CHANCE, Double.parseDouble(chance.group(1)), 0.0);
        assertEquals(1, count(table, "\"name\":"), "The Mockerman's loot table should name one item");
        assertTrue(table.contains("\"name\": \"themock:mocker_pearl\""), "The Mockerman's loot table doesn't give a Mocker pearl");
    }

    @Test
    void theMockermanIsBlue() throws IOException {
        BufferedImage skin = image("/assets/themock/textures/entity/mockerman/mockerman.png");
        assertEquals(64, skin.getWidth());
        assertEquals(32, skin.getHeight());
        long red = 0, green = 0, blue = 0, painted = 0;
        for (int y = 0; y < skin.getHeight(); y++) {
            for (int x = 0; x < skin.getWidth(); x++) {
                int argb = skin.getRGB(x, y);
                if ((argb >>> 24) == 0) {
                    continue;
                }
                painted++;
                red += (argb >> 16) & 0xFF;
                green += (argb >> 8) & 0xFF;
                blue += argb & 0xFF;
            }
        }
        // The body and limbs of the Enderman's shape cover a little under half of the picture.
        assertTrue(painted > 700, "Only " + painted + " pixels of the Mockerman are painted");
        assertTrue(blue > 2 * red && blue > 2 * green, "The Mockerman's colour adds up to red " + red + ", green " + green + ", blue " + blue);
    }

    @Test
    void theEyesAreOnTheFace() throws IOException {
        BufferedImage eyes = image("/assets/themock/textures/entity/mockerman/mockerman_eyes.png");
        assertEquals(64, eyes.getWidth());
        assertEquals(32, eyes.getHeight());
        int painted = 0;
        for (int y = 0; y < eyes.getHeight(); y++) {
            for (int x = 0; x < eyes.getWidth(); x++) {
                if ((eyes.getRGB(x, y) >>> 24) != 0) {
                    painted++;
                    // The front of the head is the 8 by 8 square that starts 8 across and 8 down.
                    assertTrue(x >= 8 && x < 16 && y >= 8 && y < 16, "There is an eye pixel off the face at " + x + ", " + y);
                }
            }
        }
        assertTrue(painted > 0, "The Mockerman has no eyes");
    }

    @Test
    void everyItemHasAModelAPictureAndAName() throws IOException {
        String names = text("/assets/themock/lang/en_us.json");
        for (String item : new String[] {"mocker_pearl", "mockerman_spawn_egg", "eye_of_mocker"}) {
            assertTrue(text("/assets/themock/items/" + item + ".json").contains("\"themock:item/" + item + "\""), item + " has no item model");
            assertTrue(text("/assets/themock/models/item/" + item + ".json").contains("\"themock:item/" + item + "\""), item + "'s model has no picture");
            BufferedImage picture = image("/assets/themock/textures/item/" + item + ".png");
            assertEquals(16, picture.getWidth());
            assertEquals(16, picture.getHeight());
            assertTrue(names.contains("\"item.themock." + item + "\""), item + " has no name");
        }
        assertTrue(names.contains("\"entity.themock.mockerman\": \"Mockerman\""), "The Mockerman has no name");
        assertTrue(names.contains("\"item.themock.mocker_pearl\": \"Mocker Pearl\""), "They're called Mocker pearls");
    }

    /** The game's eye of ender recipe is an ender pearl and blaze powder, in any arrangement. */
    @Test
    void theEyeOfMockerRecipeIsTheEyeOfEnderRecipeWithAMockerPearl() throws IOException {
        String recipe = text("/data/themock/recipe/eye_of_mocker.json").replaceAll("\\s+", "");
        assertEquals("{\"type\":\"minecraft:crafting_shapeless\",\"ingredients\":[\"themock:mocker_pearl\",\"minecraft:blaze_powder\"],"
                + "\"result\":{\"id\":\"themock:eye_of_mocker\"}}", recipe);
    }

    @Test
    void theMocksBlocksHaveTheirLooks() throws IOException {
        assertTrue(text("/assets/themock/items/mock_stone.json").contains("\"themock:block/mock_stone\""), "Mock Stone has no item model");
        assertTrue(text("/assets/themock/blockstates/mock_stone.json").contains("\"themock:block/mock_stone\""), "Mock Stone has no block model");
        assertTrue(text("/assets/themock/models/block/mock_stone.json").contains("\"themock:block/mock_stone\""), "Mock Stone's model has no picture");
        String portal = text("/assets/themock/blockstates/mock_portal.json");
        assertTrue(portal.contains("\"axis=x,") && portal.contains("\"axis=z,"), "The portal needs a look for each way it can face");
        for (String model : new String[] {"mock_portal_ns_0_0", "mock_portal_ew_1_2"}) {
            assertTrue(portal.contains("\"themock:block/" + model + "\""), "The portal doesn't use " + model);
            assertTrue(text("/assets/themock/models/block/" + model + ".json").contains("themock:block/mock_portal"), model + " has no picture");
        }
        BufferedImage stone = image("/assets/themock/textures/block/mock_stone.png");
        BufferedImage swirl = image("/assets/themock/textures/block/mock_portal_0_0.png");
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int rock = stone.getRGB(x, y);
                assertEquals(255, rock >>> 24, "Mock Stone is see-through at " + x + ", " + y);
                assertTrue(((rock >> 16) & 0xFF) > ((rock >> 8) & 0xFF) && (rock & 0xFF) > ((rock >> 8) & 0xFF), "Mock Stone isn't purple at " + x + ", " + y);
                int alpha = swirl.getRGB(x, y) >>> 24;
                assertTrue(alpha > 0 && alpha < 255, "The portal should be half see-through at " + x + ", " + y + ", and its alpha is " + alpha);
            }
        }
        String names = text("/assets/themock/lang/en_us.json");
        assertTrue(names.contains("\"block.themock.mock_stone\": \"Mock Stone\""), "Mock Stone has no name");
        assertTrue(names.contains("\"block.themock.mock_portal\": \"Mock Portal\""), "The portal has no name");
    }

    /** The files that make the dimension name each other correctly. */
    @Test
    void theMocksDimensionFilesAgree() throws IOException {
        String dimension = text("/data/themock/dimension/the_mock.json");
        assertTrue(dimension.contains("\"type\": \"themock:the_mock\""), "The dimension doesn't use the Mock's dimension type");
        assertTrue(dimension.contains("\"biome\": \"themock:the_mock\""), "The dimension doesn't use the Mock's biome");
        assertTrue(dimension.contains("\"settings\": \"themock:the_mock\""), "The dimension doesn't use the Mock's land");
        assertNotNull(MockermanRulesTest.class.getResource("/data/themock/dimension_type/the_mock.json"), "There is no dimension type");
        String land = text("/data/themock/worldgen/noise_settings/the_mock.json");
        assertTrue(land.contains("\"default_block\": \"themock:mock_stone\""), "The Mock's land isn't Mock Stone");
        assertTrue(land.contains("\"material_rule\": \"themock:the_mock\""), "The Mock's land uses another dimension's surface");
        assertTrue(text("/data/themock/worldgen/material_rule/the_mock.json").contains("themock:mock_stone"), "The Mock's surface isn't Mock Stone");
        assertTrue(text("/data/themock/worldgen/biome/the_mock.json").contains("\"type\": \"themock:mockerman\""), "Mockermen don't spawn in the Mock's biome");
        assertEquals("themock:the_mock", MockPortalRules.THE_MOCK);
    }

    /**
     * The game test server only has the Mock because a test-only file adds it to the world it
     * makes. That file must describe the same dimension that players get.
     */
    @Test
    void theTestWorldsMockIsTheRealOne() throws IOException {
        String real = text("/data/themock/dimension/the_mock.json").replaceAll("\\s+", "");
        String testWorld = Files.readString(Path.of("src/gametest/resources/data/minecraft/worldgen/world_preset/flat_all_dimensions.json")).replaceAll("\\s+", "");
        assertTrue(testWorld.contains("\"themock:the_mock\":" + real), "The test world's Mock is not the dimension in data/themock/dimension/the_mock.json");
        assertNull(MockermanRulesTest.class.getResource("/data/minecraft/worldgen/world_preset/flat_all_dimensions.json"),
                "The test-only world preset has ended up among the mod's own files");
    }

    private static int count(String text, String part) {
        int found = 0;
        for (int at = text.indexOf(part); at >= 0; at = text.indexOf(part, at + 1)) {
            found++;
        }
        return found;
    }

    private static String text(String path) throws IOException {
        try (InputStream in = MockermanRulesTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "There is no " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static BufferedImage image(String path) throws IOException {
        try (InputStream in = MockermanRulesTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "There is no " + path);
            BufferedImage image = ImageIO.read(in);
            assertNotNull(image, path + " is not a picture");
            return image;
        }
    }
}
