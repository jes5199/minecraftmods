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
        test("the_portal_leads_to_the_mock_and_back", 12000, GameTests::thePortalLeadsToTheMockAndBack);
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
        MockPortals.Frame frame = new MockPortals.Frame(corner, across);
        for (int[] place : PortalFrame.frameCells()) {
            boolean crying = allCrying || PortalFrame.mustBeCrying(place[0], place[1]);
            level.setBlock(frame.at(place[0], place[1]), (crying ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN).defaultBlockState(), Block.UPDATE_ALL);
        }
        return frame;
    }

    /** The same, at a place in the test's own space. */
    private static MockPortals.Frame frame(GameTestHelper helper, BlockPos corner, Direction across, boolean allCrying) {
        return frame(helper.getLevel(), helper.absolutePos(corner), across, allCrying);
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
        helper.assertTrue(level.getBlockState(plain.at(1, 1)).getValue(MockPortalBlock.AXIS) == Direction.Axis.X, "A portal running east to west doesn't know it");

        // Used on a block at the far side of the frame this time.
        helper.assertTrue(usePearlOn(helper, crying.at(3, 4)) == 0, "Lighting a frame of all crying obsidian didn't use up the pearl");
        helper.assertTrue(portalBlocks(level, crying) == 6, "A frame of all crying obsidian, facing the other way, has " + portalBlocks(level, crying) + " portal blocks");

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
    private static void thePortalLeadsToTheMockAndBack(GameTestHelper helper) {
        floor(helper);
        ServerLevel here = helper.getLevel();
        ServerLevel mock = theMock(helper);
        MockPortals.Frame frame = frame(helper, new BlockPos(2, 1, 4), Direction.EAST, false);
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
}
