package io.github.jes5199.pistonbreaking;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.PistonType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Tests that run inside a real server, started with {@code gradlew runGameTestServer}. Every test
 * gets its own empty space of {@value #SIZE} blocks a side, positions counted from 0 at one corner,
 * and must end by calling {@code succeed()}.
 */
public final class GameTests {
    /** How wide, deep and tall each test's space is. tools/make_empty_structure.py writes it. */
    public static final int SIZE = 9;
    private static final int MAX_TICKS = 100;
    /** Long enough for the game to pull a piston in: a block event, then two ticks of movement. */
    private static final int SETTLE = 12;

    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, PistonBreaking.MODID);
    private static final Map<String, Integer> TESTS = new LinkedHashMap<>();

    static {
        test("a_front_on_a_back_becomes_a_real_piston", GameTests::aFrontOnABackBecomesARealPiston);
        test("halves_that_do_not_fit_stay_apart", GameTests::halvesThatDoNotFitStayApart);
        test("a_player_places_the_halves_like_a_piston", GameTests::aPlayerPlacesTheHalvesLikeAPiston);
        test("breaking_a_piston_gives_its_two_halves", GameTests::breakingAPistonGivesItsTwoHalves);
        test("a_back_alone_does_nothing_when_powered", GameTests::aBackAloneDoesNothingWhenPowered);
        test("a_front_alone_is_pushed_and_pulled_like_a_block", GameTests::aFrontAloneIsPushedAndPulledLikeABlock);
        test("a_front_pushed_onto_a_back_becomes_a_piston", GameTests::aFrontPushedOntoABackBecomesAPiston);
        test("the_halves_craft_back_into_pistons", GameTests::theHalvesCraftBackIntoPistons);
        test("an_open_piston_pushed_from_the_side_splits", GameTests::anOpenPistonPushedFromTheSideSplits);
        test("an_open_pistons_head_pushed_from_the_side_splits", GameTests::anOpenPistonsHeadPushedFromTheSideSplits);
        test("a_sticky_piston_pulling_an_open_piston_from_the_side_splits_it", GameTests::aStickyPistonPullingAnOpenPistonFromTheSideSplitsIt);
        test("end_on_pushes_leave_an_open_piston_alone", GameTests::endOnPushesLeaveAnOpenPistonAlone);
        test("a_split_piston_snaps_back_when_its_back_is_pulled_home", GameTests::aSplitPistonSnapsBackWhenItsBackIsPulledHome);
        test("a_back_pushed_in_behind_a_front_becomes_a_piston", GameTests::aBackPushedInBehindAFrontBecomesAPiston);
        test("a_front_pulled_onto_a_back_becomes_a_piston", GameTests::aFrontPulledOntoABackBecomesAPiston);
        test("a_front_carried_on_slime_onto_a_back_becomes_a_piston", GameTests::aFrontCarriedOnSlimeOntoABackBecomesAPiston);
        test("halves_carried_together_on_slime_join_again", GameTests::halvesCarriedTogetherOnSlimeJoinAgain);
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
            PistonBreaking.LOGGER.info("Game test {} started", id(name));
            body.accept(helper);
        });
    }

    public static void register(IEventBus modBus) {
        FUNCTIONS.register(modBus);
        modBus.addListener(GameTests::onRegisterGameTests);
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(PistonBreaking.MODID, name);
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
        PistonBreaking.LOGGER.info("Registered {} game tests", TESTS.size());
    }

    // What tests share

    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
    }

    private static BlockState half(PistonHalf block, Direction facing) {
        return block.defaultBlockState().setValue(PistonHalf.FACING, facing);
    }

    private static BlockState back(Direction facing) {
        return half(PistonBreaking.PISTON_BACK.get(), facing);
    }

    private static BlockState front(Direction facing, boolean sticky) {
        return half((sticky ? PistonBreaking.STICKY_PISTON_FRONT : PistonBreaking.PISTON_FRONT).get(), facing);
    }

    /** Puts a block in place as a player placing it would: with the usual updates. */
    private static void put(GameTestHelper helper, BlockPos pos, BlockState state) {
        helper.getLevel().setBlock(helper.absolutePos(pos), state, Block.UPDATE_ALL);
    }

    private static BlockState at(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockState(pos);
    }

    private static String describe(BlockState state) {
        return state.toString().replace("Block{", "").replace("}", "");
    }

    /** What is wrong with a real piston from the game at this place, or null if there is one, facing this way. */
    private static String notAPiston(GameTestHelper helper, BlockPos pos, Direction facing, boolean sticky, boolean extended) {
        BlockState base = at(helper, pos);
        Block expected = sticky ? Blocks.STICKY_PISTON : Blocks.PISTON;
        if (!base.is(expected)) {
            return "at " + pos.toShortString() + " there is " + describe(base) + ", not a " + (sticky ? "sticky piston" : "piston");
        }
        if (base.getValue(PistonBaseBlock.FACING) != facing || base.getValue(PistonBaseBlock.EXTENDED) != extended) {
            return "the piston at " + pos.toShortString() + " is " + describe(base) + "; it should face " + facing + (extended ? ", pushed out" : ", pulled in");
        }
        BlockState next = at(helper, pos.relative(facing));
        if (extended) {
            if (!next.is(Blocks.PISTON_HEAD) || next.getValue(PistonHeadBlock.FACING) != facing
                    || next.getValue(PistonHeadBlock.TYPE) != (sticky ? PistonType.STICKY : PistonType.DEFAULT)) {
                return "in front of the pushed-out piston at " + pos.toShortString() + " is " + describe(next) + ", not its head";
            }
        }
        return null;
    }

    private static void assertPiston(GameTestHelper helper, BlockPos pos, Direction facing, boolean sticky, boolean extended, String what) {
        String wrong = notAPiston(helper, pos, facing, sticky, extended);
        helper.assertTrue(wrong == null, what + ": " + wrong);
    }

    // The tests

    /**
     * jes (tg 23204) chose "B": a front put on a back makes a piston. Here are four pairs, both
     * kinds of front, placed back first or front first, in four directions. Two have power: they
     * stay pushed out. Two have none: the game pulls them in by itself, and the sticky one pulls
     * the stone in front of it back with it, as only a real sticky piston does.
     */
    private static void aFrontOnABackBecomesARealPiston(GameTestHelper helper) {
        floor(helper);
        // Back first, plain front, facing up, powered by a block of redstone beside it.
        put(helper, new BlockPos(1, 1, 1), Blocks.REDSTONE_BLOCK.defaultBlockState());
        put(helper, new BlockPos(2, 1, 1), back(Direction.UP));
        put(helper, new BlockPos(2, 2, 1), front(Direction.UP, false));
        // Front first, sticky, facing east, no power, a stone in front of it to pull.
        put(helper, new BlockPos(3, 1, 4), front(Direction.EAST, true));
        put(helper, new BlockPos(4, 1, 4), Blocks.STONE.defaultBlockState());
        put(helper, new BlockPos(2, 1, 4), back(Direction.EAST));
        // Back first, plain front, facing north, no power.
        put(helper, new BlockPos(6, 1, 7), back(Direction.NORTH));
        put(helper, new BlockPos(6, 1, 6), front(Direction.NORTH, false));
        // Front first, sticky, facing down, powered from above.
        put(helper, new BlockPos(7, 3, 2), front(Direction.DOWN, true));
        put(helper, new BlockPos(7, 5, 2), Blocks.REDSTONE_BLOCK.defaultBlockState());
        put(helper, new BlockPos(7, 4, 2), back(Direction.DOWN));

        helper.runAfterDelay(SETTLE, () -> {
            assertPiston(helper, new BlockPos(2, 1, 1), Direction.UP, false, true, "A powered back with a front on it");
            assertPiston(helper, new BlockPos(7, 4, 2), Direction.DOWN, true, true, "A powered back with a sticky front under it");
            assertPiston(helper, new BlockPos(2, 1, 4), Direction.EAST, true, false, "An unpowered back with a sticky front, placed front first");
            helper.assertTrue(at(helper, new BlockPos(3, 1, 4)).is(Blocks.STONE) && at(helper, new BlockPos(4, 1, 4)).isAir(),
                    "The new sticky piston didn't pull its stone in: in front of it are " + describe(at(helper, new BlockPos(3, 1, 4))) + " and " + describe(at(helper, new BlockPos(4, 1, 4))));
            assertPiston(helper, new BlockPos(6, 1, 7), Direction.NORTH, false, false, "An unpowered back with a front on it");
            helper.assertTrue(at(helper, new BlockPos(6, 1, 6)).isAir(), "The unpowered piston's head is still out: " + describe(at(helper, new BlockPos(6, 1, 6))));
            helper.succeed();
        });
    }

    /**
     * Controls: a front pointing another way, beside the back, behind it, or a block away, does
     * not join it, and nor does a front on a front or a back on a back. One pair that does fit is
     * among them, to show that snapping is happening in this test at all.
     */
    private static void halvesThatDoNotFitStayApart(GameTestHelper helper) {
        floor(helper);
        List<BlockPos[]> pairs = new ArrayList<>();
        // A front on top of a back that faces up, but the front faces east.
        put(helper, new BlockPos(1, 1, 1), back(Direction.UP));
        put(helper, new BlockPos(1, 2, 1), front(Direction.EAST, false));
        pairs.add(new BlockPos[] {new BlockPos(1, 1, 1), new BlockPos(1, 2, 1)});
        // Facing the same way, but beside it.
        put(helper, new BlockPos(3, 1, 1), back(Direction.UP));
        put(helper, new BlockPos(4, 1, 1), front(Direction.UP, false));
        pairs.add(new BlockPos[] {new BlockPos(3, 1, 1), new BlockPos(4, 1, 1)});
        // Facing the same way, but behind it.
        put(helper, new BlockPos(1, 1, 4), front(Direction.EAST, true));
        put(helper, new BlockPos(2, 1, 4), back(Direction.EAST));
        pairs.add(new BlockPos[] {new BlockPos(2, 1, 4), new BlockPos(1, 1, 4)});
        // Facing the same way, one block apart.
        put(helper, new BlockPos(4, 1, 4), back(Direction.EAST));
        put(helper, new BlockPos(6, 1, 4), front(Direction.EAST, false));
        pairs.add(new BlockPos[] {new BlockPos(4, 1, 4), new BlockPos(6, 1, 4)});
        // Facing each other.
        put(helper, new BlockPos(1, 1, 7), back(Direction.EAST));
        put(helper, new BlockPos(2, 1, 7), front(Direction.WEST, false));
        pairs.add(new BlockPos[] {new BlockPos(1, 1, 7), new BlockPos(2, 1, 7)});
        // A back on a back, and a front on a front.
        put(helper, new BlockPos(7, 1, 1), back(Direction.UP));
        put(helper, new BlockPos(7, 2, 1), back(Direction.UP));
        put(helper, new BlockPos(7, 1, 3), front(Direction.UP, false));
        put(helper, new BlockPos(7, 2, 3), front(Direction.UP, true));
        // The control: a pair that fits.
        put(helper, new BlockPos(5, 1, 7), back(Direction.EAST));
        put(helper, new BlockPos(6, 1, 7), front(Direction.EAST, false));

        helper.runAfterDelay(SETTLE, () -> {
            assertPiston(helper, new BlockPos(5, 1, 7), Direction.EAST, false, false, "The pair that fits, the control in this test");
            for (BlockPos[] pair : pairs) {
                helper.assertTrue(at(helper, pair[0]).is(PistonBreaking.PISTON_BACK.get()) && at(helper, pair[1]).getBlock() instanceof PistonHalf,
                        "Halves that don't fit joined anyway: at " + pair[0].toShortString() + " is " + describe(at(helper, pair[0]))
                                + " and at " + pair[1].toShortString() + " is " + describe(at(helper, pair[1])));
            }
            helper.assertTrue(at(helper, new BlockPos(7, 1, 1)).is(PistonBreaking.PISTON_BACK.get()) && at(helper, new BlockPos(7, 2, 1)).is(PistonBreaking.PISTON_BACK.get()),
                    "A back on a back changed");
            helper.assertTrue(at(helper, new BlockPos(7, 1, 3)).is(PistonBreaking.PISTON_FRONT.get()) && at(helper, new BlockPos(7, 2, 3)).is(PistonBreaking.STICKY_PISTON_FRONT.get()),
                    "A front on a front changed");
            helper.succeed();
        });
    }

    /** A player looking down places a back on the floor, then a front on the back. They face up and become a piston. */
    private static void aPlayerPlacesTheHalvesLikeAPiston(GameTestHelper helper) {
        floor(helper);
        ServerLevel level = helper.getLevel();
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        player.setXRot(90.0F);
        player.setYRot(0.0F);
        BlockPos floorBlock = helper.absolutePos(new BlockPos(4, 0, 4));
        useOnTop(player, PistonBreaking.PISTON_BACK_ITEM.get(), floorBlock);
        BlockState placedBack = level.getBlockState(floorBlock.above());
        helper.assertTrue(placedBack.is(PistonBreaking.PISTON_BACK.get()) && placedBack.getValue(PistonHalf.FACING) == Direction.UP,
                "A player looking down placed " + describe(placedBack) + ", not a piston back facing up");
        useOnTop(player, PistonBreaking.PISTON_FRONT_ITEM.get(), floorBlock.above());
        BlockState placedFront = level.getBlockState(floorBlock.above(2));
        helper.assertTrue(placedFront.is(PistonBreaking.PISTON_FRONT.get()) && placedFront.getValue(PistonHalf.FACING) == Direction.UP,
                "A player looking down placed " + describe(placedFront) + " on the back, not a piston front facing up");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.runAfterDelay(SETTLE, () -> {
            assertPiston(helper, new BlockPos(4, 1, 4), Direction.UP, false, false, "The halves a player placed");
            helper.succeed();
        });
    }

    private static void useOnTop(FakePlayer player, Item item, BlockPos block) {
        ItemStack stack = new ItemStack(item);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(block).add(0.0, 0.5, 0.0), Direction.UP, block, false);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }

    /** Every dropped item in the test's space, by item, after which they are taken away. */
    private static Map<Item, Integer> collectDrops(GameTestHelper helper) {
        AABB space = new AABB(Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(-2, -2, -2))), Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(SIZE + 2, SIZE + 2, SIZE + 2))));
        Map<Item, Integer> drops = new LinkedHashMap<>();
        for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, space)) {
            drops.merge(entity.getItem().getItem(), entity.getItem().getCount(), Integer::sum);
            entity.discard();
        }
        return drops;
    }

    private static void breakAsPlayer(GameTestHelper helper, BlockPos pos) {
        FakePlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.gameMode.destroyBlock(helper.absolutePos(pos));
    }

    private static void assertDrops(GameTestHelper helper, String what, Item back, Item front) {
        Map<Item, Integer> drops = collectDrops(helper);
        Map<Item, Integer> expected = new LinkedHashMap<>();
        expected.put(back, 1);
        if (front != null) {
            expected.put(front, 1);
        }
        helper.assertTrue(drops.equals(expected), what + " dropped " + drops + ", not " + expected);
    }

    /** A pushed-out piston from the game, held out by a block of redstone beside it. */
    private static void pushedOut(GameTestHelper helper, BlockPos pos, Direction facing, boolean sticky, Direction power) {
        put(helper, pos.relative(power), Blocks.REDSTONE_BLOCK.defaultBlockState());
        helper.getLevel().setBlock(helper.absolutePos(pos.relative(facing)), Blocks.PISTON_HEAD.defaultBlockState()
                .setValue(PistonHeadBlock.FACING, facing).setValue(PistonHeadBlock.TYPE, sticky ? PistonType.STICKY : PistonType.DEFAULT), Block.UPDATE_CLIENTS);
        put(helper, pos, (sticky ? Blocks.STICKY_PISTON : Blocks.PISTON).defaultBlockState()
                .setValue(PistonBaseBlock.FACING, facing).setValue(PistonBaseBlock.EXTENDED, true));
    }

    /**
     * "breaks a piston into two parts: piston front and piston back (or sticky piston front for
     * sticky pistons)". A player breaks pistons from the game, pulled in or pushed out, by the
     * base or by the head, and gets one back and one front each time, and no piston. The halves,
     * broken on their own, give themselves.
     */
    private static void breakingAPistonGivesItsTwoHalves(GameTestHelper helper) {
        floor(helper);
        Item back = PistonBreaking.PISTON_BACK_ITEM.get();
        Item front = PistonBreaking.PISTON_FRONT_ITEM.get();
        Item stickyFront = PistonBreaking.STICKY_PISTON_FRONT_ITEM.get();
        collectDrops(helper);

        put(helper, new BlockPos(1, 1, 1), Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.UP));
        breakAsPlayer(helper, new BlockPos(1, 1, 1));
        assertDrops(helper, "A piston, pulled in", back, front);

        put(helper, new BlockPos(1, 1, 4), Blocks.STICKY_PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.NORTH));
        breakAsPlayer(helper, new BlockPos(1, 1, 4));
        assertDrops(helper, "A sticky piston, pulled in", back, stickyFront);

        pushedOut(helper, new BlockPos(4, 1, 1), Direction.UP, false, Direction.WEST);
        assertPiston(helper, new BlockPos(4, 1, 1), Direction.UP, false, true, "The test's own pushed-out piston");
        breakAsPlayer(helper, new BlockPos(4, 2, 1));
        helper.assertTrue(at(helper, new BlockPos(4, 1, 1)).isAir(), "Breaking a piston's head left its base: " + describe(at(helper, new BlockPos(4, 1, 1))));
        assertDrops(helper, "A pushed-out piston, broken by its head", back, front);

        pushedOut(helper, new BlockPos(4, 1, 5), Direction.EAST, true, Direction.SOUTH);
        assertPiston(helper, new BlockPos(4, 1, 5), Direction.EAST, true, true, "The test's own pushed-out sticky piston");
        breakAsPlayer(helper, new BlockPos(4, 1, 5));
        helper.assertTrue(at(helper, new BlockPos(5, 1, 5)).isAir(), "Breaking a sticky piston's base left its head: " + describe(at(helper, new BlockPos(5, 1, 5))));
        assertDrops(helper, "A pushed-out sticky piston, broken by its base", back, stickyFront);

        put(helper, new BlockPos(7, 1, 1), back(Direction.UP));
        breakAsPlayer(helper, new BlockPos(7, 1, 1));
        assertDrops(helper, "A piston back on its own", back, null);
        put(helper, new BlockPos(7, 1, 4), front(Direction.UP, true));
        breakAsPlayer(helper, new BlockPos(7, 1, 4));
        assertDrops(helper, "A sticky piston front on its own", stickyFront, null);
        put(helper, new BlockPos(7, 1, 7), front(Direction.WEST, false));
        breakAsPlayer(helper, new BlockPos(7, 1, 7));
        assertDrops(helper, "A piston front on its own", front, null);
        helper.succeed();
    }

    /**
     * jes (tg 23204): a back "does nothing alone". A powered back with a stone in front of it
     * leaves the stone where it is and stays as it was. Beside it, a piston from the game set up
     * the same way pushes its stone, to show that the power and the stone would do it.
     */
    private static void aBackAloneDoesNothingWhenPowered(GameTestHelper helper) {
        floor(helper);
        BlockState lone = back(Direction.EAST);
        put(helper, new BlockPos(2, 1, 2), lone);
        put(helper, new BlockPos(3, 1, 2), Blocks.STONE.defaultBlockState());
        put(helper, new BlockPos(2, 1, 3), Blocks.REDSTONE_BLOCK.defaultBlockState());
        put(helper, new BlockPos(2, 1, 6), Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
        put(helper, new BlockPos(3, 1, 6), Blocks.STONE.defaultBlockState());
        put(helper, new BlockPos(2, 1, 7), Blocks.REDSTONE_BLOCK.defaultBlockState());
        helper.runAfterDelay(SETTLE, () -> {
            assertPiston(helper, new BlockPos(2, 1, 6), Direction.EAST, false, true, "The control, a piston from the game with the same power");
            helper.assertTrue(at(helper, new BlockPos(4, 1, 6)).is(Blocks.STONE), "The control piston didn't push its stone");
            helper.assertTrue(helper.getLevel().hasNeighborSignal(helper.absolutePos(new BlockPos(2, 1, 2))), "The back isn't powered, so this test shows nothing");
            helper.assertTrue(at(helper, new BlockPos(2, 1, 2)).equals(lone), "A powered back on its own became " + describe(at(helper, new BlockPos(2, 1, 2))));
            helper.assertTrue(at(helper, new BlockPos(3, 1, 2)).is(Blocks.STONE) && at(helper, new BlockPos(4, 1, 2)).isAir(),
                    "Something moved in front of a powered back on its own: " + describe(at(helper, new BlockPos(3, 1, 2))) + ", " + describe(at(helper, new BlockPos(4, 1, 2))));
            helper.succeed();
        });
    }

    /** jes (tg 23204): "normal push". A sticky piston pushes a front along and pulls it back, still facing the way it did. */
    private static void aFrontAloneIsPushedAndPulledLikeABlock(GameTestHelper helper) {
        floor(helper);
        BlockState lone = front(Direction.UP, false);
        put(helper, new BlockPos(1, 1, 4), Blocks.STICKY_PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
        put(helper, new BlockPos(2, 1, 4), lone);
        put(helper, new BlockPos(1, 1, 5), Blocks.REDSTONE_BLOCK.defaultBlockState());
        helper.runAfterDelay(SETTLE, () -> {
            helper.assertTrue(at(helper, new BlockPos(3, 1, 4)).equals(lone),
                    "A powered sticky piston didn't push the front along: one block on is " + describe(at(helper, new BlockPos(3, 1, 4))));
            put(helper, new BlockPos(1, 1, 5), Blocks.AIR.defaultBlockState());
            helper.runAfterDelay(SETTLE, () -> {
                helper.assertTrue(at(helper, new BlockPos(2, 1, 4)).equals(lone) && at(helper, new BlockPos(3, 1, 4)).isAir(),
                        "The sticky piston didn't pull the front back: there are " + describe(at(helper, new BlockPos(2, 1, 4))) + " and " + describe(at(helper, new BlockPos(3, 1, 4))));
                helper.succeed();
            });
        });
    }

    /** A front pushed by a piston onto a back's face joins it, just as one placed there by hand. */
    private static void aFrontPushedOntoABackBecomesAPiston(GameTestHelper helper) {
        floor(helper);
        put(helper, new BlockPos(4, 1, 4), back(Direction.NORTH));
        put(helper, new BlockPos(5, 1, 3), front(Direction.NORTH, false));
        put(helper, new BlockPos(6, 1, 3), Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.WEST));
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(at(helper, new BlockPos(4, 1, 4)).is(PistonBreaking.PISTON_BACK.get()), "The back joined something before the front was pushed");
            put(helper, new BlockPos(6, 1, 2), Blocks.REDSTONE_BLOCK.defaultBlockState());
            helper.runAfterDelay(SETTLE, () -> {
                assertPiston(helper, new BlockPos(4, 1, 4), Direction.NORTH, false, false, "A back with a front pushed onto it");
                helper.succeed();
            });
        });
    }

    private static ItemStack craft(GameTestHelper helper, int width, int height, Item first, Item second) {
        ServerLevel level = helper.getLevel();
        CraftingInput grid = CraftingInput.of(width, height, List.of(new ItemStack(first), new ItemStack(second)));
        return level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, level)
                .map(recipe -> recipe.value().assemble(grid))
                .orElse(ItemStack.EMPTY);
    }

    /** Assumed, not from jes: the halves craft back into a piston, and slime makes a front sticky. */
    private static void theHalvesCraftBackIntoPistons(GameTestHelper helper) {
        Item back = PistonBreaking.PISTON_BACK_ITEM.get();
        Item front = PistonBreaking.PISTON_FRONT_ITEM.get();
        Item stickyFront = PistonBreaking.STICKY_PISTON_FRONT_ITEM.get();
        ItemStack control = craft(helper, 1, 2, Items.SLIME_BALL, Items.PISTON);
        helper.assertTrue(control.is(Items.STICKY_PISTON), "Slime on a piston made " + control + ", so crafting in this test isn't working");
        helper.assertTrue(craft(helper, 2, 1, back, front).is(Items.PISTON), "A back and a front made " + craft(helper, 2, 1, back, front) + ", not a piston");
        helper.assertTrue(craft(helper, 1, 2, front, back).is(Items.PISTON), "A front over a back made " + craft(helper, 1, 2, front, back) + ", not a piston");
        helper.assertTrue(craft(helper, 2, 1, back, stickyFront).is(Items.STICKY_PISTON), "A back and a sticky front made " + craft(helper, 2, 1, back, stickyFront) + ", not a sticky piston");
        helper.assertTrue(craft(helper, 2, 1, front, Items.SLIME_BALL).is(stickyFront), "A front and a slime ball made " + craft(helper, 2, 1, front, Items.SLIME_BALL) + ", not a sticky front");
        helper.assertTrue(craft(helper, 2, 1, front, front).isEmpty(), "Two fronts made " + craft(helper, 2, 1, front, front));
        helper.assertTrue(craft(helper, 2, 1, back, back).isEmpty(), "Two backs made " + craft(helper, 2, 1, back, back));
        helper.succeed();
    }

    // 0.2.0. jes (tg 23214): "we want an open piston that gets pushed from the side by another
    // piston to snap the open piston into the two parts and move the half". And (tg 23217): "they
    // should automatically connect/reconnect if they are placed as they were before".

    private static BlockState piston(Direction facing) {
        return Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, facing);
    }

    private static BlockState stickyPiston(Direction facing) {
        return Blocks.STICKY_PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, facing);
    }

    private static void power(GameTestHelper helper, BlockPos pos) {
        put(helper, pos, Blocks.REDSTONE_BLOCK.defaultBlockState());
    }

    private static void unpower(GameTestHelper helper, BlockPos pos) {
        put(helper, pos, Blocks.AIR.defaultBlockState());
    }

    /** How many blocks of this kind there are in the test's space. */
    private static int count(GameTestHelper helper, Block block) {
        int found = 0;
        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                for (int z = 0; z < SIZE; z++) {
                    found += at(helper, new BlockPos(x, y, z)).is(block) ? 1 : 0;
                }
            }
        }
        return found;
    }

    private static void assertIs(GameTestHelper helper, BlockPos pos, BlockState expected, String what) {
        helper.assertTrue(at(helper, pos).equals(expected), what + ": at " + pos.toShortString() + " is " + describe(at(helper, pos)) + ", not " + describe(expected));
    }

    /** Nothing was made from nothing and nothing was lost: these many halves, and nothing lying on the ground. */
    private static void assertHalves(GameTestHelper helper, int backs, int fronts, int stickyFronts, String what) {
        int b = count(helper, PistonBreaking.PISTON_BACK.get());
        int f = count(helper, PistonBreaking.PISTON_FRONT.get());
        int s = count(helper, PistonBreaking.STICKY_PISTON_FRONT.get());
        helper.assertTrue(b == backs && f == fronts && s == stickyFronts,
                what + ": there are " + b + " backs, " + f + " fronts and " + s + " sticky fronts, not " + backs + ", " + fronts + " and " + stickyFronts);
        Map<Item, Integer> dropped = collectDrops(helper);
        helper.assertTrue(dropped.isEmpty(), what + ": something was dropped: " + dropped);
    }

    /** A piston pushes the body of an open piston from the side: the body moves on as a back, and the head stays as a front. */
    private static void anOpenPistonPushedFromTheSideSplits(GameTestHelper helper) {
        floor(helper);
        pushedOut(helper, new BlockPos(3, 1, 2), Direction.UP, false, Direction.DOWN);
        pushedOut(helper, new BlockPos(3, 1, 6), Direction.UP, true, Direction.DOWN);
        put(helper, new BlockPos(2, 1, 2), piston(Direction.EAST));
        put(helper, new BlockPos(2, 1, 6), piston(Direction.EAST));
        helper.runAfterDelay(SETTLE, () -> {
            assertPiston(helper, new BlockPos(3, 1, 2), Direction.UP, false, true, "Before the push");
            assertPiston(helper, new BlockPos(3, 1, 6), Direction.UP, true, true, "Before the push");
            power(helper, new BlockPos(1, 1, 2));
            power(helper, new BlockPos(1, 1, 6));
            helper.runAfterDelay(SETTLE, () -> {
                assertIs(helper, new BlockPos(4, 1, 2), back(Direction.UP), "An open piston's body pushed from the side");
                assertIs(helper, new BlockPos(3, 2, 2), front(Direction.UP, false), "The head of an open piston whose body was pushed away");
                assertIs(helper, new BlockPos(4, 1, 6), back(Direction.UP), "An open sticky piston's body pushed from the side");
                assertIs(helper, new BlockPos(3, 2, 6), front(Direction.UP, true), "The head of an open sticky piston whose body was pushed away");
                helper.assertTrue(at(helper, new BlockPos(2, 1, 2)).getValue(PistonBaseBlock.EXTENDED), "The pushing piston didn't push out");
                helper.assertTrue(count(helper, Blocks.STICKY_PISTON) == 0 && count(helper, Blocks.PISTON) == 2,
                        "After the split there are " + count(helper, Blocks.PISTON) + " pistons and " + count(helper, Blocks.STICKY_PISTON) + " sticky pistons, not just the 2 that pushed");
                assertHalves(helper, 2, 1, 1, "After two pistons were split");
                helper.succeed();
            });
        });
    }

    /** A piston pushes the head of an open piston from the side: the head moves on as a front, and the body stays as a back. */
    private static void anOpenPistonsHeadPushedFromTheSideSplits(GameTestHelper helper) {
        floor(helper);
        pushedOut(helper, new BlockPos(2, 1, 4), Direction.UP, false, Direction.DOWN);
        put(helper, new BlockPos(1, 2, 4), piston(Direction.EAST));
        helper.runAfterDelay(SETTLE, () -> {
            assertPiston(helper, new BlockPos(2, 1, 4), Direction.UP, false, true, "Before the push");
            power(helper, new BlockPos(0, 2, 4));
            helper.runAfterDelay(SETTLE, () -> {
                assertIs(helper, new BlockPos(3, 2, 4), front(Direction.UP, false), "An open piston's head pushed from the side");
                assertIs(helper, new BlockPos(2, 1, 4), back(Direction.UP), "The body of an open piston whose head was pushed away, still powered");
                assertHalves(helper, 1, 1, 0, "After a head was pushed off");
                helper.succeed();
            });
        });
    }

    /** A sticky piston pulls the body, and another pulls the head, of an open piston from the side: what it pulls comes away as a half. */
    private static void aStickyPistonPullingAnOpenPistonFromTheSideSplitsIt(GameTestHelper helper) {
        floor(helper);
        put(helper, new BlockPos(2, 1, 2), stickyPiston(Direction.EAST));
        power(helper, new BlockPos(1, 1, 2));
        put(helper, new BlockPos(2, 2, 6), stickyPiston(Direction.EAST));
        power(helper, new BlockPos(1, 2, 6));
        helper.runAfterDelay(SETTLE, () -> {
            assertPiston(helper, new BlockPos(2, 1, 2), Direction.EAST, true, true, "The puller, before");
            // The open pistons to pull: one whose body touches the first puller's head, one whose head touches the second's.
            pushedOut(helper, new BlockPos(4, 1, 2), Direction.UP, false, Direction.DOWN);
            pushedOut(helper, new BlockPos(4, 1, 6), Direction.UP, false, Direction.DOWN);
            helper.runAfterDelay(SETTLE, () -> {
                assertPiston(helper, new BlockPos(4, 1, 2), Direction.UP, false, true, "Before the pull");
                assertPiston(helper, new BlockPos(4, 1, 6), Direction.UP, false, true, "Before the pull");
                unpower(helper, new BlockPos(1, 1, 2));
                unpower(helper, new BlockPos(1, 2, 6));
                helper.runAfterDelay(SETTLE, () -> {
                    assertIs(helper, new BlockPos(3, 1, 2), back(Direction.UP), "An open piston's body pulled from the side");
                    assertIs(helper, new BlockPos(4, 2, 2), front(Direction.UP, false), "The head of an open piston whose body was pulled away");
                    assertIs(helper, new BlockPos(3, 2, 6), front(Direction.UP, false), "An open piston's head pulled from the side");
                    assertIs(helper, new BlockPos(4, 1, 6), back(Direction.UP), "The body of an open piston whose head was pulled away");
                    assertHalves(helper, 2, 2, 0, "After two pulls");
                    helper.succeed();
                });
            });
        });
    }

    /**
     * Controls. Pushed end-on, into its head or from behind its body, an open piston stays whole
     * and doesn't move, as in the game without this mod. A closed piston pushed from the side
     * still moves whole.
     */
    private static void endOnPushesLeaveAnOpenPistonAlone(GameTestHelper helper) {
        floor(helper);
        pushedOut(helper, new BlockPos(3, 1, 2), Direction.EAST, false, Direction.SOUTH);
        put(helper, new BlockPos(5, 1, 2), piston(Direction.WEST));
        pushedOut(helper, new BlockPos(3, 1, 6), Direction.EAST, true, Direction.SOUTH);
        put(helper, new BlockPos(2, 1, 6), piston(Direction.EAST));
        put(helper, new BlockPos(6, 1, 4), piston(Direction.UP));
        put(helper, new BlockPos(5, 1, 4), piston(Direction.EAST));
        helper.runAfterDelay(SETTLE, () -> {
            power(helper, new BlockPos(6, 1, 2));
            power(helper, new BlockPos(1, 1, 6));
            power(helper, new BlockPos(5, 1, 5));
            helper.runAfterDelay(SETTLE, () -> {
                assertPiston(helper, new BlockPos(3, 1, 2), Direction.EAST, false, true, "An open piston pushed into its head");
                assertPiston(helper, new BlockPos(3, 1, 6), Direction.EAST, true, true, "An open sticky piston pushed from behind");
                helper.assertTrue(!at(helper, new BlockPos(5, 1, 2)).getValue(PistonBaseBlock.EXTENDED), "A piston pushing into an open piston's head pushed out");
                helper.assertTrue(!at(helper, new BlockPos(2, 1, 6)).getValue(PistonBaseBlock.EXTENDED), "A piston pushing an open piston from behind pushed out");
                assertPiston(helper, new BlockPos(7, 1, 4), Direction.UP, false, false, "A closed piston pushed from the side");
                assertHalves(helper, 0, 0, 0, "After end-on pushes and a closed piston pushed");
                helper.succeed();
            });
        });
    }

    /**
     * A sticky piston pushes an open piston's body away from the side, which splits it, then
     * pulls the back home under its front: they snap together again, and the power still under
     * it keeps the new piston open.
     */
    private static void aSplitPistonSnapsBackWhenItsBackIsPulledHome(GameTestHelper helper) {
        floor(helper);
        pushedOut(helper, new BlockPos(3, 1, 2), Direction.UP, false, Direction.DOWN);
        put(helper, new BlockPos(2, 1, 2), stickyPiston(Direction.EAST));
        helper.runAfterDelay(SETTLE, () -> {
            power(helper, new BlockPos(1, 1, 2));
            helper.runAfterDelay(SETTLE, () -> {
                assertIs(helper, new BlockPos(4, 1, 2), back(Direction.UP), "Pushed from the side by a sticky piston");
                unpower(helper, new BlockPos(1, 1, 2));
                helper.runAfterDelay(SETTLE, () -> {
                    assertPiston(helper, new BlockPos(3, 1, 2), Direction.UP, false, true, "A back pulled home under its front");
                    assertHalves(helper, 0, 0, 0, "After the round trip");
                    helper.succeed();
                });
            });
        });
    }

    /** A back pushed in under a front snaps to it. With no power it then closes, as any piston does. */
    private static void aBackPushedInBehindAFrontBecomesAPiston(GameTestHelper helper) {
        floor(helper);
        put(helper, new BlockPos(3, 1, 2), back(Direction.UP));
        put(helper, new BlockPos(4, 2, 2), front(Direction.UP, false));
        put(helper, new BlockPos(2, 1, 2), piston(Direction.EAST));
        helper.runAfterDelay(2, () -> {
            power(helper, new BlockPos(1, 1, 2));
            helper.runAfterDelay(SETTLE, () -> {
                assertPiston(helper, new BlockPos(4, 1, 2), Direction.UP, false, false, "A back pushed in under a front");
                assertHalves(helper, 0, 0, 0, "After a back was pushed in");
                helper.succeed();
            });
        });
    }

    /** A sticky piston pulls a front onto a back: they snap. */
    private static void aFrontPulledOntoABackBecomesAPiston(GameTestHelper helper) {
        floor(helper);
        put(helper, new BlockPos(7, 2, 6), stickyPiston(Direction.WEST));
        power(helper, new BlockPos(8, 2, 6));
        helper.runAfterDelay(SETTLE, () -> {
            put(helper, new BlockPos(5, 2, 6), front(Direction.UP, false));
            put(helper, new BlockPos(6, 1, 6), back(Direction.UP));
            helper.runAfterDelay(2, () -> {
                unpower(helper, new BlockPos(8, 2, 6));
                helper.runAfterDelay(SETTLE, () -> {
                    assertPiston(helper, new BlockPos(6, 1, 6), Direction.UP, false, false, "A front pulled onto a back");
                    assertHalves(helper, 0, 0, 0, "After a front was pulled on");
                    helper.succeed();
                });
            });
        });
    }

    /** A front stuck to a slime block rides with it onto a back: they snap. */
    private static void aFrontCarriedOnSlimeOntoABackBecomesAPiston(GameTestHelper helper) {
        floor(helper);
        put(helper, new BlockPos(1, 2, 4), piston(Direction.EAST));
        put(helper, new BlockPos(2, 2, 4), Blocks.SLIME_BLOCK.defaultBlockState());
        put(helper, new BlockPos(2, 2, 5), front(Direction.UP, false));
        put(helper, new BlockPos(3, 1, 5), back(Direction.UP));
        helper.runAfterDelay(2, () -> {
            power(helper, new BlockPos(0, 2, 4));
            helper.runAfterDelay(SETTLE, () -> {
                helper.assertTrue(at(helper, new BlockPos(3, 2, 4)).is(Blocks.SLIME_BLOCK), "The slime block didn't move: at 3, 2, 4 is " + describe(at(helper, new BlockPos(3, 2, 4))));
                assertPiston(helper, new BlockPos(3, 1, 5), Direction.UP, false, false, "A front carried on slime onto a back");
                assertHalves(helper, 0, 0, 0, "After a front rode on slime");
                helper.succeed();
            });
        });
    }

    /**
     * Two slime blocks stuck to the side of an open piston, one on its body and one on its head,
     * are pushed: both halves go with them, arrive lined up, and join again (jes, tg 23220). With
     * no power where it arrives, the piston then closes, as any piston does.
     */
    private static void halvesCarriedTogetherOnSlimeJoinAgain(GameTestHelper helper) {
        floor(helper);
        pushedOut(helper, new BlockPos(3, 2, 2), Direction.UP, false, Direction.DOWN);
        put(helper, new BlockPos(2, 2, 2), Blocks.SLIME_BLOCK.defaultBlockState());
        put(helper, new BlockPos(2, 3, 2), Blocks.SLIME_BLOCK.defaultBlockState());
        put(helper, new BlockPos(1, 2, 2), piston(Direction.EAST));
        helper.runAfterDelay(SETTLE, () -> {
            assertPiston(helper, new BlockPos(3, 2, 2), Direction.UP, false, true, "Before the push");
            power(helper, new BlockPos(0, 2, 2));
            helper.runAfterDelay(SETTLE, () -> {
                helper.assertTrue(at(helper, new BlockPos(3, 3, 2)).is(Blocks.SLIME_BLOCK), "The slime didn't move: at 3, 3, 2 is " + describe(at(helper, new BlockPos(3, 3, 2))));
                assertPiston(helper, new BlockPos(4, 2, 2), Direction.UP, false, false, "Both halves carried together on slime");
                assertHalves(helper, 0, 0, 0, "After both halves rode on slime");
                helper.succeed();
            });
        });
    }
}
