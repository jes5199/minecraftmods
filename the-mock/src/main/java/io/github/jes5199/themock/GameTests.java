package io.github.jes5199.themock;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.Vec3i;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.player.Player;
import java.util.ArrayList;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.util.RandomSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Tests that run inside a real server, started with {@code gradlew runGameTestServer}. They check
 * jes's rules for the Mockerman against a real Enderman standing next to it.
 *
 * <p>To add a test, write a method that takes a {@link GameTestHelper} and add a line for it to
 * the list at the top. Every test gets its own empty space of {@value #SIZE} blocks a side, with
 * positions counted from 0 at one corner, and must end by calling {@code succeed()}. A test that
 * never does fails when its time is up. The game only looks for these tests on a test server.
 */
public final class GameTests {
    /** How wide, deep and tall each test's space is. tools/make_empty_structure.py writes it. */
    public static final int SIZE = 9;
    /** A test fails if it hasn't succeeded after this many ticks, unless it asks for more. 20 ticks are one second. */
    private static final int MAX_TICKS = 100;

    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, TheMock.MODID);
    /** Each test's name and how many ticks it may take. */
    private static final Map<String, Integer> TESTS = new LinkedHashMap<>();

    static {
        test("mockerman_is_twice_as_fast_as_an_enderman", GameTests::mockermanIsTwiceAsFastAsAnEnderman);
        test("mockerman_cannot_teleport", GameTests::mockermanCannotTeleport);
        test("mockerman_stays_put_in_water", 300, GameTests::mockermanStaysPutInWater);
        test("arrows_hurt_a_mockerman", GameTests::arrowsHurtAMockerman);
        test("one_mockerman_in_ten_drops_a_mocker_pearl", GameTests::oneMockermanInTenDropsAMockerPearl);
        test("spawn_egg_holds_a_mockerman", GameTests::spawnEggHoldsAMockerman);
        test("eye_of_mocker_is_crafted_like_an_eye_of_ender", GameTests::eyeOfMockerIsCraftedLikeAnEyeOfEnder);
        test("a_mocker_pearl_lights_a_correct_frame", GameTests::aMockerPearlLightsACorrectFrame);
        test("plain_obsidian_where_crying_is_required_does_not_light", GameTests::plainObsidianWhereCryingIsRequiredDoesNotLight);
        test("the_portal_goes_out_when_its_frame_breaks", GameTests::thePortalGoesOutWhenItsFrameBreaks);
        test("a_frame_in_the_nether_does_not_light", GameTests::aFrameInTheNetherDoesNotLight);
        test("the_mock_is_made_of_mock_stone_and_home_to_mockermen", GameTests::theMockIsMadeOfMockStoneAndHomeToMockermen);
        // The test server runs ticks as fast as it can, and the Mock's land takes real time to make.
        test("the_portal_leads_to_the_mock_and_back", 12000, helper -> thePortalLeadsToTheMockAndBack(helper, false));
        test("obsidian_slabs_are_crafted_and_three_make_crying_obsidian", GameTests::obsidianSlabsAreCraftedAndThreeMakeCryingObsidian);
        test("flint_and_steel_lights_a_correct_frame_too", GameTests::flintAndSteelLightsACorrectFrameToo);
        test("a_frame_lying_flat_lights_too", GameTests::aFrameLyingFlatLightsToo);
        test("a_flat_portal_leads_to_the_mock_and_back", 12000, helper -> thePortalLeadsToTheMockAndBack(helper, true));
        test("the_end_portal_needs_four_eyes_of_mocker_as_well", GameTests::theEndPortalNeedsFourEyesOfMockerAsWell);
        test("strongholds_are_built_with_purple_corner_frames", GameTests::strongholdsAreBuiltWithPurpleCornerFrames);
        test("a_beaten_mocker_dragon_drops_two_pearls_and_one_in_ten_a_third", 12000, GameTests::aBeatenMockerDragonDropsTwoPearlsAndOneInTenAThird);
        test("pearls_hang_in_the_air_when_a_dragon_dies_over_nothing", 12000, GameTests::pearlsHangInTheAirWhenADragonDiesOverNothing);
        test("one_mocker_dragon_waits_in_the_middle_and_can_be_called_back", 12000, GameTests::oneMockerDragonWaitsInTheMiddleAndCanBeCalledBack);
    }

    private GameTests() {
    }

    private static void test(String name, Consumer<GameTestHelper> body) {
        test(name, MAX_TICKS, body);
    }

    private static void test(String name, int maxTicks, Consumer<GameTestHelper> body) {
        if (TESTS.put(name, maxTicks) != null) {
            throw new IllegalStateException("Two game tests are called " + name);
        }
        FUNCTIONS.register(name, () -> helper -> {
            // CI reads these lines to list the tests that ran. The server itself only prints a count.
            TheMock.LOGGER.info("Game test {} started", id(name));
            body.accept(helper);
        });
    }

    public static void register(IEventBus modBus) {
        FUNCTIONS.register(modBus);
        modBus.addListener(GameTests::onRegisterGameTests);
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(TheMock.MODID, name);
    }

    private static void onRegisterGameTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(id("default"));
        Identifier structure = id("gametest_empty");
        for (Map.Entry<String, Integer> test : TESTS.entrySet()) {
            String name = test.getKey();
            ResourceKey<Consumer<GameTestHelper>> function = ResourceKey.create(Registries.TEST_FUNCTION, id(name));
            event.registerTest(id(name), new FunctionGameTestInstance(function, new TestData<>(environment, structure, test.getValue(), 0, true)));
        }
        // CI compares this number with how many tests started and how many the server says passed.
        TheMock.LOGGER.info("Registered {} game tests", TESTS.size());
    }

    // What tests share

    /** A stone floor across the bottom of the test's space. Mobs stand on the level above it, at height 1. */
    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
    }

    private static double speed(LivingEntity mob) {
        return mob.getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    private static boolean same(double a, double b) {
        return Math.abs(a - b) < 1e-6;
    }

    /** Whether the mob is still in the column of blocks above this spot. */
    private static boolean isOver(GameTestHelper helper, Entity mob, BlockPos spot) {
        BlockPos absolute = helper.absolutePos(spot);
        return mob.blockPosition().getX() == absolute.getX() && mob.blockPosition().getZ() == absolute.getZ();
    }

    /** A glass tube three blocks tall around this spot, with a lid, and water in the bottom. */
    private static void waterCell(GameTestHelper helper, BlockPos feet) {
        for (int up = 0; up < 3; up++) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                helper.setBlock(feet.above(up).relative(side), Blocks.GLASS);
            }
        }
        helper.setBlock(feet.above(3), Blocks.GLASS);
        helper.setBlock(feet, Blocks.WATER);
    }

    /**
     * Builds a frame in a level, at real positions. Where jes's drawing allows plain obsidian it
     * uses plain obsidian, unless asked for crying obsidian all round.
     */
    private static MockPortals.Frame frame(Level level, BlockPos corner, Direction across, boolean allCrying) {
        return frame(level, new MockPortals.Frame(corner, across), allCrying);
    }

    /** The same for any frame, one lying flat included. */
    private static MockPortals.Frame frame(Level level, MockPortals.Frame frame, boolean allCrying) {
        for (int[] place : PortalFrame.frameCells()) {
            boolean crying = allCrying || PortalFrame.mustBeCrying(place[0], place[1]);
            level.setBlock(frame.at(place[0], place[1]), (crying ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN).defaultBlockState(), Block.UPDATE_ALL);
        }
        return frame;
    }

    /** A frame lying flat, at a place in the test's own space. */
    private static MockPortals.Frame flatFrame(GameTestHelper helper, BlockPos corner, Direction across, Direction up) {
        return frame(helper.getLevel(), new MockPortals.Frame(helper.absolutePos(corner), across, up), false);
    }

    /** The same, at a place in the test's own space. */
    private static MockPortals.Frame frame(GameTestHelper helper, BlockPos corner, Direction across, boolean allCrying) {
        return frame(helper.getLevel(), helper.absolutePos(corner), across, allCrying);
    }

    /**
     * "it looks like one big pattern" (jes, 22092): what is wrong with the pieces of the pattern a
     * lit portal's six blocks show, or null if each shows its own piece and neighbours fit.
     */
    private static String wrongWithThePattern(Level level, MockPortals.Frame frame) {
        java.util.Set<String> pieces = new java.util.HashSet<>();
        for (int[] place : PortalFrame.openingCells()) {
            BlockPos pos = frame.at(place[0], place[1]);
            BlockState state = level.getBlockState(pos);
            if (!state.is(TheMock.MOCK_PORTAL.get())) {
                return "no portal block at " + pos.toShortString();
            }
            int row = state.getValue(MockPortalBlock.ROW);
            pieces.add(state.getValue(MockPortalBlock.COLUMN) + "," + row);
            if (state.getValue(MockPortalBlock.TURNED) != frame.turned()) {
                return "the block at " + pos.toShortString() + " has the long side of its opening the wrong way round";
            }
            // The way the rows of the pattern follow each other: downwards in a portal that
            // stands, and along the long side of the opening in one that lies flat.
            Direction onward = !frame.flat() ? Direction.DOWN : frame.turned() ? Direction.EAST : Direction.SOUTH;
            BlockState under = level.getBlockState(pos.relative(onward));
            if (under.is(TheMock.MOCK_PORTAL.get()) && under.getValue(MockPortalBlock.ROW) != (row + 1) % 3) {
                return "the block " + onward + " of " + pos.toShortString() + " shows row " + under.getValue(MockPortalBlock.ROW) + " after row " + row;
            }
        }
        return pieces.size() == 6 ? null : "the six blocks show only " + pieces.size() + " different pieces: " + pieces;
    }

    private static int portalBlocks(Level level, MockPortals.Frame frame) {
        int found = 0;
        for (int[] place : PortalFrame.openingCells()) {
            if (level.getBlockState(frame.at(place[0], place[1])).is(TheMock.MOCK_PORTAL.get())) {
                found++;
            }
        }
        return found;
    }

    /** A player uses one Mocker pearl on a block. Returns how many pearls are left in the hand: 0 if it was used up. */
    private static int usePearlOn(GameTestHelper helper, BlockPos absolute) {
        FakePlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        ItemStack pearl = new ItemStack(TheMock.MOCKER_PEARL.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, pearl);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
        InteractionResult result = pearl.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        int left = player.getItemInHand(InteractionHand.MAIN_HAND).getCount();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertTrue(result.consumesAction() == (left == 0), "Using a pearl gave " + result + " and left " + left + " in the hand");
        return left;
    }

    // The tests

    /**
     * A frame as jes drew it lights when a Mocker pearl is used on it, and the pearl is used up:
     * with plain obsidian wherever the drawing allows it, with crying obsidian all round, facing
     * the other way so that it is the mirror image, and turned a quarter turn.
     */
    private static void aMockerPearlLightsACorrectFrame(GameTestHelper helper) {
        floor(helper);
        ServerLevel level = helper.getLevel();
        MockPortals.Frame plain = frame(helper, new BlockPos(1, 1, 1), Direction.EAST, false);
        MockPortals.Frame crying = frame(helper, new BlockPos(6, 1, 4), Direction.WEST, true);
        MockPortals.Frame turned = frame(helper, new BlockPos(8, 1, 5), Direction.NORTH, false);

        helper.assertTrue(portalBlocks(level, plain) == 0, "A frame was lit before anyone used a pearl on it");
        helper.assertTrue(usePearlOn(helper, plain.at(0, 0)) == 0, "Lighting a frame didn't use up the pearl");
        helper.assertTrue(portalBlocks(level, plain) == 6, "A correct frame has " + portalBlocks(level, plain) + " portal blocks, not 6");
        helper.assertTrue(wrongWithThePattern(level, plain) == null, "The lit portal isn't one big pattern: " + wrongWithThePattern(level, plain));
        helper.assertTrue(level.getBlockState(plain.at(1, 1)).getValue(MockPortalBlock.AXIS) == Direction.Axis.X, "A portal running east to west doesn't know it");

        // Used on a block at the far side of the frame this time.
        helper.assertTrue(usePearlOn(helper, crying.at(3, 4)) == 0, "Lighting a frame of all crying obsidian didn't use up the pearl");
        helper.assertTrue(portalBlocks(level, crying) == 6, "A frame of all crying obsidian, facing the other way, has " + portalBlocks(level, crying) + " portal blocks");
        helper.assertTrue(wrongWithThePattern(level, crying) == null, "The lit portal facing the other way isn't one big pattern: " + wrongWithThePattern(level, crying));

        helper.assertTrue(usePearlOn(helper, turned.at(2, 0)) == 0, "Lighting a frame turned a quarter turn didn't use up the pearl");
        helper.assertTrue(portalBlocks(level, turned) == 6, "A frame turned a quarter turn has " + portalBlocks(level, turned) + " portal blocks");
        helper.assertTrue(level.getBlockState(turned.at(1, 1)).getValue(MockPortalBlock.AXIS) == Direction.Axis.Z, "A portal running north to south doesn't know it");

        // A pearl used on a lit frame, or on a rock, is kept.
        helper.assertTrue(usePearlOn(helper, plain.at(0, 0)) == 1, "A pearl used on a frame that is already lit was used up");
        helper.assertTrue(usePearlOn(helper, helper.absolutePos(new BlockPos(0, 0, 8))) == 1, "A pearl used on stone was used up");
        helper.succeed();
    }

    /**
     * "the 0s must be crying obsidian". Each of the 8 places that must be crying obsidian is
     * tried with plain obsidian in it, and the frame doesn't light. Put right, the same frame does.
     */
    private static void plainObsidianWhereCryingIsRequiredDoesNotLight(GameTestHelper helper) {
        floor(helper);
        ServerLevel level = helper.getLevel();
        MockPortals.Frame frame = frame(helper, new BlockPos(2, 1, 4), Direction.EAST, false);
        int tried = 0;
        for (int[] place : PortalFrame.frameCells()) {
            if (!PortalFrame.mustBeCrying(place[0], place[1])) {
                continue;
            }
            tried++;
            BlockPos wrong = frame.at(place[0], place[1]);
            level.setBlock(wrong, Blocks.OBSIDIAN.defaultBlockState(), Block.UPDATE_ALL);
            // The pearl is used on a different block of the frame each time, never the wrong one itself.
            BlockPos used = place[0] == 0 && place[1] == 2 ? frame.at(3, 2) : frame.at(0, 2);
            String where = "plain obsidian " + (place[0] + 1) + " across and " + (place[1] + 1) + " up";
            helper.assertTrue(usePearlOn(helper, used) == 1, "A pearl was used up on a frame with " + where);
            helper.assertTrue(portalBlocks(level, frame) == 0, "A frame with " + where + " lit");
            helper.assertTrue(usePearlOn(helper, wrong) == 1 && portalBlocks(level, frame) == 0, "A frame with " + where + " lit when the pearl was used on that block");
            level.setBlock(wrong, Blocks.CRYING_OBSIDIAN.defaultBlockState(), Block.UPDATE_ALL);
        }
        helper.assertTrue(tried == 8, tried + " places were tried, not the 8 that must be crying obsidian");

        level.setBlock(frame.at(1, 2), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertTrue(usePearlOn(helper, frame.at(0, 0)) == 1 && portalBlocks(level, frame) == 0, "A frame with a stone in its opening lit");
        level.setBlock(frame.at(1, 2), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);

        level.setBlock(frame.at(2, 0), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertTrue(usePearlOn(helper, frame.at(0, 0)) == 1 && portalBlocks(level, frame) == 0, "A frame with a block missing lit");
        level.setBlock(frame.at(2, 0), Blocks.OBSIDIAN.defaultBlockState(), Block.UPDATE_ALL);

        helper.assertTrue(usePearlOn(helper, frame.at(0, 0)) == 0 && portalBlocks(level, frame) == 6,
                "The frame put right didn't light, so this test proves nothing: it has " + portalBlocks(level, frame) + " portal blocks");
        helper.succeed();
    }

    /** Breaking any block of a lit frame puts the whole portal out, as with a Nether portal. */
    private static void thePortalGoesOutWhenItsFrameBreaks(GameTestHelper helper) {
        floor(helper);
        ServerLevel level = helper.getLevel();
        MockPortals.Frame frame = frame(helper, new BlockPos(2, 1, 4), Direction.EAST, false);
        helper.assertTrue(usePearlOn(helper, frame.at(0, 0)) == 0 && portalBlocks(level, frame) == 6, "The frame didn't light");
        level.setBlock(frame.at(3, 3), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        helper.startSequence().thenIdle(2).thenExecute(() ->
                helper.assertTrue(portalBlocks(level, frame) == 0, "With a frame block gone, " + portalBlocks(level, frame) + " portal blocks are still lit")).thenSucceed();
    }

    /**
     * "Mocker portal should only work in the Sift", and until the Sift exists, the Overworld. The
     * same frame that lights here is built in the Nether, where it doesn't.
     */
    private static void aFrameInTheNetherDoesNotLight(GameTestHelper helper) {
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        helper.assertTrue(nether != null, "There is no Nether to test in");
        helper.assertTrue(MockPortalRules.PORTAL_WORKS_IN.equals(MockPortals.dimension(helper.getLevel())),
                "The tests run in " + MockPortals.dimension(helper.getLevel()) + ", and portals are made in " + MockPortalRules.PORTAL_WORKS_IN);
        // Above the Nether's roof, where nothing is in the way.
        MockPortals.Frame frame = frame(nether, new BlockPos(0, 200, 0), Direction.EAST, false);
        try {
            helper.assertTrue(MockPortals.frameAround(nether, frame.at(0, 0)).isPresent(), "The frame built in the Nether isn't a correct frame, so this test proves nothing");
            helper.assertFalse(MockPortals.light(nether, frame.at(0, 0)), "A frame in the Nether lit");
            helper.assertTrue(portalBlocks(nether, frame) == 0, "A frame in the Nether has " + portalBlocks(nether, frame) + " portal blocks");
        } finally {
            for (int[] place : PortalFrame.frameCells()) {
                nether.setBlock(frame.at(place[0], place[1]), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        helper.succeed();
    }

    /** The monsters a place's biome asks for. */
    private static List<String> monstersOf(ServerLevel level, BlockPos pos) {
        return level.environmentAttributes().getValue(EnvironmentAttributes.NATURAL_MOB_SPAWNS, pos)
                .getMobsInCategory(MobCategory.MONSTER).unwrap().stream().map(entry -> entry.value().type().getDescriptionId()).toList();
    }

    private static String describe(ServerLevel level, Entity entity) {
        if (entity == null) {
            return "nowhere to be found";
        }
        BlockPos at = entity.blockPosition();
        return "at " + entity.position() + " in " + level.getBlockState(at).getBlock() + " on " + level.getBlockState(at.below()).getBlock()
                + ", alive " + entity.isAlive() + ", aged " + entity.tickCount + " ticks, portal wait " + entity.getPortalCooldown()
                + ", in a ticking place " + level.isPositionEntityTicking(at);
    }

    private static ServerLevel theMock(GameTestHelper helper) {
        ServerLevel mock = helper.getLevel().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(MockPortalRules.THE_MOCK)));
        helper.assertTrue(mock != null, "There is no dimension called " + MockPortalRules.THE_MOCK);
        return mock;
    }

    /**
     * The Mock is there, its land is Mock Stone and nothing else, and its biome asks for
     * Mockermen. This looks at a patch 64 blocks square around the middle of the Mock.
     */
    private static void theMockIsMadeOfMockStoneAndHomeToMockermen(GameTestHelper helper) {
        ServerLevel mock = theMock(helper);
        int stone = 0;
        int air = 0;
        String other = null;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = -32; x < 32; x += 4) {
            for (int z = -32; z < 32; z += 4) {
                for (int y = mock.getMinY(); y < mock.getMinY() + mock.getHeight(); y++) {
                    BlockState state = mock.getBlockState(at.set(x, y, z));
                    if (state.is(TheMock.MOCK_STONE.get())) {
                        stone++;
                    } else if (state.isAir()) {
                        air++;
                    } else if (other == null) {
                        other = state + " at " + at.toShortString();
                    }
                }
            }
        }
        TheMock.LOGGER.info("The Mock near its middle: {} Mock Stone and {} air in the columns looked at", stone, air);
        helper.assertTrue(stone > 100, "Only " + stone + " blocks of Mock Stone were found near the middle of the Mock");
        helper.assertTrue(air > stone, "The Mock isn't islands in the air: " + stone + " Mock Stone and " + air + " air");
        helper.assertTrue(other == null, "The Mock has something that isn't Mock Stone: " + other);

        List<String> monsters = monstersOf(mock, new BlockPos(0, 100, 0));
        helper.assertTrue(monsters.equals(List.of("entity.themock.mockerman")), "The monsters that spawn in the Mock are " + monsters);
        List<String> here = monstersOf(helper.getLevel(), helper.absolutePos(new BlockPos(0, 1, 0)));
        helper.assertFalse(here.contains("entity.themock.mockerman"), "Mockermen spawn in the Overworld too: " + here);
        helper.succeed();
    }

    /**
     * A pig walks into a lit portal. It comes out in the Mock, in a portal built for it on a floor
     * of Mock Stone. Sent through that one, it comes back out of the portal it first went into.
     */
    private static void thePortalLeadsToTheMockAndBack(GameTestHelper helper, boolean flat) {
        floor(helper);
        ServerLevel here = helper.getLevel();
        ServerLevel mock = theMock(helper);
        // "also we want horizontal portals to work!" (jes, 22096): the same journey through a frame lying on the floor.
        MockPortals.Frame frame = flat ? flatFrame(helper, new BlockPos(2, 1, 6), Direction.EAST, Direction.NORTH)
                : frame(helper, new BlockPos(2, 1, 4), Direction.EAST, false);
        helper.assertTrue(usePearlOn(helper, frame.at(0, 0)) == 0 && portalBlocks(here, frame) == 6, "The frame didn't light");
        BlockPos entrance = frame.at(1, 1);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, entrance.subtract(helper.absolutePos(BlockPos.ZERO)));
        pig.setPersistenceRequired();
        UUID id = pig.getUUID();

        // 0: on its way to the Mock. 1: on its way back. 2: back.
        int[] stage = {0};
        int[] ticks = {0};
        helper.onEachTick(() -> {
            ticks[0]++;
            if (stage[0] == 0 && mock.getEntity(id) instanceof Pig arrived) {
                BlockPos at = arrived.blockPosition();
                helper.assertTrue(mock.getBlockState(at).is(TheMock.MOCK_PORTAL.get()), "The pig arrived in the Mock at " + at.toShortString() + ", which isn't in a portal");
                helper.assertTrue(at.getX() == entrance.getX() && at.getZ() == entrance.getZ(),
                        "The pig went in at " + entrance.toShortString() + " and arrived in the Mock at " + at.toShortString());
                int portal = 0;
                int floor = 0;
                for (BlockPos near : BlockPos.betweenClosed(at.offset(-3, -2, -3), at.offset(3, 4, 3))) {
                    BlockState state = mock.getBlockState(near);
                    portal += state.is(TheMock.MOCK_PORTAL.get()) ? 1 : 0;
                    floor += near.getY() == at.getY() - 1 && state.is(TheMock.MOCK_STONE.get()) ? 1 : 0;
                }
                helper.assertTrue(portal == 6, "The portal built in the Mock has " + portal + " portal blocks, not 6");
                helper.assertTrue((mock.getBlockState(at).getValue(MockPortalBlock.AXIS) == Direction.Axis.Y) == flat,
                        flat ? "A flat portal led to a portal in the Mock that stands up" : "A standing portal led to a flat portal in the Mock");
                helper.assertTrue(floor >= 20, "The portal built in the Mock stands on " + floor + " blocks of Mock Stone");
                // A traveller who has just arrived can't go straight back. This pig is let off the wait.
                arrived.setPortalCooldown(0);
                // Nothing moves in a dimension with no players in it. Keeping this spot loaded stands in for one.
                mock.setChunkForced(at.getX() >> 4, at.getZ() >> 4, true);
                stage[0] = 1;
            } else if (stage[0] == 1 && here.getEntity(id) instanceof Pig returned && returned.isAlive()) {
                BlockPos at = returned.blockPosition();
                helper.assertTrue(at.equals(entrance), "The pig went in at " + entrance.toShortString() + " and came back at " + at.toShortString());
                returned.discard();
                mock.setChunkForced(at.getX() >> 4, at.getZ() >> 4, false);
                stage[0] = 2;
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(stage[0] == 2, stage[0] == 0
                ? "After " + ticks[0] + " ticks the pig hasn't arrived in the Mock"
                : "After " + ticks[0] + " ticks the pig hasn't come back from the Mock. There it is " + describe(mock, mock.getEntity(id))));
    }

    /** "move twice as fast as an Enderman": when calm, and when chasing something. */
    private static void mockermanIsTwiceAsFastAsAnEnderman(GameTestHelper helper) {
        floor(helper);
        Enderman enderman = helper.spawnWithNoFreeWill(EntityTypes.ENDERMAN, new BlockPos(2, 1, 2));
        Mockerman mockerman = helper.spawnWithNoFreeWill(TheMock.MOCKERMAN.get(), new BlockPos(6, 1, 6));
        Pig prey = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(4, 1, 4));

        double endermanCalm = speed(enderman);
        helper.assertTrue(same(endermanCalm, MockermanRules.ENDERMAN_CALM_SPEED), "An Enderman's speed is " + endermanCalm
                + ", not the " + MockermanRules.ENDERMAN_CALM_SPEED + " the Mockerman's rules expect");
        helper.assertTrue(same(speed(mockerman), 2 * endermanCalm), "A calm Mockerman's speed is " + speed(mockerman)
                + " and a calm Enderman's is " + endermanCalm);

        enderman.setTarget(prey);
        mockerman.setTarget(prey);
        double endermanChasing = speed(enderman);
        helper.assertTrue(endermanChasing > endermanCalm, "An Enderman didn't speed up to chase: " + endermanChasing);
        helper.assertTrue(same(speed(mockerman), 2 * endermanChasing), "A chasing Mockerman's speed is " + speed(mockerman)
                + " and a chasing Enderman's is " + endermanChasing);

        enderman.setTarget(null);
        mockerman.setTarget(null);
        helper.assertTrue(same(speed(mockerman), 2 * speed(enderman)), "After the chase a Mockerman's speed is " + speed(mockerman)
                + " and an Enderman's is " + speed(enderman));
        helper.succeed();
    }

    /** "they don't teleport": the same order that moves an Enderman leaves a Mockerman where it is. */
    private static void mockermanCannotTeleport(GameTestHelper helper) {
        floor(helper);
        Enderman enderman = helper.spawnWithNoFreeWill(EntityTypes.ENDERMAN, new BlockPos(1, 1, 1));
        Mockerman mockerman = helper.spawnWithNoFreeWill(TheMock.MOCKERMAN.get(), new BlockPos(7, 1, 7));

        Vec3 endermanGoes = helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(1, 1, 6)));
        Vec3 endermanWas = enderman.position();
        boolean endermanWent = enderman.teleport(endermanGoes.x, endermanGoes.y, endermanGoes.z);
        helper.assertTrue(endermanWent && enderman.position().distanceTo(endermanWas) > 3.0,
                "An Enderman told to teleport 5 blocks didn't, so this test proves nothing: it is at " + enderman.position());

        Vec3 mockermanGoes = helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(7, 1, 2)));
        Vec3 mockermanWas = mockerman.position();
        boolean mockermanWent = mockerman.teleport(mockermanGoes.x, mockermanGoes.y, mockermanGoes.z);
        helper.assertFalse(mockermanWent, "A Mockerman said it teleported");
        helper.assertTrue(mockerman.position().equals(mockermanWas), "A Mockerman teleported from " + mockermanWas + " to " + mockerman.position());
        helper.succeed();
    }

    /**
     * Water hurts both, and an Enderman teleports away from what hurts it. Each stands in a glass
     * tube of water, with a mind of its own. The Enderman gets out, which only a teleport can do.
     * The Mockerman is hurt just the same and is still in its tube three seconds later.
     */
    private static void mockermanStaysPutInWater(GameTestHelper helper) {
        floor(helper);
        BlockPos mockermanCell = new BlockPos(2, 1, 2);
        BlockPos endermanCell = new BlockPos(6, 1, 6);
        waterCell(helper, mockermanCell);
        waterCell(helper, endermanCell);
        Mockerman mockerman = helper.spawn(TheMock.MOCKERMAN.get(), mockermanCell);
        Enderman enderman = helper.spawn(EntityTypes.ENDERMAN, endermanCell);
        mockerman.setPersistenceRequired();
        enderman.setPersistenceRequired();

        int[] ticks = {0};
        boolean[] endermanLeft = {false};
        helper.onEachTick(() -> {
            ticks[0]++;
            if (!endermanLeft[0] && !isOver(helper, enderman, endermanCell)) {
                endermanLeft[0] = true;
                // It is loose in the test world now, where it could walk into another test.
                enderman.discard();
            }
            if (ticks[0] <= 60) {
                helper.assertTrue(isOver(helper, mockerman, mockermanCell), "On tick " + ticks[0] + " the Mockerman had left its tube for " + mockerman.position());
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(ticks[0] >= 60, "Waiting three seconds");
            helper.assertTrue(endermanLeft[0], "An Enderman has stood in water for " + ticks[0] + " ticks without teleporting, so this test proves nothing");
            helper.assertTrue(mockerman.isAlive(), "The Mockerman died in three seconds of water");
            helper.assertTrue(mockerman.getHealth() < mockerman.getMaxHealth(), "Water didn't hurt the Mockerman, so nothing tried to make it teleport");
        });
    }

    /** An arrow passes an Enderman by. A Mockerman can't get out of the way, so the same arrow hurts it. */
    private static void arrowsHurtAMockerman(GameTestHelper helper) {
        floor(helper);
        ServerLevel level = helper.getLevel();
        Enderman enderman = helper.spawnWithNoFreeWill(EntityTypes.ENDERMAN, new BlockPos(1, 1, 1));
        Mockerman mockerman = helper.spawnWithNoFreeWill(TheMock.MOCKERMAN.get(), new BlockPos(7, 1, 7));
        AbstractArrow arrow = helper.spawn(EntityTypes.ARROW, new BlockPos(4, 6, 4));
        DamageSource shot = level.damageSources().arrow(arrow, null);

        float endermanHealth = enderman.getHealth();
        boolean endermanHurt = enderman.hurtServer(level, shot, 5.0F);
        float endermanHealthAfter = enderman.getHealth();
        // Dodging may have taken it anywhere within 64 blocks.
        enderman.discard();
        helper.assertTrue(!endermanHurt && endermanHealthAfter == endermanHealth, "An arrow hurt an Enderman, so this test's idea of an arrow is wrong: "
                + endermanHealth + " to " + endermanHealthAfter);

        Vec3 mockermanWas = mockerman.position();
        float mockermanHealth = mockerman.getHealth();
        boolean mockermanHurt = mockerman.hurtServer(level, shot, 5.0F);
        arrow.discard();
        helper.assertTrue(mockermanHurt, "A Mockerman shrugged off an arrow");
        helper.assertTrue(same(mockerman.getHealth(), mockermanHealth - 5.0F), "An arrow doing 5 damage took a Mockerman from " + mockermanHealth
                + " health to " + mockerman.getHealth());
        helper.assertTrue(mockerman.position().equals(mockermanWas), "A Mockerman moved from " + mockermanWas + " to " + mockerman.position() + " when shot");
        helper.succeed();
    }

    /**
     * "there's a one in ten chance that a Mockerman gives you" a Mocker pearl. 600 Mockermen die
     * here. That should leave about 60 pearls, and any count from 30 to 95 passes: by luck alone
     * a fair one-in-ten lands outside that range less than once in ten thousand runs.
     */
    private static void oneMockermanInTenDropsAMockerPearl(GameTestHelper helper) {
        floor(helper);
        int mockermen = 600;
        BlockPos middle = new BlockPos(4, 1, 4);
        for (int i = 0; i < mockermen; i++) {
            Mockerman mockerman = helper.spawnWithNoFreeWill(TheMock.MOCKERMAN.get(), middle);
            mockerman.kill(helper.getLevel());
        }
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(middle)).inflate(SIZE));
            int pearls = 0;
            int otherThings = 0;
            for (ItemEntity drop : drops) {
                ItemStack stack = drop.getItem();
                if (stack.is(TheMock.MOCKER_PEARL.get())) {
                    pearls += stack.getCount();
                } else {
                    otherThings += stack.getCount();
                }
            }
            TheMock.LOGGER.info("{} Mockermen dropped {} Mocker pearls", mockermen, pearls);
            helper.assertTrue(otherThings == 0, mockermen + " Mockermen dropped " + otherThings + " things that aren't Mocker pearls");
            helper.assertTrue(pearls >= 30 && pearls <= 95, mockermen + " Mockermen dropped " + pearls + " Mocker pearls. One in ten would be about 60");
            drops.forEach(Entity::discard);
        }).thenSucceed();
    }

    /** What two things make in a crafting grid, laid out side by side or one above the other. */
    /** What a crafting grid of this shape makes, filled row by row with these items. Empty if nothing. */
    private static ItemStack craft(GameTestHelper helper, int width, int height, Item first, Item second, Item third, Item... more) {
        ServerLevel level = helper.getLevel();
        List<ItemStack> stacks = new ArrayList<>(List.of(new ItemStack(first), new ItemStack(second), new ItemStack(third)));
        for (Item item : more) {
            stacks.add(new ItemStack(item));
        }
        CraftingInput grid = CraftingInput.of(width, height, stacks);
        return level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, level)
                .map(recipe -> recipe.value().assemble(grid))
                .orElse(ItemStack.EMPTY);
    }

    private static ItemStack craft(GameTestHelper helper, int width, int height, Item first, Item second) {
        ServerLevel level = helper.getLevel();
        CraftingInput grid = CraftingInput.of(width, height, List.of(new ItemStack(first), new ItemStack(second)));
        return level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, level)
                .map(recipe -> recipe.value().assemble(grid))
                .orElse(ItemStack.EMPTY);
    }

    /**
     * "you craft an eye of mocker the same way you craft an eye of ender but with a mocker pearl
     * not an ender pearl". The game's own recipe is tried in the same grids, to show they work.
     */
    private static void eyeOfMockerIsCraftedLikeAnEyeOfEnder(GameTestHelper helper) {
        Item pearl = TheMock.MOCKER_PEARL.get();
        Item eye = TheMock.EYE_OF_MOCKER.get();
        for (int[] grid : new int[][] {{2, 1}, {1, 2}}) {
            String shape = grid[0] + " by " + grid[1];
            ItemStack ender = craft(helper, grid[0], grid[1], Items.ENDER_PEARL, Items.BLAZE_POWDER);
            helper.assertTrue(ender.is(Items.ENDER_EYE) && ender.getCount() == 1,
                    "An ender pearl and blaze powder " + shape + " made " + ender + ", so this test's idea of crafting is wrong");
            ItemStack made = craft(helper, grid[0], grid[1], pearl, Items.BLAZE_POWDER);
            helper.assertTrue(made.is(eye) && made.getCount() == 1, "A Mocker pearl and blaze powder " + shape + " made " + made);
            ItemStack swapped = craft(helper, grid[0], grid[1], Items.BLAZE_POWDER, pearl);
            helper.assertTrue(swapped.is(eye) && swapped.getCount() == 1, "Blaze powder and a Mocker pearl " + shape + " made " + swapped);
        }
        helper.assertTrue(craft(helper, 2, 1, pearl, Items.GUNPOWDER).isEmpty(), "A Mocker pearl and gunpowder made " + craft(helper, 2, 1, pearl, Items.GUNPOWDER));
        helper.assertTrue(craft(helper, 2, 1, pearl, pearl).isEmpty(), "Two Mocker pearls made " + craft(helper, 2, 1, pearl, pearl));
        helper.assertFalse(new ItemStack(eye).is(pearl), "An eye of mocker is a Mocker pearl");
        helper.succeed();
    }

    /** The spawn egg is a Mockerman's, and what comes out has an Enderman's 20 hearts. */
    private static void spawnEggHoldsAMockerman(GameTestHelper helper) {
        floor(helper);
        ItemStack egg = new ItemStack(TheMock.MOCKERMAN_SPAWN_EGG.get());
        helper.assertTrue(SpawnEggItem.getType(egg) == TheMock.MOCKERMAN.get(), "The Mockerman spawn egg holds " + SpawnEggItem.getType(egg));
        helper.assertTrue(SpawnEggItem.byId(TheMock.MOCKERMAN.get()).isPresent(), "The game knows no spawn egg for a Mockerman");
        helper.assertFalse(new ItemStack(TheMock.MOCKER_PEARL.get()).is(Items.ENDER_PEARL), "A Mocker pearl is an ender pearl");

        Mockerman mockerman = helper.spawnWithNoFreeWill(TheMock.MOCKERMAN.get(), new BlockPos(4, 1, 4));
        Enderman enderman = helper.spawnWithNoFreeWill(EntityTypes.ENDERMAN, new BlockPos(2, 1, 2));
        helper.assertTrue(mockerman.getMaxHealth() == enderman.getMaxHealth() && mockerman.getHealth() == enderman.getHealth(),
                "A Mockerman has " + mockerman.getHealth() + " of " + mockerman.getMaxHealth() + " health and an Enderman has " + enderman.getHealth());
        helper.assertTrue(same(mockerman.getAttributeValue(Attributes.ATTACK_DAMAGE), enderman.getAttributeValue(Attributes.ATTACK_DAMAGE)),
                "A Mockerman hits for " + mockerman.getAttributeValue(Attributes.ATTACK_DAMAGE));
        helper.succeed();
    }

    /**
     * "there should be two new crafting recipes: 1. obsidian slabs 2. crying obsidian from 3
     * obsidian slabs on top of each other". Read as: 3 obsidian in a row make 6 slabs, as for any
     * slab, and 3 slabs in a column make 1 crying obsidian.
     */
    private static void obsidianSlabsAreCraftedAndThreeMakeCryingObsidian(GameTestHelper helper) {
        Item obsidian = Items.OBSIDIAN;
        Item slab = TheMock.OBSIDIAN_SLAB_ITEM.get();
        ItemStack slabs = craft(helper, 3, 1, obsidian, obsidian, obsidian);
        helper.assertTrue(slabs.is(slab) && slabs.getCount() == 6, "3 obsidian in a row made " + slabs + ", not 6 obsidian slabs");
        helper.assertTrue(craft(helper, 2, 1, obsidian, obsidian).isEmpty(), "2 obsidian in a row made " + craft(helper, 2, 1, obsidian, obsidian));
        helper.assertTrue(craft(helper, 1, 3, obsidian, obsidian, obsidian).isEmpty(), "3 obsidian in a column made something");
        ItemStack stone = craft(helper, 3, 1, Items.STONE, Items.STONE, Items.STONE);
        helper.assertTrue(stone.is(Items.STONE_SLAB), "3 stone in a row made " + stone + ", so the crafting table in this test isn't working");

        ItemStack crying = craft(helper, 1, 3, slab, slab, slab);
        helper.assertTrue(crying.is(Items.CRYING_OBSIDIAN) && crying.getCount() == 1, "3 obsidian slabs in a column made " + crying + ", not 1 crying obsidian");
        helper.assertTrue(craft(helper, 1, 2, slab, slab).isEmpty(), "2 obsidian slabs in a column made " + craft(helper, 1, 2, slab, slab));
        helper.assertTrue(craft(helper, 3, 1, slab, slab, slab).isEmpty(), "3 obsidian slabs in a row made " + craft(helper, 3, 1, slab, slab, slab));
        helper.assertTrue(craft(helper, 1, 3, Items.STONE_SLAB, Items.STONE_SLAB, Items.STONE_SLAB).is(Items.CRYING_OBSIDIAN) == false, "3 stone slabs in a column made crying obsidian");
        helper.assertTrue(craft(helper, 1, 3, slab, Items.STONE_SLAB, slab).isEmpty(), "2 obsidian slabs with a stone slab between made something");

        // The slab is obsidian in everything but height: as hard to break, proof against blasts and dragons, and it counts as land.
        BlockState placed = TheMock.OBSIDIAN_SLAB.get().defaultBlockState();
        BlockPos at = helper.absolutePos(new BlockPos(4, 1, 4));
        ServerLevel level = helper.getLevel();
        helper.assertTrue(placed.getDestroySpeed(level, at) == Blocks.OBSIDIAN.defaultBlockState().getDestroySpeed(level, at),
                "An obsidian slab's hardness is " + placed.getDestroySpeed(level, at));
        helper.assertTrue(TheMock.OBSIDIAN_SLAB.get().getExplosionResistance() == Blocks.OBSIDIAN.getExplosionResistance(),
                "An obsidian slab's blast resistance is " + TheMock.OBSIDIAN_SLAB.get().getExplosionResistance() + " and obsidian's is " + Blocks.OBSIDIAN.getExplosionResistance());
        helper.assertTrue(placed.is(BlockTags.DRAGON_IMMUNE) && placed.is(BlockTags.BLOCKS_MOTION_IN_HEIGHTMAP) && placed.is(BlockTags.NEEDS_DIAMOND_TOOL),
                "An obsidian slab should be dragon-proof, count as land and need a diamond pickaxe");
        helper.succeed();
    }

    /** A player uses flint and steel on the top of a block. Returns how many uses it has worn by. */
    private static int wearOfFlintAndSteelUsedOn(ServerLevel level, BlockPos pos) {
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        ItemStack lighter = new ItemStack(Items.FLINT_AND_STEEL);
        player.setItemInHand(InteractionHand.MAIN_HAND, lighter);
        lighter.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos).add(0.0, 0.5, 0.0), Direction.UP, pos, false)));
        int wear = player.getItemInHand(InteractionHand.MAIN_HAND).getDamageValue();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return wear;
    }

    private static int inOpening(Level level, MockPortals.Frame frame, Block block) {
        int found = 0;
        for (int[] place : PortalFrame.openingCells()) {
            found += level.getBlockState(frame.at(place[0], place[1])).is(block) ? 1 : 0;
        }
        return found;
    }

    /**
     * "yes we should allow flint and steel as well" (jes, 21855). Flint and steel lights a correct
     * frame and sets no fire. On a frame with plain obsidian where crying obsidian must be, it
     * does only what flint and steel always does. A Nether portal's frame still makes a Nether portal.
     */
    private static void flintAndSteelLightsACorrectFrameToo(GameTestHelper helper) {
        floor(helper);
        ServerLevel level = helper.getLevel();
        MockPortals.Frame right = frame(helper, new BlockPos(0, 1, 1), Direction.EAST, false);
        MockPortals.Frame wrong = frame(helper, new BlockPos(0, 1, 4), Direction.EAST, false);
        level.setBlock(wrong.at(0, 4), Blocks.OBSIDIAN.defaultBlockState(), Block.UPDATE_ALL);
        // The frame of a Nether portal the same size: all plain obsidian.
        MockPortals.Frame nether = new MockPortals.Frame(helper.absolutePos(new BlockPos(0, 1, 7)), Direction.EAST);
        for (int[] place : PortalFrame.frameCells()) {
            level.setBlock(nether.at(place[0], place[1]), Blocks.OBSIDIAN.defaultBlockState(), Block.UPDATE_ALL);
        }

        // Used on the top of the block under the opening, where fire would go.
        int wear = wearOfFlintAndSteelUsedOn(level, right.at(1, 0));
        helper.assertTrue(portalBlocks(level, right) == 6, "Flint and steel on a correct frame lit " + portalBlocks(level, right) + " portal blocks, not 6");
        helper.assertTrue(wear == 1, "Lighting the portal wore the flint and steel by " + wear + " uses, not 1");
        helper.assertTrue(inOpening(level, right, Blocks.FIRE) == 0 && inOpening(level, right, Blocks.NETHER_PORTAL) == 0, "Flint and steel on a correct frame also set fire or made a Nether portal");
        // Used on a corner, where no fire could start a Nether portal, it still lights ours.
        for (int[] place : PortalFrame.openingCells()) {
            level.setBlock(right.at(place[0], place[1]), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        wearOfFlintAndSteelUsedOn(level, right.at(0, 0));
        helper.assertTrue(portalBlocks(level, right) == 6, "Flint and steel on a corner of a correct frame didn't light it");

        wearOfFlintAndSteelUsedOn(level, wrong.at(1, 0));
        helper.assertTrue(portalBlocks(level, wrong) == 0, "Flint and steel lit a frame with plain obsidian where crying obsidian must be");
        helper.assertTrue(inOpening(level, wrong, Blocks.NETHER_PORTAL) == 0, "A frame with crying obsidian in it made a Nether portal");
        helper.assertTrue(inOpening(level, wrong, Blocks.FIRE) == 1, "On a wrong frame flint and steel should just set a fire, as it always does. Fires in the opening: " + inOpening(level, wrong, Blocks.FIRE));

        wearOfFlintAndSteelUsedOn(level, nether.at(1, 0));
        helper.assertTrue(inOpening(level, nether, Blocks.NETHER_PORTAL) == 6, "A Nether portal's frame lit with flint and steel has " + inOpening(level, nether, Blocks.NETHER_PORTAL) + " Nether portal blocks, not 6");
        helper.assertTrue(portalBlocks(level, nether) == 0, "A Nether portal's frame made a portal to the Mock");
        for (MockPortals.Frame each : List.of(wrong, nether)) {
            for (int[] place : PortalFrame.openingCells()) {
                level.setBlock(each.at(place[0], place[1]), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        helper.succeed();
    }

    /**
     * "also we want horizontal portals to work!" (jes, 22096). The frame jes drew, laid flat on
     * the floor, lights with a Mocker pearl and with flint and steel, whichever way the top of
     * the drawing points and mirrored or not. Its surface is one big pattern. A flat frame with
     * plain obsidian where crying obsidian must be doesn't light, and a lit one goes out when its
     * frame is broken.
     */
    private static void aFrameLyingFlatLightsToo(GameTestHelper helper) {
        floor(helper);
        ServerLevel level = helper.getLevel();
        // Long side running north to south, and long side running east to west and mirrored.
        MockPortals.Frame first = flatFrame(helper, new BlockPos(0, 1, 0), Direction.EAST, Direction.SOUTH);
        MockPortals.Frame second = flatFrame(helper, new BlockPos(4, 1, 8), Direction.NORTH, Direction.EAST);
        helper.assertTrue(first.flat() && !first.turned() && second.turned(), "The test's own frames aren't laid the way it says");

        level.setBlock(first.at(0, 4), Blocks.OBSIDIAN.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertTrue(usePearlOn(helper, first.at(0, 0)) == 1 && portalBlocks(level, first) == 0, "A flat frame with plain obsidian where crying obsidian must be lit all the same");
        level.setBlock(first.at(0, 4), Blocks.CRYING_OBSIDIAN.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertTrue(usePearlOn(helper, first.at(0, 0)) == 0, "Lighting a flat frame didn't use up the pearl");
        helper.assertTrue(portalBlocks(level, first) == 6, "A flat frame lit with a pearl has " + portalBlocks(level, first) + " portal blocks, not 6");
        helper.assertTrue(level.getBlockState(first.at(1, 1)).getValue(MockPortalBlock.AXIS) == Direction.Axis.Y, "A portal lying flat doesn't know it");
        helper.assertTrue(wrongWithThePattern(level, first) == null, "The flat portal isn't one big pattern: " + wrongWithThePattern(level, first));

        int wear = wearOfFlintAndSteelUsedOn(level, second.at(3, 2));
        helper.assertTrue(portalBlocks(level, second) == 6, "A flat frame lit with flint and steel has " + portalBlocks(level, second) + " portal blocks, not 6");
        helper.assertTrue(wear == 1, "Lighting the flat portal wore the flint and steel by " + wear + " uses, not 1");
        helper.assertTrue(level.getBlockState(second.at(2, 3)).getValue(MockPortalBlock.AXIS) == Direction.Axis.Y, "The second flat portal doesn't know it lies flat");
        helper.assertTrue(wrongWithThePattern(level, second) == null, "The flat portal with its long side east to west isn't one big pattern: " + wrongWithThePattern(level, second));
        helper.assertTrue(portalBlocks(level, first) == 6, "Lighting one flat portal put the other out");

        // Nothing above or below a flat portal holds it up, but its frame does.
        level.setBlock(second.at(1, 1).above(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(second.at(1, 1).above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertTrue(portalBlocks(level, second) == 6, "A block put over a flat portal and taken away put it out");
        level.setBlock(second.at(0, 1), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertTrue(portalBlocks(level, second) == 0, "A flat portal with its frame broken still has " + portalBlocks(level, second) + " portal blocks");
        helper.succeed();
    }

    // The End portal: the game's ring of 12 frames, with a purple frame at each corner.

    /** A player uses one of an item on a block. Returns how many are left in the hand: 0 if it was used up. */
    private static int leftAfterUse(ServerLevel level, Item item, BlockPos pos) {
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        ItemStack stack = new ItemStack(item);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
        int left = player.getItemInHand(InteractionHand.MAIN_HAND).getCount();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return left;
    }

    /** How many of the 9 places inside a ring, whose lowest corner is given, hold the End portal itself. */
    private static int endPortalBlocks(ServerLevel level, BlockPos ring) {
        int found = 0;
        for (BlockPos inside : BlockPos.betweenClosed(ring.offset(1, 0, 1), ring.offset(3, 0, 3))) {
            found += level.getBlockState(inside).is(Blocks.END_PORTAL) ? 1 : 0;
        }
        return found;
    }

    private static void closeEndPortal(ServerLevel level, BlockPos ring) {
        for (BlockPos inside : BlockPos.betweenClosed(ring.offset(1, 0, 1), ring.offset(3, 0, 3))) {
            level.setBlock(inside, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** One of the game's own frames, empty, facing the middle of the ring as a stronghold's do. */
    private static BlockState sideFrame(int across, int down, boolean eye) {
        Direction facing = down == 0 ? Direction.SOUTH : down == 4 ? Direction.NORTH : across == 0 ? Direction.EAST : Direction.WEST;
        return Blocks.END_PORTAL_FRAME.defaultBlockState().setValue(EndPortalFrameBlock.FACING, facing).setValue(EndPortalFrameBlock.HAS_EYE, eye);
    }

    /**
     * "you must go through the Mock to reach the End". A ring like a stronghold's is built by
     * hand. All 12 Eyes of Ender go in and the portal stays shut. It opens with the fourth eye
     * of mocker. With stone at the corners, as in the unmodded game, 12 Eyes of Ender open nothing.
     */
    private static void theEndPortalNeedsFourEyesOfMockerAsWell(GameTestHelper helper) {
        floor(helper);
        ServerLevel level = helper.getLevel();
        BlockPos ring = helper.absolutePos(new BlockPos(2, 1, 2));
        Item ender = Items.ENDER_EYE;
        Item mocker = TheMock.EYE_OF_MOCKER.get();
        BlockState purple = TheMock.MOCKER_PORTAL_FRAME.get().defaultBlockState();
        List<int[]> sides = EndPortalRing.marked('o');
        List<int[]> corners = EndPortalRing.marked('*');
        helper.assertTrue(sides.size() == 12 && corners.size() == 4, "The ring has " + sides.size() + " sides and " + corners.size() + " corners");
        for (int[] at : sides) {
            level.setBlock(ring.offset(at[0], 0, at[1]), sideFrame(at[0], at[1], false), Block.UPDATE_ALL);
        }
        for (int[] at : corners) {
            level.setBlock(ring.offset(at[0], 0, at[1]), purple, Block.UPDATE_ALL);
        }
        BlockPos aSide = ring.offset(sides.get(0)[0], 0, sides.get(0)[1]);
        BlockPos aCorner = ring.offset(corners.get(0)[0], 0, corners.get(0)[1]);
        helper.assertTrue(leftAfterUse(level, ender, aCorner) == 1 && !level.getBlockState(aCorner).getValue(EndPortalFrameBlock.HAS_EYE), "An Eye of Ender went into a purple frame");
        helper.assertTrue(leftAfterUse(level, mocker, aSide) == 1 && !level.getBlockState(aSide).getValue(EndPortalFrameBlock.HAS_EYE), "An eye of mocker went into one of the game's frames");

        for (int[] at : sides) {
            BlockPos frame = ring.offset(at[0], 0, at[1]);
            helper.assertTrue(leftAfterUse(level, ender, frame) == 0 && level.getBlockState(frame).getValue(EndPortalFrameBlock.HAS_EYE), "An Eye of Ender didn't go into an empty frame");
        }
        helper.assertTrue(endPortalBlocks(level, ring) == 0, "12 Eyes of Ender alone opened the End portal");
        for (int i = 0; i < 4; i++) {
            helper.assertTrue(endPortalBlocks(level, ring) == 0, "The End portal opened with " + i + " eyes of mocker");
            BlockPos frame = ring.offset(corners.get(i)[0], 0, corners.get(i)[1]);
            helper.assertTrue(leftAfterUse(level, mocker, frame) == 0 && level.getBlockState(frame).getValue(EndPortalFrameBlock.HAS_EYE), "An eye of mocker didn't go into an empty purple frame");
        }
        helper.assertTrue(endPortalBlocks(level, ring) == 9, "With all 16 eyes in, " + endPortalBlocks(level, ring) + " of the 9 places inside the ring are portal");
        helper.assertTrue(leftAfterUse(level, mocker, aCorner) == 1, "A second eye of mocker went into a frame that already had one");

        // The last eye in can be an Eye of Ender too, put in by the game's own code.
        closeEndPortal(level, ring);
        level.setBlock(aSide, sideFrame(sides.get(0)[0], sides.get(0)[1], false), Block.UPDATE_ALL);
        helper.assertTrue(endPortalBlocks(level, ring) == 0, "The portal is open before the last Eye of Ender is in");
        helper.assertTrue(leftAfterUse(level, ender, aSide) == 0 && endPortalBlocks(level, ring) == 9, "With the corners full, the last Eye of Ender didn't open the portal");

        // As a stronghold was before this mod: nothing but stone at the corners.
        closeEndPortal(level, ring);
        for (int[] at : corners) {
            level.setBlock(ring.offset(at[0], 0, at[1]), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.setBlock(aSide, sideFrame(sides.get(0)[0], sides.get(0)[1], false), Block.UPDATE_ALL);
        helper.assertTrue(leftAfterUse(level, ender, aSide) == 0 && endPortalBlocks(level, ring) == 0, "12 Eyes of Ender opened a ring with stone at its corners");
        // Purple frames with no eyes in them are not enough either.
        for (int[] at : corners) {
            level.setBlock(ring.offset(at[0], 0, at[1]), purple, Block.UPDATE_ALL);
        }
        level.setBlock(aSide, sideFrame(sides.get(0)[0], sides.get(0)[1], false), Block.UPDATE_ALL);
        helper.assertTrue(leftAfterUse(level, ender, aSide) == 0 && endPortalBlocks(level, ring) == 0, "12 Eyes of Ender opened a ring whose purple frames were empty");
        closeEndPortal(level, ring);
        helper.succeed();
    }

    /**
     * "the corners are purple frames that hold eyes of mocker. this changes the way strongholds
     * are generated". The game's own code builds a stronghold's portal room in the sky over this
     * test, facing two different ways. Each has the game's 12 frames and a purple frame at each
     * corner of the ring, and opens when all 16 eyes are in.
     */
    private static void strongholdsAreBuiltWithPurpleCornerFrames(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(0, 40, 0));
        for (Direction facing : new Direction[] {Direction.SOUTH, Direction.EAST}) {
            boolean along = facing.getAxis() == Direction.Axis.Z;
            BoundingBox box = new BoundingBox(base.getX(), base.getY(), base.getZ(),
                    base.getX() + (along ? 10 : 15), base.getY() + 7, base.getZ() + (along ? 15 : 10));
            try {
                new StrongholdPieces.PortalRoom(0, box, facing).postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(),
                        RandomSource.create(21832L), box, new ChunkPos(base.getX() >> 4, base.getZ() >> 4), base);
                List<BlockPos> game = new ArrayList<>();
                List<BlockPos> purple = new ArrayList<>();
                for (BlockPos at : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                    BlockState state = level.getBlockState(at);
                    if (state.is(Blocks.END_PORTAL_FRAME)) {
                        game.add(at.immutable());
                    } else if (state.is(TheMock.MOCKER_PORTAL_FRAME.get())) {
                        purple.add(at.immutable());
                    }
                }
                String room = "A portal room facing " + facing;
                helper.assertTrue(game.size() == 12, room + " has " + game.size() + " of the game's frames, so this test isn't looking at a portal room");
                helper.assertTrue(purple.size() == 4, room + " has " + purple.size() + " purple frames, not 4");
                int minX = game.stream().mapToInt(BlockPos::getX).min().orElseThrow();
                int maxX = game.stream().mapToInt(BlockPos::getX).max().orElseThrow();
                int minZ = game.stream().mapToInt(BlockPos::getZ).min().orElseThrow();
                int maxZ = game.stream().mapToInt(BlockPos::getZ).max().orElseThrow();
                int y = game.get(0).getY();
                helper.assertTrue(maxX - minX == 4 && maxZ - minZ == 4, room + " has a ring " + (maxX - minX + 1) + " by " + (maxZ - minZ + 1));
                for (BlockPos corner : purple) {
                    helper.assertTrue(corner.getY() == y && (corner.getX() == minX || corner.getX() == maxX) && (corner.getZ() == minZ || corner.getZ() == maxZ),
                            room + " has a purple frame at " + corner.toShortString() + ", which is not a corner of the ring from " + minX + ", " + y + ", " + minZ);
                    helper.assertFalse(level.getBlockState(corner).getValue(EndPortalFrameBlock.HAS_EYE), room + " was built with an eye of mocker already in");
                }

                BlockPos ring = new BlockPos(minX, y, minZ);
                for (BlockPos frame : game) {
                    level.setBlock(frame, level.getBlockState(frame).setValue(EndPortalFrameBlock.HAS_EYE, true), Block.UPDATE_CLIENTS);
                }
                for (BlockPos corner : purple.subList(0, 3)) {
                    helper.assertTrue(leftAfterUse(level, TheMock.EYE_OF_MOCKER.get(), corner) == 0, "An eye of mocker didn't go into a stronghold's purple frame");
                }
                helper.assertTrue(endPortalBlocks(level, ring) == 0, room + " opened with 12 Eyes of Ender and 3 eyes of mocker");
                leftAfterUse(level, TheMock.EYE_OF_MOCKER.get(), purple.get(3));
                helper.assertTrue(endPortalBlocks(level, ring) == 9, room + " didn't open with all 16 eyes in: " + endPortalBlocks(level, ring) + " of 9 places are portal");
            } finally {
                for (BlockPos at : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                    level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                clearAway(level, new AABB(box.minX(), box.minY(), box.minZ(), box.maxX() + 1, box.maxY() + 1, box.maxZ() + 1).inflate(2.0));
            }
        }
        helper.succeed();
    }

    // The Mocker Dragon. These tests happen in the Mock itself, far from each other.

    /** How many Mocker pearls lie in a box, counting every pearl in every pile. */
    private static int pearlsIn(ServerLevel level, AABB box) {
        int pearls = 0;
        for (ItemEntity pile : level.getEntitiesOfClass(ItemEntity.class, box)) {
            if (pile.getItem().is(TheMock.MOCKER_PEARL.get())) {
                pearls += pile.getItem().getCount();
            }
        }
        return pearls;
    }

    /** A dragon that can't move or think, already out of health, so that it dies where it is. */
    private static MockerDragon dyingDragon(ServerLevel level, double x, double y, double z) {
        MockerDragon dragon = new MockerDragon(TheMock.MOCKER_DRAGON.get(), level);
        dragon.setNoAi(true);
        dragon.setPos(x, y, z);
        level.addFreshEntity(dragon);
        dragon.setHealth(0.0F);
        return dragon;
    }

    private static void clearAway(ServerLevel level, AABB box) {
        for (Entity entity : level.getEntitiesOfClass(Entity.class, box, entity -> !(entity instanceof Player))) {
            entity.discard();
        }
    }

    /** A player uses one Mocker pearl on a block of some level. Returns how many are left in the hand. */
    private static int pearlsLeftAfterUse(ServerLevel level, BlockPos pos) {
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        ItemStack pearl = new ItemStack(TheMock.MOCKER_PEARL.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, pearl);
        pearl.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
        int left = player.getItemInHand(InteractionHand.MAIN_HAND).getCount();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return left;
    }

    /**
     * "if you beat the Mocker Dragon you get two pearls, or a 10% chance to get three". 300
     * dragons die over a floor. Every one leaves 2 pearls, and about 30 of them a third.
     */
    private static void aBeatenMockerDragonDropsTwoPearlsAndOneInTenAThird(GameTestHelper helper) {
        ServerLevel mock = theMock(helper);
        helper.assertTrue(TheMock.MOCK_STONE.get().defaultBlockState().is(BlockTags.DRAGON_IMMUNE), "A dragon can break Mock Stone");
        helper.assertFalse(Blocks.STONE.defaultBlockState().is(BlockTags.DRAGON_IMMUNE), "A dragon can't break stone either, so the check on Mock Stone proves nothing");
        helper.assertTrue(TheMock.MOCK_STONE.get().defaultBlockState().is(BlockTags.BLOCKS_MOTION_IN_HEIGHTMAP), "The game doesn't count Mock Stone as land");
        helper.assertFalse(TheMock.MOCK_PORTAL.get().defaultBlockState().is(BlockTags.BLOCKS_MOTION_IN_HEIGHTMAP), "The game counts the portal's surface as land");
        int dragons = 300;
        int chunk = 3000;
        int floor = 150;
        BlockPos middle = new BlockPos(chunk * 16 + 8, floor, chunk * 16 + 8);
        AABB box = new AABB(middle).inflate(7.0, 0.0, 7.0).expandTowards(0.0, 80.0, 0.0);
        mock.setChunkForced(chunk, chunk, true);
        // 0: waiting for the land to be made. 1: the dragons are dying. 2: they are gone. 3: counted.
        int[] stage = {0};
        int[] gone = {0};
        int[] ticks = {0};
        List<MockerDragon> herd = new ArrayList<>();
        helper.onEachTick(() -> {
            ticks[0]++;
            if (stage[0] == 0 && mock.isPositionEntityTicking(middle)) {
                for (BlockPos at : BlockPos.betweenClosed(middle.offset(-7, 0, -7), middle.offset(7, 70, 7))) {
                    mock.setBlock(at, (at.getY() == floor ? TheMock.MOCK_STONE.get() : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                clearAway(mock, box);
                helper.assertTrue(pearlsIn(mock, box) == 0, "There were pearls on the floor before any dragon died");
                for (int i = 0; i < dragons; i++) {
                    herd.add(dyingDragon(mock, middle.getX() + 0.5, floor + 20, middle.getZ() + 0.5));
                }
                helper.assertTrue(herd.get(0) instanceof EnderDragon && herd.get(0).getMaxHealth() == 200.0F,
                        "A Mocker Dragon should be an Ender Dragon with its 200 health; it has " + herd.get(0).getMaxHealth());
                helper.assertTrue(pearlsIn(mock, box) == 0, "A dragon dropped its pearls before it had finished dying");
                stage[0] = 1;
            } else if (stage[0] == 1 && herd.stream().allMatch(Entity::isRemoved)) {
                gone[0] = ticks[0];
                stage[0] = 2;
            } else if (stage[0] == 2 && ticks[0] >= gone[0] + 60) {
                int pearls = pearlsIn(mock, box);
                int thirds = pearls - dragons * MockerDragonRules.PEARLS;
                boolean fell = mock.getEntitiesOfClass(ItemEntity.class, box).stream().allMatch(pile -> !pile.isNoGravity() && pile.getY() < floor + 3);
                TheMock.LOGGER.info("{} Mocker Dragons dropped {} Mocker pearls: 2 each and {} thirds", dragons, pearls, thirds);
                clearAway(mock, box);
                mock.setChunkForced(chunk, chunk, false);
                stage[0] = 3;
                helper.assertTrue(thirds >= 10 && thirds <= 55,
                        dragons + " Mocker Dragons dropped " + pearls + " Mocker pearls. 2 each and a third from one in ten would be about " + (dragons * 2 + dragons / 10));
                helper.assertTrue(fell, "Over a floor the pearls should fall onto it, and some hung in the air");
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(stage[0] == 3, "After " + ticks[0] + " ticks the dragons' pearls weren't counted: stage " + stage[0]
                + ", " + herd.stream().filter(dragon -> !dragon.isRemoved()).count() + " dragons left"));
    }

    /**
     * The Mock is islands in the air. A dragon that dies with nothing under it leaves its pearls
     * hanging where it was, and they don't fall out of the world.
     */
    private static void pearlsHangInTheAirWhenADragonDiesOverNothing(GameTestHelper helper) {
        ServerLevel mock = theMock(helper);
        int chunk = 3100;
        BlockPos middle = new BlockPos(chunk * 16 + 8, 120, chunk * 16 + 8);
        AABB box = new AABB(middle).inflate(7.0, 60.0, 7.0);
        mock.setChunkForced(chunk, chunk, true);
        int[] stage = {0};
        int[] gone = {0};
        int[] ticks = {0};
        MockerDragon[] dragon = {null};
        helper.onEachTick(() -> {
            ticks[0]++;
            if (stage[0] == 0 && mock.isPositionEntityTicking(middle)) {
                for (BlockPos at : BlockPos.betweenClosed(middle.getX() - 2, mock.getMinY(), middle.getZ() - 2, middle.getX() + 2, 200, middle.getZ() + 2)) {
                    mock.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                clearAway(mock, box);
                dragon[0] = dyingDragon(mock, middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5);
                stage[0] = 1;
            } else if (stage[0] == 1 && dragon[0].isRemoved()) {
                gone[0] = ticks[0];
                stage[0] = 2;
            } else if (stage[0] == 2 && ticks[0] >= gone[0] + 100) {
                List<ItemEntity> piles = mock.getEntitiesOfClass(ItemEntity.class, box);
                int pearls = pearlsIn(mock, box);
                String found = piles.stream().map(pile -> pile.getItem() + " at height " + pile.getY()).toList().toString();
                clearAway(mock, box);
                mock.setChunkForced(chunk, chunk, false);
                stage[0] = 3;
                helper.assertTrue(pearls == 2 || pearls == 3, "5 seconds after a dragon died over nothing there are " + pearls + " pearls near where it died: " + found);
                helper.assertTrue(piles.size() == 1 && piles.get(0).isNoGravity() && Math.abs(piles.get(0).getY() - dragon[0].getY()) < 1.0,
                        "The pearls should hang where the dragon died, at height " + dragon[0].getY() + ": " + found);
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(stage[0] == 3, "After " + ticks[0] + " ticks the dragon over nothing hadn't finished: stage " + stage[0]));
    }

    /**
     * The Mock's own dragon. None is there until the middle of the Mock wakes; then exactly one
     * appears over it. A player's blow to the head sends it to its death, it leaves its pearls,
     * and no other comes. A Mocker pearl used on Mock Stone in the middle calls it back, once.
     */
    private static void oneMockerDragonWaitsInTheMiddleAndCanBeCalledBack(GameTestHelper helper) {
        ServerLevel mock = theMock(helper);
        helper.assertTrue(MockerDragonFight.state(mock).at() == MockerDragonRules.Stage.WAITING,
                "Before anyone has been to the middle of the Mock, its dragon is " + MockerDragonFight.state(mock).at());
        AABB sky = new AABB(-200.0, mock.getMinY(), -200.0, 200.0, mock.getMinY() + mock.getHeight() + 100.0, 200.0);
        mock.setChunkForced(0, 0, true);
        // 0: waiting for the dragon. 1: it is dying. 2: it is gone. 3: called back, waiting. 4: done.
        int[] stage = {0};
        int[] gone = {0};
        int[] ticks = {0};
        MockerDragon[] dragon = {null};
        String[] first = {""};
        BlockPos[] ground = {null};
        helper.onEachTick(() -> {
            ticks[0]++;
            MockerDragonFight.State fight = MockerDragonFight.state(mock);
            if (stage[0] == 0 && fight.at() == MockerDragonRules.Stage.FIGHTING && mock.getEntity(fight.dragonId().orElseThrow()) instanceof MockerDragon found) {
                dragon[0] = found;
                first[0] = fight.dragon();
                ground[0] = MockerDragonFight.middleGround(mock).below();
                int here = mock.getEntitiesOfClass(MockerDragon.class, sky).size();
                helper.assertTrue(here == 1, here + " Mocker Dragons appeared, not one");
                helper.assertTrue(Math.abs(found.getX()) < 32 && Math.abs(found.getZ()) < 32 && found.getY() > ground[0].getY() + 10,
                        "The dragon appeared at " + found.position() + ", not over the middle of the Mock, where the ground is at " + ground[0].toShortString());
                helper.assertTrue(mock.getBlockState(ground[0]).is(TheMock.MOCK_STONE.get()), "The ground in the middle of the Mock is " + mock.getBlockState(ground[0]));
                // The dragon steers by the game's record of how high the land is. It must agree with the blocks.
                int recorded = mock.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
                helper.assertTrue(recorded == ground[0].getY() + 1, "The land in the middle of the Mock tops out at " + (ground[0].getY() + 1)
                        + " and the game's record of heights says " + recorded + ", so a dragon would fly to the wrong place");
                helper.assertTrue(pearlsLeftAfterUse(mock, ground[0]) == 1 && MockerDragonFight.state(mock).at() == MockerDragonRules.Stage.FIGHTING,
                        "A pearl used in the middle while the dragon lives was used up, or called a second dragon");

                helper.assertTrue(found.getPhaseManager().getCurrentPhase().getPhase() != EnderDragonPhase.DYING, "The dragon was dying before it was hit");
                found.hurt(mock, found.head, mock.damageSources().playerAttack(FakePlayerFactory.getMinecraft(mock)), 1000.0F);
                helper.assertTrue(found.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.DYING && found.isAlive(),
                        "A killing blow from a player should send the dragon off to die. It is " + found.getPhaseManager().getCurrentPhase().getPhase()
                                + " with " + found.getHealth() + " health");
                helper.assertTrue(MockerDragonFight.state(mock).at() == MockerDragonRules.Stage.FIGHTING && pearlsIn(mock, sky) == 0,
                        "The dragon paid out before it had finished dying");
                // An Ender Dragon flies to the middle and loses the last of its health there. This one is already there.
                found.setHealth(0.0F);
                stage[0] = 1;
            } else if (stage[0] == 1 && dragon[0].isRemoved()) {
                helper.assertTrue(fight.at() == MockerDragonRules.Stage.BEATEN, "The dragon is dead and the Mock says its dragon is " + fight.at());
                gone[0] = ticks[0];
                stage[0] = 2;
            } else if (stage[0] == 2 && ticks[0] >= gone[0] + 100) {
                int pearls = pearlsIn(mock, sky);
                helper.assertTrue(pearls == 2 || pearls == 3, "The Mock's dragon left " + pearls + " pearls");
                helper.assertTrue(fight.at() == MockerDragonRules.Stage.BEATEN && mock.getEntitiesOfClass(MockerDragon.class, sky).isEmpty(),
                        "5 seconds after the dragon was beaten another had come without being called");
                clearAway(mock, sky);

                BlockPos far = new BlockPos(12, ground[0].getY() + 150, 12);
                mock.setBlock(far, TheMock.MOCK_STONE.get().defaultBlockState(), Block.UPDATE_ALL);
                int kept = pearlsLeftAfterUse(mock, far);
                mock.setBlock(far, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                helper.assertTrue(kept == 1 && MockerDragonFight.state(mock).at() == MockerDragonRules.Stage.BEATEN, "A pearl used 17 blocks from the middle called the dragon");

                helper.assertTrue(pearlsLeftAfterUse(mock, ground[0]) == 0, "Calling the dragon back didn't use up the pearl");
                helper.assertTrue(MockerDragonFight.state(mock).at() == MockerDragonRules.Stage.WAITING, "A pearl used in the middle didn't call the dragon back");
                helper.assertTrue(pearlsLeftAfterUse(mock, ground[0]) == 1, "A second pearl was used up while the dragon was already on its way");
                stage[0] = 3;
            } else if (stage[0] == 3 && fight.at() == MockerDragonRules.Stage.FIGHTING && mock.getEntity(fight.dragonId().orElseThrow()) instanceof MockerDragon second) {
                int here = mock.getEntitiesOfClass(MockerDragon.class, sky).size();
                helper.assertTrue(here == 1 && !fight.dragon().equals(first[0]), "Called back, " + here + " dragons came, and the Mock's dragon is " + fight.dragon());
                // Tidy up as the /kill command would: the dragon is gone, with no pearls.
                second.kill(mock);
                helper.assertTrue(MockerDragonFight.state(mock).at() == MockerDragonRules.Stage.BEATEN && pearlsIn(mock, sky) == 0,
                        "A dragon removed by /kill should end the fight and leave no pearls");
                mock.setChunkForced(0, 0, false);
                stage[0] = 4;
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(stage[0] == 4, "After " + ticks[0] + " ticks the fight in the middle of the Mock had got to stage " + stage[0]
                + ", and the Mock says its dragon is " + MockerDragonFight.state(mock).at()));
    }
}
