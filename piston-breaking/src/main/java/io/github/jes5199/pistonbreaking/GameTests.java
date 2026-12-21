package io.github.jes5199.pistonbreaking;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.function.Consumer;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.PistonType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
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
    /** The tests that need room for an unfolded telescoping piston run in a space this big: tools/make_empty_structure.py writes it too. */
    public static final int BIG = 16;
    private static final java.util.Set<String> BIG_TESTS = new java.util.HashSet<>();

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
        // Telescoping pistons, milestone 1 (EXPANDERS.md).
        test("expanders_install_on_pistons_and_are_used_up", GameTests::expandersInstallOnPistonsAndAreUsedUp);
        test("taking_off_an_expander_gives_it_back", GameTests::takingOffAnExpanderGivesItBack);
        test("taking_off_the_last_expander_leaves_a_piston", GameTests::takingOffTheLastExpanderLeavesAPiston);
        test("an_expander_that_would_cross_the_path_is_refused", GameTests::anExpanderThatWouldCrossThePathIsRefused);
        test("a_broken_telescoping_piston_falls_apart", GameTests::aBrokenTelescopingPistonFallsApart);
        test("the_expander_recipes", GameTests::theExpanderRecipes);
        test("sneaking_takes_parts_off_even_with_an_expander_in_hand", GameTests::sneakingTakesPartsOffEvenWithAnExpanderInHand);
        // Telescoping pistons, milestone 2: the movement (EXPANDERS.md D8, D10 to D16, D19).
        bigTest("eight_straight_expanders_go_out_and_fold_away", 200, GameTests::eightStraightExpandersGoOutAndFoldAway);
        bigTest("the_shaft_bends_all_four_ways_across", 200, GameTests::theShaftBendsAllFourWaysAcross);
        bigTest("the_shaft_bends_up_and_down_and_across_from_up", 200, GameTests::theShaftBendsUpAndDownAndAcrossFromUp);
        bigTest("forward_three_up_forward_two_right_and_on", 200, GameTests::forwardThreeUpForwardTwoRightAndOn);
        bigTest("a_long_winding_shaft_goes_out_and_folds_away", 300, GameTests::aLongWindingShaftGoesOutAndFoldsAway);
        bigTest("a_pushed_block_turns_with_the_shaft", 200, GameTests::aPushedBlockTurnsWithTheShaft);
        bigTest("obsidian_stops_the_head_until_it_is_gone", 300, GameTests::obsidianStopsTheHeadUntilItIsGone);
        bigTest("power_turned_off_and_on_part_way_reverses_it", 300, GameTests::powerTurnedOffAndOnPartWayReversesIt);
        bigTest("breaking_any_part_makes_it_fall_apart_and_leaves_nothing", 300, GameTests::breakingAnyPartMakesItFallApartAndLeavesNothing);
        bigTest("a_telescoping_piston_saved_and_loaded_carries_on", 300, GameTests::aTelescopingPistonSavedAndLoadedCarriesOn);
        bigTest("other_pistons_cant_push_the_shaft", 200, GameTests::otherPistonsCantPushTheShaft);
        bigTest("the_head_splits_an_open_piston_from_the_side", 200, GameTests::theHeadSplitsAnOpenPistonFromTheSide);
        bigTest("a_sticky_head_pulls_a_block_back_round_the_bend", 300, GameTests::aStickyHeadPullsABlockBackRoundTheBend);
        // A playtester standing on one facing up was left behind (EXPANDERS.md D21).
        bigTest("what_stands_on_the_head_is_carried_and_what_is_in_front_is_pushed", 200, GameTests::whatStandsOnTheHeadIsCarriedAndWhatIsInFrontIsPushed);
        // Milestone 3: what the preview (D4) needs on the client.
        test("a_telescoping_pistons_parts_are_sent_to_players", GameTests::aTelescopingPistonsPartsAreSentToPlayers);
        // Saying what happened (EXPANDERS.md D1, D3): a playtester couldn't tell where expanders go.
        test("a_missed_use_says_where_expanders_go_and_changes_nothing", GameTests::aMissedUseSaysWhereExpandersGoAndChangesNothing);
        test("an_expander_in_hand_still_opens_chests_doors_and_crafting_tables", GameTests::anExpanderInHandStillOpensChestsDoorsAndCraftingTables);
        test("installing_and_taking_off_say_how_many", GameTests::installingAndTakingOffSayHowMany);
        // Placing expanders, assembling from pieces, and falling apart (EXPANDERS.md D8, D22 to D27).
        bigTest("chains_assemble_whatever_is_put_down_last", 300, GameTests::chainsAssembleWhateverIsPutDownLast);
        bigTest("powered_chains_stay_out_and_a_sticky_one_is_sticky", 300, GameTests::poweredChainsStayOutAndAStickyOneIsSticky);
        bigTest("chains_that_do_not_line_up_stay_apart", 200, GameTests::chainsThatDoNotLineUpStayApart);
        bigTest("a_chain_over_the_limit_stays_apart", 400, GameTests::aChainOverTheLimitStaysApart);
        bigTest("a_pushed_expander_completes_a_chain", 200, GameTests::aPushedExpanderCompletesAChain);
        test("breaking_a_loose_expander_drops_itself", GameTests::breakingALooseExpanderDropsItself);
        test("placing_expanders_sets_their_ends", GameTests::placingExpandersSetsTheirEnds);
        test("picking_a_telescoping_piston_gives_the_one_item", GameTests::pickingATelescopingPistonGivesTheOneItem);
        bigTest("an_old_telescoping_piston_item_still_places_and_works", 300, GameTests::anOldTelescopingPistonItemStillPlacesAndWorks);
    }

    private GameTests() {
    }

    private static void test(String name, Consumer<GameTestHelper> body) {
        test(name, MAX_TICKS, body);
    }

    /** A test in the big space. */
    private static void bigTest(String name, int maxTicks, Consumer<GameTestHelper> body) {
        BIG_TESTS.add(name);
        test(name, maxTicks, body);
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
        for (Map.Entry<String, Integer> test : TESTS.entrySet()) {
            String name = test.getKey();
            Identifier structure = id(BIG_TESTS.contains(name) ? "gametest_big" : "gametest_empty");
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

    // Telescoping pistons, milestone 1: installing and taking off expanders, the drop, and the
    // recipes (EXPANDERS.md D1, D2, D3, D5, D7, D8, D9, D17). No movement yet.

    private static final ExpanderPath.Part STRAIGHT = ExpanderPath.Part.straight();

    private static ExpanderPath.Part bend(ExpanderPath.Dir toward) {
        return ExpanderPath.Part.bend(toward);
    }

    /** The game's stand-in player, in survival, with nothing in its pockets, standing up, looking this way (pitch: + is down; yaw 0 is south, 90 west). */
    private static FakePlayer survivalPlayer(GameTestHelper helper, float pitch, float yaw) {
        FakePlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        player.setShiftKeyDown(false);
        player.setXRot(pitch);
        player.setYRot(yaw);
        return player;
    }

    /** Right-clicks the top of this block with this stack in the main hand, as the game does for a player: through the game mode, so mods' click events fire. */
    private static InteractionResult rightClick(GameTestHelper helper, FakePlayer player, BlockPos pos, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos block = helper.absolutePos(pos);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(block).add(0.0, 0.5, 0.0), Direction.UP, block, false);
        return player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, hit);
    }

    /** The parts of the telescoping piston at this place, or null if there isn't one. */
    private static List<ExpanderPath.Part> partsAt(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof TelescopingPistonBlockEntity piston ? piston.parts() : null;
    }

    private static void assertTelescoping(GameTestHelper helper, BlockPos pos, boolean sticky, Direction facing, List<ExpanderPath.Part> parts, String what) {
        BlockState state = at(helper, pos);
        Block expected = TelescopingPistonBlock.telescopingFor(sticky);
        helper.assertTrue(state.is(expected) && state.getValue(TelescopingPistonBlock.FACING) == facing,
                what + ": at " + pos.toShortString() + " is " + describe(state) + ", not a " + (sticky ? "sticky " : "") + "telescoping piston facing " + facing);
        helper.assertTrue(parts.equals(partsAt(helper, pos)), what + ": the parts are " + partsAt(helper, pos) + ", not " + parts);
    }

    private static int countInInventory(FakePlayer player, Item item) {
        int found = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            found += stack.is(item) ? stack.getCount() : 0;
        }
        return found;
    }

    /** Puts a folded telescoping piston here with these parts, as if they had been installed. */
    private static void telescoping(GameTestHelper helper, BlockPos pos, boolean sticky, Direction facing, List<ExpanderPath.Part> parts) {
        put(helper, pos, TelescopingPistonBlock.telescopingFor(sticky).defaultBlockState().setValue(TelescopingPistonBlock.FACING, facing));
        ((TelescopingPistonBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos))).setParts(parts);
    }

    /**
     * D1, D2. A survival player puts a straight expander on a piston facing east, then a bent one
     * while looking south: the piston becomes a telescoping piston facing east with a straight
     * part and a bend south, and each expander is used up. A sticky piston facing up, given a bent
     * expander by a player looking west and a little up, turns west: up doesn't count when the
     * shaft goes up.
     */
    private static void expandersInstallOnPistonsAndAreUsedUp(GameTestHelper helper) {
        floor(helper);
        put(helper, new BlockPos(2, 1, 4), piston(Direction.EAST));
        put(helper, new BlockPos(6, 1, 4), stickyPiston(Direction.UP));
        FakePlayer player = survivalPlayer(helper, 0.0F, 0.0F);
        ItemStack straights = new ItemStack(PistonBreaking.PISTON_EXPANDER.get(), 2);
        ItemStack bents = new ItemStack(PistonBreaking.BENT_PISTON_EXPANDER.get(), 2);

        rightClick(helper, player, new BlockPos(2, 1, 4), straights);
        assertTelescoping(helper, new BlockPos(2, 1, 4), false, Direction.EAST, List.of(STRAIGHT), "A piston given a straight expander");
        helper.assertTrue(straights.getCount() == 1, "Installing a straight expander in survival left " + straights.getCount() + " of 2, not 1");
        rightClick(helper, player, new BlockPos(2, 1, 4), bents);
        assertTelescoping(helper, new BlockPos(2, 1, 4), false, Direction.EAST, List.of(STRAIGHT, bend(ExpanderPath.Dir.SOUTH)), "Then a bent expander, looking south");
        helper.assertTrue(bents.getCount() == 1, "Installing a bent expander in survival left " + bents.getCount() + " of 2, not 1");

        player.setXRot(-30.0F);
        player.setYRot(90.0F);
        rightClick(helper, player, new BlockPos(6, 1, 4), bents);
        assertTelescoping(helper, new BlockPos(6, 1, 4), true, Direction.UP, List.of(bend(ExpanderPath.Dir.WEST)), "A sticky piston facing up given a bent expander, looking west and up");
        helper.assertTrue(bents.isEmpty(), "The last bent expander wasn't used up: " + bents);
        helper.succeed();
    }

    /** D3. Sneaking with an empty hand takes the last part off and gives it back. */
    private static void takingOffAnExpanderGivesItBack(GameTestHelper helper) {
        floor(helper);
        put(helper, new BlockPos(4, 1, 4), piston(Direction.EAST));
        FakePlayer player = survivalPlayer(helper, 0.0F, 0.0F);
        rightClick(helper, player, new BlockPos(4, 1, 4), new ItemStack(PistonBreaking.PISTON_EXPANDER.get()));
        rightClick(helper, player, new BlockPos(4, 1, 4), new ItemStack(PistonBreaking.BENT_PISTON_EXPANDER.get()));
        assertTelescoping(helper, new BlockPos(4, 1, 4), false, Direction.EAST, List.of(STRAIGHT, bend(ExpanderPath.Dir.SOUTH)), "Before taking one off");
        helper.assertTrue(countInInventory(player, PistonBreaking.BENT_PISTON_EXPANDER.get()) == 0, "The player had a bent expander before taking one off");

        player.setShiftKeyDown(true);
        rightClick(helper, player, new BlockPos(4, 1, 4), ItemStack.EMPTY);
        player.setShiftKeyDown(false);
        assertTelescoping(helper, new BlockPos(4, 1, 4), false, Direction.EAST, List.of(STRAIGHT), "After taking the last part off");
        helper.assertTrue(countInInventory(player, PistonBreaking.BENT_PISTON_EXPANDER.get()) == 1,
                "Taking off a bent expander gave the player " + countInInventory(player, PistonBreaking.BENT_PISTON_EXPANDER.get()) + " of them, not 1");
        helper.assertTrue(countInInventory(player, PistonBreaking.PISTON_EXPANDER.get()) == 0, "Taking off the bend gave back a straight expander too");
        helper.assertTrue(collectDrops(helper).isEmpty(), "Taking off an expander dropped something");
        helper.succeed();
    }

    /** D3. Taking off the only expander leaves the game's own piston, facing the same way. */
    private static void takingOffTheLastExpanderLeavesAPiston(GameTestHelper helper) {
        floor(helper);
        put(helper, new BlockPos(2, 1, 4), piston(Direction.NORTH));
        put(helper, new BlockPos(6, 1, 4), stickyPiston(Direction.UP));
        FakePlayer player = survivalPlayer(helper, 0.0F, 0.0F);
        rightClick(helper, player, new BlockPos(2, 1, 4), new ItemStack(PistonBreaking.PISTON_EXPANDER.get()));
        rightClick(helper, player, new BlockPos(6, 1, 4), new ItemStack(PistonBreaking.PISTON_EXPANDER.get()));
        assertTelescoping(helper, new BlockPos(2, 1, 4), false, Direction.NORTH, List.of(STRAIGHT), "Before");
        assertTelescoping(helper, new BlockPos(6, 1, 4), true, Direction.UP, List.of(STRAIGHT), "Before");

        // Counted after each: the part given back can land in the empty hand, which the next click empties.
        player.setShiftKeyDown(true);
        rightClick(helper, player, new BlockPos(2, 1, 4), ItemStack.EMPTY);
        int first = countInInventory(player, PistonBreaking.PISTON_EXPANDER.get());
        player.getInventory().clearContent();
        rightClick(helper, player, new BlockPos(6, 1, 4), ItemStack.EMPTY);
        int second = countInInventory(player, PistonBreaking.PISTON_EXPANDER.get());
        player.setShiftKeyDown(false);
        assertPiston(helper, new BlockPos(2, 1, 4), Direction.NORTH, false, false, "A telescoping piston with its last expander taken off");
        assertPiston(helper, new BlockPos(6, 1, 4), Direction.UP, true, false, "A sticky telescoping piston with its last expander taken off");
        helper.assertTrue(first == 1 && second == 1, "Taking off the last straight expander gave back " + first + " and " + second + ", not 1 each");
        helper.assertTrue(count(helper, PistonBreaking.TELESCOPING_PISTON.get()) + count(helper, PistonBreaking.STICKY_TELESCOPING_PISTON.get()) == 0, "A telescoping piston is left");
        helper.succeed();
    }

    /**
     * D5, D7. An expander that would make the path cross itself, or go through the base, is
     * refused, and nothing is used up; so is one put on a piston that is pushed out. The control:
     * the same player and stack, on a path where the bend fits, installs it.
     */
    private static void anExpanderThatWouldCrossThePathIsRefused(GameTestHelper helper) {
        floor(helper);
        // Facing east: two straight, north, west. A bend south would bring the head back onto the second expander.
        List<ExpanderPath.Part> loop = List.of(STRAIGHT, STRAIGHT, bend(ExpanderPath.Dir.NORTH), bend(ExpanderPath.Dir.WEST));
        telescoping(helper, new BlockPos(1, 1, 7), false, Direction.EAST, loop);
        // Facing east: up, west. A bend down would put the head on the base.
        List<ExpanderPath.Part> overTheTop = List.of(bend(ExpanderPath.Dir.UP), bend(ExpanderPath.Dir.WEST));
        telescoping(helper, new BlockPos(1, 1, 2), true, Direction.EAST, overTheTop);
        pushedOut(helper, new BlockPos(6, 1, 2), Direction.UP, false, Direction.WEST);
        telescoping(helper, new BlockPos(6, 1, 6), false, Direction.EAST, List.of(STRAIGHT));
        FakePlayer player = survivalPlayer(helper, 0.0F, 0.0F);
        ItemStack bents = new ItemStack(PistonBreaking.BENT_PISTON_EXPANDER.get(), 3);
        ItemStack straights = new ItemStack(PistonBreaking.PISTON_EXPANDER.get(), 1);

        InteractionResult crossing = rightClick(helper, player, new BlockPos(1, 1, 7), bents);
        assertTelescoping(helper, new BlockPos(1, 1, 7), false, Direction.EAST, loop, "A bend that would cross the path");
        helper.assertTrue(bents.getCount() == 3, "A refused bend was used up: " + bents.getCount() + " of 3 left");
        helper.assertTrue(!crossing.consumesAction(), "A refused bend was reported as done: " + crossing);

        player.setXRot(90.0F);
        rightClick(helper, player, new BlockPos(1, 1, 2), bents);
        assertTelescoping(helper, new BlockPos(1, 1, 2), true, Direction.EAST, overTheTop, "A bend that would go through the base");
        helper.assertTrue(bents.getCount() == 3, "A bend into the base was used up: " + bents.getCount() + " of 3 left");

        rightClick(helper, player, new BlockPos(6, 1, 2), straights);
        assertPiston(helper, new BlockPos(6, 1, 2), Direction.UP, false, true, "A pushed-out piston given an expander");
        helper.assertTrue(straights.getCount() == 1, "An expander put on a pushed-out piston was used up");

        // The control.
        player.setXRot(0.0F);
        rightClick(helper, player, new BlockPos(6, 1, 6), bents);
        assertTelescoping(helper, new BlockPos(6, 1, 6), false, Direction.EAST, List.of(STRAIGHT, bend(ExpanderPath.Dir.SOUTH)), "The control, a bend that fits");
        helper.assertTrue(bents.getCount() == 2, "The control bend wasn't used up: " + bents.getCount() + " of 3 left");
        helper.succeed();
    }

    /** Every dropped stack in the test's space, after which they are taken away. */
    private static List<ItemStack> collectDropStacks(GameTestHelper helper) {
        AABB space = new AABB(Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(-2, -2, -2))), Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(SIZE + 2, SIZE + 2, SIZE + 2))));
        List<ItemStack> drops = new ArrayList<>();
        for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, space)) {
            drops.add(entity.getItem().copy());
            entity.discard();
        }
        return drops;
    }

    /** What a telescoping piston with these parts falls apart into (D8): a back, its front, and its expanders. */
    private static Map<Item, Integer> piecesOf(boolean sticky, List<ExpanderPath.Part> parts) {
        Map<Item, Integer> pieces = new LinkedHashMap<>();
        pieces.put(PistonBreaking.PISTON_BACK_ITEM.get(), 1);
        pieces.put((sticky ? PistonBreaking.STICKY_PISTON_FRONT_ITEM : PistonBreaking.PISTON_FRONT_ITEM).get(), 1);
        for (ExpanderPath.Part part : parts) {
            pieces.merge(part.type() == ExpanderPath.PartType.STRAIGHT ? PistonBreaking.PISTON_EXPANDER.get() : PistonBreaking.BENT_PISTON_EXPANDER.get(), 1, Integer::sum);
        }
        return pieces;
    }

    /**
     * D8 (revised). A survival player breaks a folded telescoping piston, plain and sticky: it falls
     * apart into a Piston Back, its Front, and one item for each expander, and nothing else.
     */
    private static void aBrokenTelescopingPistonFallsApart(GameTestHelper helper) {
        floor(helper);
        collectDrops(helper);
        put(helper, new BlockPos(2, 1, 2), piston(Direction.EAST));
        FakePlayer player = survivalPlayer(helper, 0.0F, 0.0F);
        rightClick(helper, player, new BlockPos(2, 1, 2), new ItemStack(PistonBreaking.PISTON_EXPANDER.get()));
        rightClick(helper, player, new BlockPos(2, 1, 2), new ItemStack(PistonBreaking.BENT_PISTON_EXPANDER.get()));
        List<ExpanderPath.Part> parts = List.of(STRAIGHT, bend(ExpanderPath.Dir.SOUTH));
        assertTelescoping(helper, new BlockPos(2, 1, 2), false, Direction.EAST, parts, "Before breaking");

        breakAsPlayer(helper, new BlockPos(2, 1, 2));
        helper.assertTrue(at(helper, new BlockPos(2, 1, 2)).isAir(), "The telescoping piston wasn't broken: " + describe(at(helper, new BlockPos(2, 1, 2))));
        Map<Item, Integer> drops = collectDrops(helper);
        helper.assertTrue(drops.equals(piecesOf(false, parts)), "Breaking a folded telescoping piston dropped " + drops + ", not " + piecesOf(false, parts));

        List<ExpanderPath.Part> stickyParts = List.of(STRAIGHT, STRAIGHT, bend(ExpanderPath.Dir.UP), bend(ExpanderPath.Dir.WEST), STRAIGHT);
        telescoping(helper, new BlockPos(6, 1, 6), true, Direction.EAST, stickyParts);
        breakAsPlayer(helper, new BlockPos(6, 1, 6));
        drops = collectDrops(helper);
        helper.assertTrue(drops.equals(piecesOf(true, stickyParts)), "Breaking a folded sticky telescoping piston dropped " + drops + ", not " + piecesOf(true, stickyParts));
        helper.succeed();
    }

    /** A 3 by 3 grid from rows of W (planks, oak and birch by turns, to show any planks will do), R (redstone) and . (nothing). */
    private static ItemStack craft3x3(GameTestHelper helper, String... rows) {
        List<ItemStack> grid = new ArrayList<>();
        int planks = 0;
        for (String row : rows) {
            for (char c : row.toCharArray()) {
                grid.add(switch (c) {
                    case 'W' -> new ItemStack(planks++ % 2 == 0 ? Items.OAK_PLANKS : Items.BIRCH_PLANKS);
                    case 'R' -> new ItemStack(Items.REDSTONE);
                    default -> ItemStack.EMPTY;
                });
            }
        }
        ServerLevel level = helper.getLevel();
        CraftingInput input = CraftingInput.of(3, 3, grid);
        return level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input))
                .orElse(ItemStack.EMPTY);
    }

    /** D17: the recipes from the brief. The bent expander's L of redstone in all four turns makes the same item. */
    private static void theExpanderRecipes(GameTestHelper helper) {
        Item straight = PistonBreaking.PISTON_EXPANDER.get();
        Item bent = PistonBreaking.BENT_PISTON_EXPANDER.get();
        ItemStack made = craft3x3(helper, "WWW", "RRR", "WWW");
        helper.assertTrue(made.is(straight) && made.getCount() == 1, "WWW RRR WWW made " + made + ", not one piston expander");
        for (String[] l : List.of(new String[] {"WRW", "RRW", "WWW"}, new String[] {"WRW", "WRR", "WWW"}, new String[] {"WWW", "RRW", "WRW"}, new String[] {"WWW", "WRR", "WRW"})) {
            made = craft3x3(helper, l);
            helper.assertTrue(made.is(bent) && made.getCount() == 1, Arrays.toString(l) + " made " + made + ", not one bent piston expander");
        }
        // Controls: a plank short, or the redstone running down instead of across, makes nothing of these.
        made = craft3x3(helper, "WWW", "RRR", "WW.");
        helper.assertTrue(!made.is(straight) && !made.is(bent), "WWW RRR WW. made " + made);
        made = craft3x3(helper, "WRW", "WRW", "WRW");
        helper.assertTrue(!made.is(straight) && !made.is(bent), "WRW WRW WRW made " + made);
        helper.assertTrue(craft(helper, 1, 2, Items.SLIME_BALL, Items.PISTON).is(Items.STICKY_PISTON), "The control: slime on a piston no longer makes a sticky piston");
        helper.succeed();
    }

    /**
     * D3. Sneaking takes the last part off even with an expander in the hand. The part given
     * back lands in that hand, and the next sneaking click takes off another rather than putting
     * it back on. A plain click with an expander installs it, the control.
     */
    private static void sneakingTakesPartsOffEvenWithAnExpanderInHand(GameTestHelper helper) {
        floor(helper);
        BlockPos pos = new BlockPos(4, 1, 4);
        put(helper, pos, piston(Direction.EAST));
        FakePlayer player = survivalPlayer(helper, 0.0F, 0.0F);
        Item expander = PistonBreaking.PISTON_EXPANDER.get();
        rightClick(helper, player, pos, new ItemStack(expander, 3));
        clickWithHand(helper, player, pos);
        assertTelescoping(helper, pos, false, Direction.EAST, List.of(STRAIGHT, STRAIGHT), "Two plain clicks with expanders");
        helper.assertTrue(countInInventory(player, expander) == 1, "Installing two of three left " + countInInventory(player, expander));

        player.setShiftKeyDown(true);
        clickWithHand(helper, player, pos);
        assertTelescoping(helper, pos, false, Direction.EAST, List.of(STRAIGHT), "A sneaking click holding an expander");
        clickWithHand(helper, player, pos);
        assertPiston(helper, pos, Direction.EAST, false, false, "A second sneaking click, holding the expanders given back");
        clickWithHand(helper, player, pos);
        assertPiston(helper, pos, Direction.EAST, false, false, "A sneaking click with expanders on a plain piston");
        player.setShiftKeyDown(false);
        helper.assertTrue(countInInventory(player, expander) == 3, "After taking both off the player has " + countInInventory(player, expander) + " expanders, not 3");
        helper.assertTrue(collectDrops(helper).isEmpty(), "Taking expanders off dropped something");
        clickWithHand(helper, player, pos);
        assertTelescoping(helper, pos, false, Direction.EAST, List.of(STRAIGHT), "The control: a plain click installs again");
        helper.succeed();
    }

    /** Right-clicks the top of this block with whatever the player holds now. */
    private static InteractionResult clickWithHand(GameTestHelper helper, FakePlayer player, BlockPos pos) {
        BlockPos block = helper.absolutePos(pos);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(block).add(0.0, 0.5, 0.0), Direction.UP, block, false);
        return player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
    }

    // Telescoping pistons, milestone 2: the movement. These run in the big space.

    private static void bigFloor(GameTestHelper helper) {
        for (int x = 0; x < BIG; x++) {
            for (int z = 0; z < BIG; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
    }

    /** One telescoping piston for a test: where it is, which way it faces, its parts, and the block that powers it (a block of redstone goes there). */
    private record Rig(BlockPos base, Direction facing, boolean sticky, List<ExpanderPath.Part> parts, BlockPos power) {
        Rig(BlockPos base, Direction facing, List<ExpanderPath.Part> parts) {
            this(base, facing, false, parts, base.relative(facing.getOpposite()));
        }

        int fullyOut() {
            return parts.size() + 1;
        }

        /** The places its path takes, base first, in the test's own positions. */
        List<BlockPos> cells() {
            List<BlockPos> cells = new ArrayList<>();
            for (ExpanderPath.Node node : ExpanderPath.unfold(ExpanderParts.dir(facing), parts)) {
                cells.add(base.offset(node.pos().x(), node.pos().y(), node.pos().z()));
            }
            return cells;
        }
    }

    private static List<ExpanderPath.Part> straights(int n) {
        List<ExpanderPath.Part> parts = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            parts.add(STRAIGHT);
        }
        return parts;
    }

    /** Sets the rig up, folded and unpowered, after checking that its path is allowed and that the space it will take is empty and inside the test. */
    private static void build(GameTestHelper helper, Rig rig) {
        checkRoom(helper, rig);
        telescoping(helper, rig.base(), rig.sticky(), rig.facing(), rig.parts());
    }

    /** Checks that the rig's path is allowed and that the space it will take is empty and inside the test. */
    private static void checkRoom(GameTestHelper helper, Rig rig) {
        ExpanderPath.Problem problem = ExpanderPath.check(ExpanderParts.dir(rig.facing()), rig.parts(), ExpanderPath.MAX_MAX_EXPANDERS);
        helper.assertTrue(problem == null, "The test's own path " + rig.parts() + " is refused: " + problem);
        for (BlockPos cell : rig.cells()) {
            helper.assertTrue(cell.getX() >= 0 && cell.getX() < BIG && cell.getY() >= 1 && cell.getY() < BIG && cell.getZ() >= 0 && cell.getZ() < BIG,
                    "The test's own path leaves its space at " + cell.toShortString());
            helper.assertTrue(at(helper, cell).isAir(), "The test's own path is blocked at " + cell.toShortString() + " by " + describe(at(helper, cell)));
        }
    }

    private static TelescopingPistonBlockEntity entityAt(GameTestHelper helper, BlockPos pos) {
        BlockEntity entity = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        helper.assertTrue(entity instanceof TelescopingPistonBlockEntity, "At " + pos.toShortString() + " is " + describe(at(helper, pos)) + ", not a telescoping piston");
        return (TelescopingPistonBlockEntity) entity;
    }

    /** What is wrong with this piston being out exactly this far with its shaft all in place, or null if nothing is. */
    private static String notOut(GameTestHelper helper, Rig rig, int progress) {
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(rig.base())) instanceof TelescopingPistonBlockEntity piston)) {
            return "at " + rig.base().toShortString() + " is " + describe(at(helper, rig.base())) + ", not a telescoping piston";
        }
        if (piston.progress() != progress) {
            return "the piston at " + rig.base().toShortString() + " is " + piston.progress() + " out, not " + progress;
        }
        List<ExpanderPath.Node> path = piston.path();
        for (int k = 1; k < path.size(); k++) {
            BlockPos pos = piston.at(path, k);
            BlockState state = helper.getLevel().getBlockState(pos);
            if (k <= progress && !state.equals(piston.expectedState(path, k))) {
                return "path[" + k + "] at " + helper.relativePos(pos).toShortString() + " is " + describe(state) + ", not " + describe(piston.expectedState(path, k));
            }
            if (k > progress && (state.getBlock() instanceof ExpanderPartBlock || state.is(Blocks.MOVING_PISTON))) {
                return "beyond the head, path[" + k + "] at " + helper.relativePos(pos).toShortString() + " is " + describe(state);
            }
        }
        if (at(helper, rig.base()).getValue(TelescopingPistonBlock.EXTENDED) != (progress > 0)) {
            return "the base is " + describe(at(helper, rig.base()));
        }
        return null;
    }

    private static void assertOut(GameTestHelper helper, Rig rig, int progress, String what) {
        String wrong = notOut(helper, rig, progress);
        helper.assertTrue(wrong == null, what + ": " + wrong);
    }

    private static int countBig(GameTestHelper helper, Predicate<BlockState> which) {
        int found = 0;
        for (int x = 0; x < BIG; x++) {
            for (int y = 0; y < BIG; y++) {
                for (int z = 0; z < BIG; z++) {
                    found += which.test(at(helper, new BlockPos(x, y, z))) ? 1 : 0;
                }
            }
        }
        return found;
    }

    /** Blocks of shaft, elbows and heads anywhere in the space, and blocks moving. */
    private static int partsLeft(GameTestHelper helper) {
        return countBig(helper, state -> state.getBlock() instanceof ExpanderPartBlock || state.is(Blocks.MOVING_PISTON));
    }

    private static List<ItemStack> collectBigDrops(GameTestHelper helper) {
        AABB space = new AABB(Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(-3, -3, -3))), Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(BIG + 3, BIG + 3, BIG + 3))));
        List<ItemStack> drops = new ArrayList<>();
        for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, space)) {
            drops.add(entity.getItem().copy());
            entity.discard();
        }
        return drops;
    }

    /** Folded, with no shaft, elbow, head or moving block anywhere in the space, and nothing dropped. */
    private static void assertFoldedAway(GameTestHelper helper, List<Rig> rigs, String what) {
        for (Rig rig : rigs) {
            assertOut(helper, rig, 0, what);
        }
        helper.assertTrue(partsLeft(helper) == 0, what + ": " + partsLeft(helper) + " blocks of shaft or moving blocks are left");
        List<ItemStack> drops = collectBigDrops(helper);
        helper.assertTrue(drops.isEmpty(), what + ": something was dropped: " + drops);
    }

    private static void powerAll(GameTestHelper helper, List<Rig> rigs) {
        for (Rig rig : rigs) {
            power(helper, rig.power());
        }
    }

    private static void unpowerAll(GameTestHelper helper, List<Rig> rigs) {
        for (Rig rig : rigs) {
            unpower(helper, rig.power());
        }
    }

    /** Builds the rigs, powers them, waits until every one is all the way out, takes the power away, and waits until they have folded away leaving nothing. */
    private static void roundTrip(GameTestHelper helper, List<Rig> rigs, String what) {
        bigFloor(helper);
        for (Rig rig : rigs) {
            build(helper, rig);
        }
        helper.startSequence()
                .thenExecute(() -> powerAll(helper, rigs))
                .thenWaitUntil(() -> rigs.forEach(rig -> assertOut(helper, rig, rig.fullyOut(), what + ", all the way out")))
                .thenExecute(() -> helper.assertTrue(collectBigDrops(helper).isEmpty(), what + ": something was dropped going out"))
                .thenExecute(() -> unpowerAll(helper, rigs))
                .thenWaitUntil(() -> assertFoldedAway(helper, rigs, what + ", folded again"))
                .thenSucceed();
    }

    /**
     * The brief's example 1: eight straight expanders, powered, push the head out nine blocks in
     * a line, one block every 2 ticks (D12); unpowered, it all folds back into the one block.
     */
    private static void eightStraightExpandersGoOutAndFoldAway(GameTestHelper helper) {
        Rig rig = new Rig(new BlockPos(1, 1, 7), Direction.EAST, straights(8));
        bigFloor(helper);
        build(helper, rig);
        long[] poweredAt = new long[1];
        helper.startSequence()
                .thenExecute(() -> {
                    power(helper, rig.power());
                    poweredAt[0] = helper.getTick();
                })
                .thenWaitUntil(() -> assertOut(helper, rig, 9, "Eight straight expanders, powered"))
                .thenExecute(() -> {
                    long took = helper.getTick() - poweredAt[0];
                    helper.assertTrue(took >= 16 && took <= 28, "Nine steps out took " + took + " ticks, not about 18 (2 a step)");
                    helper.assertTrue(at(helper, new BlockPos(10, 1, 7)).getBlock() instanceof TelescopingHeadBlock, "The head isn't nine blocks out");
                    unpower(helper, rig.power());
                })
                .thenWaitUntil(() -> assertFoldedAway(helper, List.of(rig), "Eight straight expanders, unpowered"))
                .thenSucceed();
    }

    /** The shaft turns north, south, east and west, from pistons facing east and north. */
    private static void theShaftBendsAllFourWaysAcross(GameTestHelper helper) {
        roundTrip(helper, List.of(
                new Rig(new BlockPos(1, 1, 5), Direction.EAST, List.of(STRAIGHT, STRAIGHT, bend(ExpanderPath.Dir.NORTH), STRAIGHT)),
                new Rig(new BlockPos(1, 1, 10), Direction.EAST, List.of(STRAIGHT, STRAIGHT, bend(ExpanderPath.Dir.SOUTH), STRAIGHT)),
                new Rig(new BlockPos(9, 1, 7), Direction.NORTH, List.of(STRAIGHT, STRAIGHT, bend(ExpanderPath.Dir.EAST), STRAIGHT)),
                new Rig(new BlockPos(8, 1, 14), Direction.NORTH, List.of(STRAIGHT, STRAIGHT, bend(ExpanderPath.Dir.WEST), STRAIGHT))),
                "Bends across");
    }

    /** Up and down from a piston lying flat, a turn east from a piston facing up (the brief's example 2), and a turn north from one facing down. */
    private static void theShaftBendsUpAndDownAndAcrossFromUp(GameTestHelper helper) {
        roundTrip(helper, List.of(
                new Rig(new BlockPos(1, 1, 2), Direction.EAST, List.of(STRAIGHT, bend(ExpanderPath.Dir.UP), STRAIGHT)),
                new Rig(new BlockPos(6, 1, 2), Direction.UP, List.of(STRAIGHT, bend(ExpanderPath.Dir.EAST), STRAIGHT)),
                new Rig(new BlockPos(12, 5, 8), Direction.WEST, List.of(STRAIGHT, bend(ExpanderPath.Dir.DOWN), STRAIGHT)),
                new Rig(new BlockPos(5, 6, 12), Direction.DOWN, List.of(bend(ExpanderPath.Dir.NORTH), STRAIGHT))),
                "Bends up and down");
    }

    /** The brief's example 3: forward 3, up, forward 2, right, onward. */
    private static void forwardThreeUpForwardTwoRightAndOn(GameTestHelper helper) {
        roundTrip(helper, List.of(new Rig(new BlockPos(2, 1, 3), Direction.EAST,
                List.of(STRAIGHT, STRAIGHT, STRAIGHT, bend(ExpanderPath.Dir.UP), STRAIGHT, STRAIGHT, bend(ExpanderPath.Dir.SOUTH), STRAIGHT))),
                "Forward 3, up, forward 2, right, onward");
    }

    /** Sixteen parts winding up, across and back, turning six times in all three axes. */
    private static void aLongWindingShaftGoesOutAndFoldsAway(GameTestHelper helper) {
        roundTrip(helper, List.of(new Rig(new BlockPos(2, 1, 2), Direction.EAST, List.of(
                STRAIGHT, STRAIGHT, bend(ExpanderPath.Dir.UP), STRAIGHT, bend(ExpanderPath.Dir.SOUTH), STRAIGHT, STRAIGHT, bend(ExpanderPath.Dir.WEST),
                STRAIGHT, bend(ExpanderPath.Dir.UP), STRAIGHT, bend(ExpanderPath.Dir.SOUTH), STRAIGHT, bend(ExpanderPath.Dir.EAST), STRAIGHT, STRAIGHT))),
                "A long winding shaft");
    }

    /**
     * D10. A block in front of the head is pushed along, and where the shaft turns north the
     * block turns with it. It ends one block past the head, and stays there when the piston
     * folds (it isn't sticky).
     */
    private static void aPushedBlockTurnsWithTheShaft(GameTestHelper helper) {
        Rig rig = new Rig(new BlockPos(2, 1, 4), Direction.EAST, List.of(STRAIGHT, bend(ExpanderPath.Dir.NORTH), STRAIGHT, STRAIGHT));
        bigFloor(helper);
        build(helper, rig);
        put(helper, new BlockPos(3, 1, 4), Blocks.EMERALD_BLOCK.defaultBlockState());
        Predicate<BlockState> emerald = state -> state.is(Blocks.EMERALD_BLOCK);
        helper.startSequence()
                .thenExecute(() -> power(helper, rig.power()))
                .thenWaitUntil(() -> assertOut(helper, rig, 5, "Pushing a block round a bend"))
                .thenExecute(() -> {
                    helper.assertTrue(at(helper, new BlockPos(4, 1, 0)).is(Blocks.EMERALD_BLOCK),
                            "The pushed block isn't one past the head, at 4, 1, 0: there is " + describe(at(helper, new BlockPos(4, 1, 0))) + ", and at 5, 1, 4 is " + describe(at(helper, new BlockPos(5, 1, 4))));
                    helper.assertTrue(countBig(helper, emerald) == 1, "There are " + countBig(helper, emerald) + " pushed blocks, not 1");
                    unpower(helper, rig.power());
                })
                .thenWaitUntil(() -> assertFoldedAway(helper, List.of(rig), "After pushing a block round a bend"))
                .thenExecute(() -> helper.assertTrue(at(helper, new BlockPos(4, 1, 0)).is(Blocks.EMERALD_BLOCK) && countBig(helper, emerald) == 1,
                        "A plain piston folding moved its pushed block"))
                .thenSucceed();
    }

    /** D11. Obsidian in the path stops the head in the last place it can reach. It waits there, powered; once the obsidian is gone it carries on. */
    private static void obsidianStopsTheHeadUntilItIsGone(GameTestHelper helper) {
        Rig rig = new Rig(new BlockPos(1, 1, 4), Direction.EAST, straights(6));
        BlockPos obsidian = new BlockPos(5, 1, 4);
        bigFloor(helper);
        build(helper, rig);
        put(helper, obsidian, Blocks.OBSIDIAN.defaultBlockState());
        helper.startSequence()
                .thenExecute(() -> power(helper, rig.power()))
                .thenWaitUntil(() -> assertOut(helper, rig, 3, "Up against obsidian"))
                .thenIdle(20)
                .thenExecute(() -> {
                    assertOut(helper, rig, 3, "Still up against obsidian, 20 ticks later");
                    helper.assertTrue(at(helper, obsidian).is(Blocks.OBSIDIAN), "The obsidian moved");
                    unpower(helper, obsidian);
                })
                .thenWaitUntil(() -> assertOut(helper, rig, 7, "With the obsidian gone"))
                .thenExecute(() -> unpower(helper, rig.power()))
                .thenWaitUntil(() -> assertFoldedAway(helper, List.of(rig), "After the obsidian"))
                .thenSucceed();
    }

    /** D13. Power taken away part way out folds it back from there; power given back part way in sends it out again from there. */
    private static void powerTurnedOffAndOnPartWayReversesIt(GameTestHelper helper) {
        Rig rig = new Rig(new BlockPos(1, 1, 4), Direction.EAST, straights(8));
        bigFloor(helper);
        build(helper, rig);
        // The furthest out and furthest in it gets after each change of power, and when the power changed.
        int[] furthestOut = {0};
        int[] furthestIn = {99};
        int[] changedAt = {0};
        helper.onEachTick(() -> {
            if (helper.getLevel().getBlockEntity(helper.absolutePos(rig.base())) instanceof TelescopingPistonBlockEntity piston) {
                furthestOut[0] = Math.max(furthestOut[0], piston.progress());
                furthestIn[0] = Math.min(furthestIn[0], piston.progress());
            }
        });
        helper.startSequence()
                .thenExecute(() -> power(helper, rig.power()))
                .thenWaitUntil(() -> helper.assertTrue(entityAt(helper, rig.base()).progress() >= 3, "Not 3 out yet"))
                .thenExecute(() -> {
                    changedAt[0] = entityAt(helper, rig.base()).progress();
                    furthestOut[0] = changedAt[0];
                    unpower(helper, rig.power());
                })
                .thenWaitUntil(() -> assertOut(helper, rig, 0, "Unpowered part way out"))
                .thenExecute(() -> {
                    helper.assertTrue(furthestOut[0] <= changedAt[0] + 1 && furthestOut[0] < rig.fullyOut(),
                            "Unpowered at " + changedAt[0] + " out, it still went on to " + furthestOut[0]);
                    power(helper, rig.power());
                })
                .thenWaitUntil(() -> assertOut(helper, rig, rig.fullyOut(), "Powered again"))
                .thenExecute(() -> unpower(helper, rig.power()))
                .thenWaitUntil(() -> helper.assertTrue(entityAt(helper, rig.base()).progress() <= 5, "Not back to 5 yet"))
                .thenExecute(() -> {
                    changedAt[0] = entityAt(helper, rig.base()).progress();
                    furthestIn[0] = changedAt[0];
                    power(helper, rig.power());
                })
                .thenWaitUntil(() -> assertOut(helper, rig, rig.fullyOut(), "Powered again part way in"))
                .thenExecute(() -> {
                    helper.assertTrue(furthestIn[0] >= changedAt[0] - 1 && furthestIn[0] > 0,
                            "Powered at " + changedAt[0] + " out on the way in, it still went in to " + furthestIn[0]);
                    unpower(helper, rig.power());
                })
                .thenWaitUntil(() -> assertFoldedAway(helper, List.of(rig), "At the end"))
                .thenSucceed();
    }

    /**
     * D8 (revised): what breaking this rig must drop, and nothing else: a back, its front and an
     * item for each of its expanders, each counted exactly, all of them lying at the base.
     */
    private static void assertFallsApart(GameTestHelper helper, Rig rig, String what) {
        AABB space = new AABB(Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(-3, -3, -3))), Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(BIG + 3, BIG + 3, BIG + 3))));
        Vec3 base = Vec3.atCenterOf(helper.absolutePos(rig.base()));
        Map<Item, Integer> drops = new LinkedHashMap<>();
        List<String> away = new ArrayList<>();
        for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, space)) {
            drops.merge(entity.getItem().getItem(), entity.getItem().getCount(), Integer::sum);
            if (entity.position().distanceTo(base) > 1.5) {
                away.add(entity.getItem() + " " + where(helper, entity));
            }
            entity.discard();
        }
        Map<Item, Integer> expected = piecesOf(rig.sticky(), rig.parts());
        helper.assertTrue(drops.equals(expected), what + " dropped " + drops + ", not " + expected);
        helper.assertTrue(away.isEmpty(), what + ": not everything dropped at the base, at " + rig.base().toShortString() + ": " + away);
    }

    /** Nothing of this rig is left: not the base, no shaft, no moving block. */
    private static void assertGone(GameTestHelper helper, Rig rig, String what) {
        for (BlockPos cell : rig.cells()) {
            BlockState state = at(helper, cell);
            helper.assertTrue(!(state.getBlock() instanceof ExpanderPartBlock) && !(state.getBlock() instanceof TelescopingPistonBlock) && !state.is(Blocks.MOVING_PISTON),
                    what + ": at " + cell.toShortString() + " is still " + describe(state));
        }
    }

    /**
     * D8 (revised). A survival player breaks a block of shaft while the piston is still going out,
     * the head of one all the way out, and the base of another. Another is blown up, and the base
     * of the last is replaced by /setblock. Each one broken falls apart: it drops exactly a back,
     * a front and its expanders, at the base, and nothing else, and leaves nothing behind. The
     * explosion takes none of them. /setblock drops nothing at all, as it never does, and leaves
     * no shaft.
     */
    private static void breakingAnyPartMakesItFallApartAndLeavesNothing(GameTestHelper helper) {
        Rig halfOut = new Rig(new BlockPos(1, 1, 1), Direction.EAST, straights(8));
        Rig byHead = new Rig(new BlockPos(1, 1, 4), Direction.EAST, List.of(STRAIGHT, STRAIGHT, bend(ExpanderPath.Dir.SOUTH), STRAIGHT));
        Rig byBase = new Rig(new BlockPos(1, 1, 9), Direction.EAST, straights(3));
        Rig blownUp = new Rig(new BlockPos(1, 6, 13), Direction.EAST, straights(4));
        Rig setBlock = new Rig(new BlockPos(12, 1, 1), Direction.SOUTH, straights(3));
        List<Rig> rigs = List.of(halfOut, byHead, byBase, blownUp, setBlock);
        bigFloor(helper);
        rigs.forEach(rig -> build(helper, rig));
        helper.startSequence()
                .thenExecute(() -> powerAll(helper, rigs))
                .thenWaitUntil(() -> helper.assertTrue(entityAt(helper, halfOut.base()).progress() >= 4, "Not 4 out yet"))
                .thenExecute(() -> {
                    collectBigDrops(helper);
                    helper.assertTrue(at(helper, new BlockPos(3, 1, 1)).getBlock() instanceof ExpanderShaftBlock, "No shaft to break at 3, 1, 1: " + describe(at(helper, new BlockPos(3, 1, 1))));
                    breakAsPlayer(helper, new BlockPos(3, 1, 1));
                    assertFallsApart(helper, halfOut, "Breaking the shaft of a piston going out");
                    assertGone(helper, halfOut, "Breaking the shaft of a piston going out");
                })
                .thenWaitUntil(() -> List.of(byHead, byBase, blownUp, setBlock).forEach(rig -> assertOut(helper, rig, rig.fullyOut(), "The others, out")))
                .thenExecute(() -> {
                    collectBigDrops(helper);
                    breakAsPlayer(helper, byHead.cells().get(byHead.fullyOut()));
                    assertFallsApart(helper, byHead, "Breaking the head");
                    assertGone(helper, byHead, "Breaking the head");
                    breakAsPlayer(helper, byBase.base());
                    assertFallsApart(helper, byBase, "Breaking the base of a piston all the way out");
                    assertGone(helper, byBase, "Breaking the base of a piston all the way out");
                    BlockPos shaft = helper.absolutePos(blownUp.cells().get(2));
                    helper.getLevel().explode(null, shaft.getX() + 0.5, shaft.getY() + 0.5, shaft.getZ() + 0.5, 1.5F, Level.ExplosionInteraction.TNT);
                    assertFallsApart(helper, blownUp, "Blowing up the shaft");
                    assertGone(helper, blownUp, "Blowing up the shaft");
                    BlockPos base = helper.absolutePos(setBlock.base());
                    ServerLevel level = helper.getLevel();
                    level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput(),
                            "setblock " + base.getX() + " " + base.getY() + " " + base.getZ() + " minecraft:air");
                    helper.assertTrue(at(helper, setBlock.base()).isAir(), "/setblock didn't take the base away");
                })
                .thenWaitUntil(() -> assertGone(helper, setBlock, "Replacing the base with /setblock"))
                .thenExecute(() -> {
                    helper.assertTrue(partsLeft(helper) == 0, partsLeft(helper) + " blocks of shaft are left");
                    List<ItemStack> drops = collectBigDrops(helper);
                    helper.assertTrue(drops.isEmpty(), "Something more was dropped: " + drops);
                })
                .thenSucceed();
    }

    /** Writes the piston's block entity out as the game saves it, and puts a new one read back from that in its place, as loading the world would. */
    private static TelescopingPistonBlockEntity reload(GameTestHelper helper, BlockPos pos, Consumer<CompoundTag> change) {
        ServerLevel level = helper.getLevel();
        TelescopingPistonBlockEntity old = entityAt(helper, pos);
        CompoundTag saved = old.saveWithFullMetadata(level.registryAccess());
        change.accept(saved);
        BlockEntity loaded = BlockEntity.loadStatic(helper.absolutePos(pos), at(helper, pos), saved, level.registryAccess());
        helper.assertTrue(loaded instanceof TelescopingPistonBlockEntity, "Loading " + saved + " made " + loaded);
        level.setBlockEntity(loaded);
        TelescopingPistonBlockEntity now = entityAt(helper, pos);
        helper.assertTrue(now != old && now == loaded, "The reloaded block entity didn't take the old one's place");
        return now;
    }

    /**
     * Saving and loading. A piston stopped part way out by obsidian is saved and loaded: it is
     * still that far out, and goes on once the obsidian is gone, and folds away. A second one has
     * a block of its shaft taken away without telling anything, then is saved and loaded: on
     * loading it finds its shaft broken, folds, and goes out again whole.
     */
    private static void aTelescopingPistonSavedAndLoadedCarriesOn(GameTestHelper helper) {
        Rig kept = new Rig(new BlockPos(1, 1, 2), Direction.EAST, straights(6));
        Rig broken = new Rig(new BlockPos(1, 1, 8), Direction.EAST, straights(6));
        List<Rig> rigs = List.of(kept, broken);
        bigFloor(helper);
        rigs.forEach(rig -> build(helper, rig));
        BlockPos keptObsidian = new BlockPos(5, 1, 2);
        BlockPos brokenObsidian = new BlockPos(5, 1, 8);
        put(helper, keptObsidian, Blocks.OBSIDIAN.defaultBlockState());
        put(helper, brokenObsidian, Blocks.OBSIDIAN.defaultBlockState());
        // The least each has been out since it was loaded.
        int[] keptLeast = {99};
        int[] brokenLeast = {99};
        helper.onEachTick(() -> {
            if (helper.getLevel().getBlockEntity(helper.absolutePos(kept.base())) instanceof TelescopingPistonBlockEntity piston) {
                keptLeast[0] = Math.min(keptLeast[0], piston.progress());
            }
            if (helper.getLevel().getBlockEntity(helper.absolutePos(broken.base())) instanceof TelescopingPistonBlockEntity piston) {
                brokenLeast[0] = Math.min(brokenLeast[0], piston.progress());
            }
        });
        helper.startSequence()
                .thenExecute(() -> powerAll(helper, rigs))
                .thenWaitUntil(() -> rigs.forEach(rig -> assertOut(helper, rig, 3, "Up against obsidian")))
                // Long enough for the parts' own checks after arriving to be over, so that they don't find the hole first.
                .thenIdle(10)
                .thenExecute(() -> {
                    TelescopingPistonBlockEntity loaded = reload(helper, kept.base(), tag -> { });
                    helper.assertTrue(loaded.progress() == 3 && loaded.parts().equals(kept.parts()), "Loaded, it is " + loaded.progress() + " out with " + loaded.parts());
                    // Quietly: no neighbour is told, so only the piston's own check on loading finds it at once.
                    helper.getLevel().setBlock(helper.absolutePos(broken.cells().get(2)), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    reload(helper, broken.base(), tag -> { });
                    keptLeast[0] = 99;
                    brokenLeast[0] = 99;
                })
                .thenIdle(10)
                .thenExecute(() -> {
                    helper.assertTrue(keptLeast[0] == 3, "The piston loaded whole moved in to " + keptLeast[0]);
                    helper.assertTrue(brokenLeast[0] < 3, "The piston loaded with a hole in its shaft didn't fold within 10 ticks: it stayed " + brokenLeast[0] + " out");
                })
                .thenWaitUntil(() -> rigs.forEach(rig -> assertOut(helper, rig, 3, "Loaded")))
                .thenExecute(() -> {
                    unpower(helper, keptObsidian);
                    unpower(helper, brokenObsidian);
                })
                .thenWaitUntil(() -> rigs.forEach(rig -> assertOut(helper, rig, 7, "Loaded, with the obsidian gone")))
                .thenExecute(() -> unpowerAll(helper, rigs))
                .thenWaitUntil(() -> assertFoldedAway(helper, rigs, "Loaded, then unpowered"))
                .thenSucceed();
    }

    /**
     * D15, D19. Pistons from the game, powered against the side of a shaft, a head and the base
     * of a telescoping piston all the way out, don't move them, and don't push out. Nor does one
     * against a folded telescoping piston: it has a block entity.
     */
    private static void otherPistonsCantPushTheShaft(GameTestHelper helper) {
        Rig rig = new Rig(new BlockPos(1, 1, 4), Direction.EAST, straights(3));
        Rig folded = new Rig(new BlockPos(10, 1, 4), Direction.UP, straights(1));
        bigFloor(helper);
        build(helper, rig);
        build(helper, folded);
        // Pushing the shaft, the head and the base from the side, and the folded piston.
        BlockPos[][] pushers = {
                {new BlockPos(3, 1, 5), new BlockPos(3, 1, 6)},
                {new BlockPos(5, 1, 3), new BlockPos(5, 1, 2)},
                {new BlockPos(1, 1, 3), new BlockPos(1, 1, 2)},
                {new BlockPos(9, 1, 4), new BlockPos(8, 1, 4)}};
        Direction[] ways = {Direction.NORTH, Direction.SOUTH, Direction.SOUTH, Direction.EAST};
        for (int i = 0; i < pushers.length; i++) {
            put(helper, pushers[i][0], piston(ways[i]));
        }
        helper.startSequence()
                .thenExecute(() -> power(helper, rig.power()))
                .thenWaitUntil(() -> assertOut(helper, rig, 4, "All the way out"))
                .thenExecute(() -> {
                    for (BlockPos[] pusher : pushers) {
                        power(helper, pusher[1]);
                    }
                })
                .thenIdle(SETTLE)
                .thenExecute(() -> {
                    for (int i = 0; i < pushers.length; i++) {
                        assertPiston(helper, pushers[i][0], ways[i], false, false, "A piston from the game pushing a telescoping piston");
                    }
                    assertOut(helper, rig, 4, "Pushed from the side by pistons from the game");
                    assertOut(helper, folded, 0, "A folded telescoping piston pushed by a piston from the game");
                    unpower(helper, rig.power());
                })
                .thenWaitUntil(() -> assertFoldedAway(helper, List.of(rig, folded), "Folded at the end"))
                .thenSucceed();
    }

    /** D10 with 0.2.0: the head pushes an open piston from the side, which splits as it does when a piston from the game pushes it. */
    private static void theHeadSplitsAnOpenPistonFromTheSide(GameTestHelper helper) {
        Rig rig = new Rig(new BlockPos(1, 1, 4), Direction.EAST, straights(2));
        bigFloor(helper);
        build(helper, rig);
        pushedOut(helper, new BlockPos(3, 1, 4), Direction.UP, false, Direction.DOWN);
        helper.startSequence()
                .thenIdle(SETTLE)
                .thenExecute(() -> {
                    assertPiston(helper, new BlockPos(3, 1, 4), Direction.UP, false, true, "Before the push");
                    power(helper, rig.power());
                })
                .thenWaitUntil(() -> assertOut(helper, rig, 3, "Pushing an open piston"))
                .thenExecute(() -> {
                    assertIs(helper, new BlockPos(5, 1, 4), back(Direction.UP), "An open piston's body pushed by the head");
                    assertIs(helper, new BlockPos(3, 2, 4), front(Direction.UP, false), "The head of an open piston whose body was pushed by the head");
                    helper.assertTrue(countBig(helper, state -> state.is(Blocks.PISTON) || state.is(Blocks.PISTON_HEAD)) == 0, "A piston from the game is left");
                    unpower(helper, rig.power());
                })
                .thenWaitUntil(() -> assertFoldedAway(helper, List.of(rig), "After splitting a piston"))
                .thenExecute(() -> helper.assertTrue(countBig(helper, state -> state.is(PistonBreaking.PISTON_BACK.get())) == 1
                        && countBig(helper, state -> state.is(PistonBreaking.PISTON_FRONT.get())) == 1, "Not one back and one front at the end"))
                .thenSucceed();
    }

    /**
     * D14. A sticky telescoping piston pushes a block out round a bend, then pulls it all the way
     * back round, to just in front of the base. The control, a plain one beside it, leaves its
     * block at the far end.
     */
    private static void aStickyHeadPullsABlockBackRoundTheBend(GameTestHelper helper) {
        List<ExpanderPath.Part> parts = List.of(STRAIGHT, bend(ExpanderPath.Dir.NORTH), STRAIGHT);
        Rig sticky = new Rig(new BlockPos(2, 1, 6), Direction.EAST, true, parts, new BlockPos(1, 1, 6));
        Rig plain = new Rig(new BlockPos(2, 1, 12), Direction.EAST, parts);
        List<Rig> rigs = List.of(sticky, plain);
        bigFloor(helper);
        rigs.forEach(rig -> build(helper, rig));
        put(helper, new BlockPos(3, 1, 6), Blocks.EMERALD_BLOCK.defaultBlockState());
        put(helper, new BlockPos(3, 1, 12), Blocks.EMERALD_BLOCK.defaultBlockState());
        helper.startSequence()
                .thenExecute(() -> powerAll(helper, rigs))
                .thenWaitUntil(() -> rigs.forEach(rig -> assertOut(helper, rig, 4, "Out round the bend")))
                .thenExecute(() -> {
                    helper.assertTrue(at(helper, new BlockPos(4, 1, 3)).is(Blocks.EMERALD_BLOCK), "The sticky piston's block isn't past its head: " + describe(at(helper, new BlockPos(4, 1, 3))));
                    helper.assertTrue(at(helper, new BlockPos(4, 1, 9)).is(Blocks.EMERALD_BLOCK), "The plain piston's block isn't past its head: " + describe(at(helper, new BlockPos(4, 1, 9))));
                    unpowerAll(helper, rigs);
                })
                .thenWaitUntil(() -> assertFoldedAway(helper, rigs, "Folded"))
                .thenExecute(() -> {
                    helper.assertTrue(at(helper, new BlockPos(3, 1, 6)).is(Blocks.EMERALD_BLOCK), "The sticky piston didn't pull its block back round to in front of it: there is " + describe(at(helper, new BlockPos(3, 1, 6))));
                    helper.assertTrue(at(helper, new BlockPos(4, 1, 9)).is(Blocks.EMERALD_BLOCK), "The plain piston's block moved back: at 4, 1, 9 is " + describe(at(helper, new BlockPos(4, 1, 9))));
                    helper.assertTrue(countBig(helper, state -> state.is(Blocks.EMERALD_BLOCK)) == 2, "There are " + countBig(helper, state -> state.is(Blocks.EMERALD_BLOCK)) + " emerald blocks, not 2");
                })
                .thenSucceed();
    }

    /** Which part of the rig, base included, this entity is inside, or null if none. */
    private static String insideTheRig(GameTestHelper helper, Rig rig, Entity entity) {
        AABB box = entity.getBoundingBox().deflate(0.001);
        for (BlockPos cell : rig.cells()) {
            BlockPos pos = helper.absolutePos(cell);
            VoxelShape shape = helper.getLevel().getBlockState(pos).getCollisionShape(helper.getLevel(), pos);
            for (AABB part : shape.toAabbs()) {
                if (part.move(pos).intersects(box)) {
                    return "it is inside " + describe(at(helper, cell)) + " at " + cell.toShortString();
                }
            }
        }
        return null;
    }

    private static String where(GameTestHelper helper, Entity entity) {
        Vec3 origin = Vec3.atLowerCornerOf(helper.absolutePos(BlockPos.ZERO));
        Vec3 at = entity.position().subtract(origin);
        return String.format(java.util.Locale.ROOT, "it is at %.3f, %.3f, %.3f%s", at.x, at.y, at.z, entity.isRemoved() ? " and removed" : "");
    }

    /** D21: what is wrong with where an entity that stood on the base of this rig, facing up, is now that it is all the way out: it should stand on the head's plate. Null if nothing. */
    private static String notCarriedToTheTop(GameTestHelper helper, Rig rig, Entity entity, String what) {
        double originY = helper.absolutePos(BlockPos.ZERO).getY();
        double top = helper.absolutePos(rig.cells().get(rig.fullyOut())).getY() + 1.0;
        double baseTop = helper.absolutePos(rig.base()).getY() + 1.0;
        double feet = entity.getY();
        String inside = insideTheRig(helper, rig, entity);
        return !entity.isRemoved() && feet >= top - 0.01 && feet <= top + 0.1 && inside == null ? null
                : String.format(java.util.Locale.ROOT, "%s: its feet are at y %.3f, not on the head's plate at y %.1f (the base's top is at y %.1f); %s%s",
                        what, feet - originY, top - originY, baseTop - originY, where(helper, entity), inside == null ? "" : ", and " + inside);
    }

    /** D21: what is wrong with where an entity that stood just in front of this rig, facing east, is now that it is all the way out: it should be just past the head. Null if nothing. */
    private static String notPushedPastTheHead(GameTestHelper helper, Rig rig, Entity entity, String what) {
        double originX = helper.absolutePos(BlockPos.ZERO).getX();
        double face = helper.absolutePos(rig.cells().get(rig.fullyOut())).getX() + 1.0;
        double back = entity.getBoundingBox().minX;
        String inside = insideTheRig(helper, rig, entity);
        return !entity.isRemoved() && back >= face - 0.01 && back <= face + 0.1 && inside == null ? null
                : String.format(java.util.Locale.ROOT, "%s: its back is at x %.3f, not just past the head's plate at x %.1f; %s%s",
                        what, back - originX, face - originX, where(helper, entity), inside == null ? "" : ", and " + inside);
    }

    /**
     * D21. An armor stand and a pig with no AI, each standing on a folded telescoping piston
     * facing up with three straight expanders, are carried up with the head, as the game's piston
     * carries what stands on it, and end standing on the head's plate, not left at the base or
     * inside the shaft. An armor stand just in front of one facing east is pushed along ahead of
     * the head and ends just past it.
     */
    private static void whatStandsOnTheHeadIsCarriedAndWhatIsInFrontIsPushed(GameTestHelper helper) {
        Rig standRig = new Rig(new BlockPos(4, 1, 4), Direction.UP, straights(3));
        Rig pigRig = new Rig(new BlockPos(11, 1, 4), Direction.UP, straights(3));
        Rig sideways = new Rig(new BlockPos(1, 1, 12), Direction.EAST, straights(3));
        List<Rig> rigs = List.of(standRig, pigRig, sideways);
        bigFloor(helper);
        rigs.forEach(rig -> build(helper, rig));
        Entity stand = helper.spawn(EntityTypes.ARMOR_STAND, new BlockPos(4, 2, 4));
        Entity pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(11, 2, 4));
        Entity pushed = helper.spawn(EntityTypes.ARMOR_STAND, new BlockPos(2, 1, 12));
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> powerAll(helper, rigs))
                .thenWaitUntil(() -> rigs.forEach(rig -> assertOut(helper, rig, rig.fullyOut(), "Carrying and pushing, all the way out")))
                .thenIdle(10)
                .thenExecute(() -> {
                    // Every one that is wrong is reported, not just the first.
                    List<String> wrong = new ArrayList<>();
                    for (String problem : Arrays.asList(
                            notCarriedToTheTop(helper, standRig, stand, "An armor stand on a telescoping piston facing up"),
                            notCarriedToTheTop(helper, pigRig, pig, "A pig with no AI on a telescoping piston facing up"),
                            notPushedPastTheHead(helper, sideways, pushed, "An armor stand in front of a telescoping piston facing east"))) {
                        if (problem != null) {
                            wrong.add(problem);
                        }
                    }
                    helper.assertTrue(wrong.isEmpty(), String.join(". ", wrong));
                    // Gone before folding, so a fall can't break the stands into drops.
                    List.of(stand, pig, pushed).forEach(Entity::discard);
                    unpowerAll(helper, rigs);
                })
                .thenWaitUntil(() -> assertFoldedAway(helper, rigs, "After carrying and pushing"))
                .thenSucceed();
    }

    // Milestone 3 (EXPANDERS.md D4). The preview is drawn on the client, from the parts the server sends.

    /**
     * D4: the preview needs a piston's parts on the client. The packet the server sends players
     * when the block entity changes is for this block entity's type, and a block entity read
     * from it, as the client reads it, has the same parts, bends included, and is folded.
     */
    private static void aTelescopingPistonsPartsAreSentToPlayers(GameTestHelper helper) {
        floor(helper);
        BlockPos pos = new BlockPos(4, 1, 4);
        List<ExpanderPath.Part> parts = List.of(STRAIGHT, bend(ExpanderPath.Dir.UP), STRAIGHT, bend(ExpanderPath.Dir.WEST));
        telescoping(helper, pos, true, Direction.EAST, parts);
        ServerLevel level = helper.getLevel();
        TelescopingPistonBlockEntity entity = entityAt(helper, pos);
        helper.assertTrue(entity.getUpdatePacket() instanceof net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket,
                "The piston sends players no block entity data: " + entity.getUpdatePacket());
        net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet =
                (net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket) entity.getUpdatePacket();
        helper.assertTrue(packet.getType() == PistonBreaking.TELESCOPING_PISTON_ENTITY.get(), "The packet is for " + packet.getType() + ", not a telescoping piston");
        CompoundTag sent = packet.getTag().copy();
        // The client knows the type from the packet; loadStatic wants it in the tag.
        sent.putString("id", "pistonbreaking:telescoping_piston");
        BlockEntity read = BlockEntity.loadStatic(helper.absolutePos(pos), at(helper, pos), sent, level.registryAccess());
        helper.assertTrue(read instanceof TelescopingPistonBlockEntity, "Reading " + packet.getTag() + " made " + read);
        TelescopingPistonBlockEntity client = (TelescopingPistonBlockEntity) read;
        helper.assertTrue(parts.equals(client.parts()), "A player would see the parts " + client.parts() + ", not " + parts + ", from " + packet.getTag());
        helper.assertTrue(client.isFolded(), "A player would see the piston " + client.progress() + " out, not folded");
        helper.succeed();
    }

    // Saying what happened (EXPANDERS.md D1, D3).

    /** A fake player that keeps what it is told on the action bar and counts the screens it is shown, where the factory's forgets both. */
    private static final class WatchedPlayer extends FakePlayer {
        final List<Component> told = new ArrayList<>();
        int screens;

        WatchedPlayer(ServerLevel level) {
            super(level, FakePlayerFactory.getMinecraft(level).getGameProfile());
            setGameMode(GameType.SURVIVAL);
        }

        @Override
        public void sendOverlayMessage(Component message) {
            told.add(message);
        }

        @Override
        public OptionalInt openMenu(MenuProvider menu) {
            screens++;
            return OptionalInt.empty();
        }

        @Override
        public OptionalInt openMenu(MenuProvider menu, Consumer<RegistryFriendlyByteBuf> extraData) {
            screens++;
            return OptionalInt.empty();
        }

        /** What the player was told since last asked, as message names with their numbers, "message.pistonbreaking.installed[1, 32]". */
        List<String> heard() {
            List<String> heard = new ArrayList<>();
            for (Component message : told) {
                heard.add(message.getContents() instanceof TranslatableContents words ? words.getKey() + Arrays.toString(words.getArgs()) : message.getString());
            }
            told.clear();
            return heard;
        }
    }

    private static final String HINT = "message.pistonbreaking.hint[]";
    private static final String NOT_FOLDED = "message.pistonbreaking.not_folded[]";

    /**
     * D1, D7, D22. An expander used on stone is placed there, silently. One used on the air, or on
     * the head of a pushed-out piston, isn't used up and changes nothing, and the player is told
     * once where expanders go, or to fold the piston first. Sneaking with one on a piston of the game's says it has none to take off. The
     * control: the same player and stack on a folded piston installs one, and is told so.
     */
    private static void aMissedUseSaysWhereExpandersGoAndChangesNothing(GameTestHelper helper) {
        floor(helper);
        ServerLevel level = helper.getLevel();
        WatchedPlayer player = new WatchedPlayer(level);
        ItemStack expanders = new ItemStack(PistonBreaking.PISTON_EXPANDER.get(), 2);
        put(helper, new BlockPos(6, 1, 6), piston(Direction.EAST));
        pushedOut(helper, new BlockPos(2, 1, 6), Direction.UP, false, Direction.WEST);

        // D22: on stone it is placed, as a loose expander on top, and says nothing.
        InteractionResult onStone = rightClick(helper, player, new BlockPos(4, 0, 4), expanders);
        List<String> onStoneSaid = player.heard();
        helper.assertTrue(onStoneSaid.isEmpty(), "Placed on stone, an expander said " + onStoneSaid);
        helper.assertTrue(at(helper, new BlockPos(4, 1, 4)).equals(PistonBreaking.LOOSE_EXPANDER.get().state(Direction.Axis.Y)) && at(helper, new BlockPos(4, 0, 4)).is(Blocks.STONE),
                "Used on stone, an expander didn't lie on it upright: " + describe(at(helper, new BlockPos(4, 1, 4))) + " on " + describe(at(helper, new BlockPos(4, 0, 4))));
        helper.assertTrue(expanders.getCount() == 1 && onStone.consumesAction(), "Placed on stone, an expander wasn't used up or reported done: " + expanders.getCount() + " left, " + onStone);

        player.setItemInHand(InteractionHand.MAIN_HAND, expanders);
        player.gameMode.useItem(player, level, expanders, InteractionHand.MAIN_HAND);
        helper.assertTrue(List.of(HINT).equals(player.heard()), "Used on the air, an expander didn't say just the hint");
        helper.assertTrue(expanders.getCount() == 1, "Used on the air, an expander was used up");

        rightClick(helper, player, new BlockPos(2, 2, 6), expanders);
        helper.assertTrue(List.of(NOT_FOLDED).equals(player.heard()), "Used on a pushed-out piston's head, an expander didn't say to fold it first");
        assertPiston(helper, new BlockPos(2, 1, 6), Direction.UP, false, true, "A pushed-out piston whose head was given an expander");
        rightClick(helper, player, new BlockPos(2, 1, 6), expanders);
        helper.assertTrue(List.of(NOT_FOLDED).equals(player.heard()), "Used on a pushed-out piston, an expander didn't say to fold it first");

        player.setShiftKeyDown(true);
        rightClick(helper, player, new BlockPos(6, 1, 6), expanders);
        player.setShiftKeyDown(false);
        helper.assertTrue(List.of("message.pistonbreaking.none_to_take_off[]").equals(player.heard()), "Sneaking with an expander on a plain piston didn't say it has none");
        assertPiston(helper, new BlockPos(6, 1, 6), Direction.EAST, false, false, "A plain piston sneak-clicked with an expander");
        helper.assertTrue(expanders.getCount() == 1, "The missed uses used up " + (1 - expanders.getCount()) + " expanders");
        helper.assertTrue(count(helper, PistonBreaking.LOOSE_EXPANDER.get()) == 1, "The missed uses placed loose expanders: " + count(helper, PistonBreaking.LOOSE_EXPANDER.get()) + " in all, not the 1 on stone");

        // The control.
        rightClick(helper, player, new BlockPos(6, 1, 6), expanders);
        assertTelescoping(helper, new BlockPos(6, 1, 6), false, Direction.EAST, List.of(STRAIGHT), "The control, an expander on a folded piston");
        List<String> heard = player.heard();
        helper.assertTrue(heard.size() == 1 && heard.get(0).startsWith("message.pistonbreaking.installed["), "The control said " + heard + ", not that it was installed");
        helper.succeed();
    }

    /**
     * D1. With an expander in hand, a right-click on a chest or a crafting table still opens it
     * and one on a door still opens the door: the expander doesn't take the click, use itself up,
     * or say anything. The control: the same expander used on the air says the hint.
     */
    private static void anExpanderInHandStillOpensChestsDoorsAndCraftingTables(GameTestHelper helper) {
        floor(helper);
        WatchedPlayer player = new WatchedPlayer(helper.getLevel());
        ItemStack expanders = new ItemStack(PistonBreaking.BENT_PISTON_EXPANDER.get(), 2);
        put(helper, new BlockPos(2, 1, 2), Blocks.CHEST.defaultBlockState());
        put(helper, new BlockPos(6, 1, 2), Blocks.CRAFTING_TABLE.defaultBlockState());
        put(helper, new BlockPos(4, 1, 6), Blocks.OAK_DOOR.defaultBlockState());
        put(helper, new BlockPos(4, 2, 6), Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        helper.assertTrue(!at(helper, new BlockPos(4, 1, 6)).getValue(DoorBlock.OPEN), "The door was open to begin with");

        InteractionResult chest = rightClick(helper, player, new BlockPos(2, 1, 2), expanders);
        helper.assertTrue(player.screens == 1 && chest.consumesAction(), "A click on a chest with an expander showed " + player.screens + " screens, not 1, and gave " + chest);
        InteractionResult table = rightClick(helper, player, new BlockPos(6, 1, 2), expanders);
        helper.assertTrue(player.screens == 2 && table.consumesAction(), "A click on a crafting table with an expander showed " + (player.screens - 1) + " screens, not 1, and gave " + table);
        InteractionResult door = rightClick(helper, player, new BlockPos(4, 1, 6), expanders);
        helper.assertTrue(at(helper, new BlockPos(4, 1, 6)).getValue(DoorBlock.OPEN) && door.consumesAction(), "A click on a door with an expander didn't open it: " + describe(at(helper, new BlockPos(4, 1, 6))) + ", " + door);
        helper.assertTrue(player.heard().isEmpty(), "Opening things with an expander in hand said something");
        helper.assertTrue(expanders.getCount() == 2, "Opening things used up an expander");

        // The control: the player is heard, so the silence above means something.
        player.setItemInHand(InteractionHand.MAIN_HAND, expanders);
        player.gameMode.useItem(player, helper.getLevel(), expanders, InteractionHand.MAIN_HAND);
        helper.assertTrue(List.of(HINT).equals(player.heard()), "The control: an expander on the air didn't say the hint");
        helper.succeed();
    }

    /**
     * D1, D3, D6. Each expander installed says which it is of the most a piston can hold, and
     * each one taken off says how many are left, once each.
     */
    private static void installingAndTakingOffSayHowMany(GameTestHelper helper) {
        floor(helper);
        WatchedPlayer player = new WatchedPlayer(helper.getLevel());
        BlockPos pos = new BlockPos(4, 1, 4);
        put(helper, pos, stickyPiston(Direction.NORTH));
        int max = Expanders.maxExpanders();
        ItemStack expanders = new ItemStack(PistonBreaking.PISTON_EXPANDER.get(), 3);
        for (int n = 1; n <= 3; n++) {
            rightClick(helper, player, pos, expanders);
            List<String> heard = player.heard();
            String expected = "message.pistonbreaking.installed[" + n + ", " + max + "]";
            helper.assertTrue(List.of(expected).equals(heard), "Installing expander " + n + " said " + heard + ", not " + expected);
        }
        assertTelescoping(helper, pos, true, Direction.NORTH, List.of(STRAIGHT, STRAIGHT, STRAIGHT), "Three installed");

        player.setShiftKeyDown(true);
        rightClick(helper, player, pos, ItemStack.EMPTY);
        helper.assertTrue(List.of("message.pistonbreaking.taken_off[2]").equals(player.heard()), "Taking one of three off didn't say 2 are left");
        rightClick(helper, player, pos, ItemStack.EMPTY);
        rightClick(helper, player, pos, ItemStack.EMPTY);
        player.setShiftKeyDown(false);
        helper.assertTrue(List.of("message.pistonbreaking.taken_off[1]", "message.pistonbreaking.taken_off[0]").equals(player.heard()), "Taking the last two off didn't say 1 then 0 left");
        assertPiston(helper, pos, Direction.NORTH, true, false, "All three taken off");
        helper.succeed();
    }

    // Placing expanders, and assembling a telescoping piston from its pieces (EXPANDERS.md D22 to D27).
    // jes: "we want to be able to put piston expanders next to an unconnected piston part and have
    // it on the ground, once both ends are attached it assembles", and "it should fall apart when
    // you break it".

    private static ExpanderPath.Dir dir(Direction d) {
        return ExpanderParts.dir(d);
    }

    private static Direction direction(ExpanderPath.Dir d) {
        return ExpanderParts.direction(d);
    }

    /** The loose pieces that make this rig, in the order of its path: the Back, a loose expander for each part, the Front. */
    private static List<BlockState> pieces(Rig rig) {
        List<BlockState> pieces = new ArrayList<>();
        for (ExpanderPath.Node node : ExpanderPath.unfold(dir(rig.facing()), rig.parts())) {
            pieces.add(switch (node.kind()) {
                case BASE -> back(rig.facing());
                case STRAIGHT -> PistonBreaking.LOOSE_EXPANDER.get().state(direction(node.in()).getAxis());
                case ELBOW -> PistonBreaking.LOOSE_BENT_EXPANDER.get().state(direction(node.in()).getOpposite(), direction(node.out()));
                case HEAD -> front(direction(node.in()), rig.sticky());
            });
        }
        return pieces;
    }

    /** Puts every piece of this rig in place, in this order of path places (0 is the Back). */
    private static void putPieces(GameTestHelper helper, Rig rig, List<Integer> order) {
        List<BlockState> pieces = pieces(rig);
        for (int k : order) {
            put(helper, rig.cells().get(k), pieces.get(k));
        }
    }

    private static List<Integer> inOrder(int from, int to) {
        List<Integer> order = new ArrayList<>();
        for (int k = from; from <= to ? k <= to : k >= to; k += from <= to ? 1 : -1) {
            order.add(k);
        }
        return order;
    }

    /** What is wrong with the pieces of this rig still lying there as they were put, or null if they are. */
    private static String notLoose(GameTestHelper helper, Rig rig, List<BlockState> pieces) {
        for (int k = 0; k < pieces.size(); k++) {
            BlockState there = at(helper, rig.cells().get(k));
            if (!there.equals(pieces.get(k))) {
                return "at " + rig.cells().get(k).toShortString() + " is " + describe(there) + ", not the piece " + describe(pieces.get(k));
            }
        }
        return null;
    }

    /** Loose expanders and piston halves anywhere in the big space. */
    private static int piecesLeft(GameTestHelper helper) {
        return countBig(helper, state -> state.getBlock() instanceof LooseExpanderBlock || state.getBlock() instanceof LooseBentExpanderBlock || state.getBlock() instanceof PistonHalf);
    }

    /** Watches these rigs every tick: whether each was ever seen all the way out with its whole path in place, and the parts its piston held. */
    private static boolean[] watchWhole(GameTestHelper helper, List<Rig> rigs) {
        boolean[] seen = new boolean[rigs.size()];
        helper.onEachTick(() -> {
            for (int i = 0; i < rigs.size(); i++) {
                Rig rig = rigs.get(i);
                if (helper.getLevel().getBlockEntity(helper.absolutePos(rig.base())) instanceof TelescopingPistonBlockEntity piston
                        && piston.parts().equals(rig.parts()) && at(helper, rig.base()).is(TelescopingPistonBlock.telescopingFor(rig.sticky()))
                        && notOut(helper, rig, rig.fullyOut()) == null) {
                    seen[i] = true;
                }
            }
        });
        return seen;
    }

    private static void assertSeenWhole(GameTestHelper helper, List<Rig> rigs, boolean[] seen, String what) {
        for (int i = 0; i < rigs.size(); i++) {
            helper.assertTrue(seen[i], what + ": the chain at " + rigs.get(i).base().toShortString() + " was never seen as a " + (rigs.get(i).sticky() ? "sticky " : "")
                    + "telescoping piston all the way out holding " + rigs.get(i).parts());
        }
    }

    /**
     * D23 to D26. Three chains, unpowered, each put down a piece at a time in a different order:
     * straight, Back first and the Front last; with a bend across, the Front first, then the
     * Back, and an expander last; with a bend up, the expanders first, then the Front, the Back
     * last. None assembles until its last piece is down. Then each is a telescoping piston all
     * the way out, just where it was built, holding its parts; with no power it folds in, leaving
     * nothing and dropping nothing. Broken, the one with the bend falls apart into the very
     * pieces it was built from.
     */
    private static void chainsAssembleWhateverIsPutDownLast(GameTestHelper helper) {
        Rig straight = new Rig(new BlockPos(1, 1, 2), Direction.EAST, straights(3));
        Rig across = new Rig(new BlockPos(1, 1, 7), Direction.EAST, List.of(STRAIGHT, bend(ExpanderPath.Dir.SOUTH), STRAIGHT));
        Rig up = new Rig(new BlockPos(13, 1, 12), Direction.WEST, List.of(STRAIGHT, bend(ExpanderPath.Dir.UP), STRAIGHT));
        List<Rig> rigs = List.of(straight, across, up);
        List<List<Integer>> orders = List.of(inOrder(0, 4), List.of(4, 0, 1, 2, 3), List.of(1, 2, 3, 4, 0));
        bigFloor(helper);
        rigs.forEach(rig -> checkRoom(helper, rig));
        boolean[] seen = watchWhole(helper, rigs);
        var sequence = helper.startSequence();
        for (int step = 0; step < 5; step++) {
            int s = step;
            sequence = sequence.thenExecute(() -> {
                for (int i = 0; i < rigs.size(); i++) {
                    int k = orders.get(i).get(s);
                    put(helper, rigs.get(i).cells().get(k), pieces(rigs.get(i)).get(k));
                }
            }).thenIdle(3);
            if (step < 4) {
                sequence = sequence.thenExecute(() -> {
                    for (Rig rig : rigs) {
                        helper.assertTrue(!(at(helper, rig.base()).getBlock() instanceof TelescopingPistonBlock),
                                "The chain at " + rig.base().toShortString() + " assembled with only " + (s + 1) + " of its 5 pieces down");
                    }
                });
            }
        }
        sequence.thenWaitUntil(() -> assertFoldedAway(helper, rigs, "Assembled with no power"))
                .thenExecute(() -> {
                    assertSeenWhole(helper, rigs, seen, "Assembled");
                    for (Rig rig : rigs) {
                        assertTelescoping(helper, rig.base(), false, rig.facing(), rig.parts(), "Assembled and folded");
                    }
                    helper.assertTrue(piecesLeft(helper) == 0, piecesLeft(helper) + " loose pieces are left after assembling");
                    breakAsPlayer(helper, across.base());
                    assertFallsApart(helper, across, "Breaking a piston built from pieces");
                })
                .thenSucceed();
    }

    /**
     * D26. Two chains assembled with power behind their Backs stay all the way out. The sticky
     * one is a sticky telescoping piston with a sticky head: unpowered, it pulls a block put in
     * front of its head all the way back, where the plain one leaves its block.
     */
    private static void poweredChainsStayOutAndAStickyOneIsSticky(GameTestHelper helper) {
        Rig plain = new Rig(new BlockPos(2, 1, 3), Direction.EAST, List.of(STRAIGHT, bend(ExpanderPath.Dir.SOUTH), STRAIGHT));
        Rig sticky = new Rig(new BlockPos(2, 1, 9), Direction.EAST, true, List.of(STRAIGHT, bend(ExpanderPath.Dir.SOUTH), STRAIGHT), new BlockPos(1, 1, 9));
        List<Rig> rigs = List.of(plain, sticky);
        bigFloor(helper);
        rigs.forEach(rig -> checkRoom(helper, rig));
        powerAll(helper, rigs);
        // One past each head: the way its plate faces, south.
        BlockPos plainBlock = plain.cells().get(plain.fullyOut()).south();
        BlockPos stickyBlock = sticky.cells().get(sticky.fullyOut()).south();
        helper.startSequence()
                .thenExecute(() -> rigs.forEach(rig -> putPieces(helper, rig, inOrder(0, rig.fullyOut()))))
                .thenWaitUntil(() -> rigs.forEach(rig -> assertOut(helper, rig, rig.fullyOut(), "Assembled with power")))
                .thenIdle(10)
                .thenExecute(() -> {
                    rigs.forEach(rig -> assertOut(helper, rig, rig.fullyOut(), "Assembled with power, 10 ticks on"));
                    assertTelescoping(helper, plain.base(), false, Direction.EAST, plain.parts(), "The plain chain");
                    assertTelescoping(helper, sticky.base(), true, Direction.EAST, sticky.parts(), "The sticky chain");
                    helper.assertTrue(at(helper, sticky.cells().get(sticky.fullyOut())).is(PistonBreaking.STICKY_TELESCOPING_HEAD.get()), "The sticky chain's head isn't sticky");
                    put(helper, plainBlock, Blocks.EMERALD_BLOCK.defaultBlockState());
                    put(helper, stickyBlock, Blocks.EMERALD_BLOCK.defaultBlockState());
                    unpowerAll(helper, rigs);
                })
                .thenWaitUntil(() -> assertFoldedAway(helper, rigs, "Unpowered"))
                .thenExecute(() -> {
                    helper.assertTrue(at(helper, plainBlock).is(Blocks.EMERALD_BLOCK), "The plain one moved its block: at " + plainBlock.toShortString() + " is " + describe(at(helper, plainBlock)));
                    helper.assertTrue(at(helper, sticky.cells().get(1)).is(Blocks.EMERALD_BLOCK),
                            "The sticky one didn't pull its block back in front of its base: there is " + describe(at(helper, sticky.cells().get(1))));
                })
                .thenSucceed();
    }

    /**
     * D24. Pieces that don't line up stay as they are: a bend turned the wrong way, a gap where
     * an expander should be, a straight one lying across, and a Front facing the wrong way after
     * a bend. The control beside them, lined up, assembles.
     */
    private static void chainsThatDoNotLineUpStayApart(GameTestHelper helper) {
        List<ExpanderPath.Part> bent = List.of(STRAIGHT, bend(ExpanderPath.Dir.SOUTH), STRAIGHT);
        Rig wrongBend = new Rig(new BlockPos(1, 1, 1), Direction.EAST, bent);
        Rig gap = new Rig(new BlockPos(1, 1, 6), Direction.EAST, straights(3));
        Rig across = new Rig(new BlockPos(1, 1, 9), Direction.EAST, straights(3));
        Rig wrongFront = new Rig(new BlockPos(8, 1, 1), Direction.EAST, bent);
        Rig control = new Rig(new BlockPos(8, 1, 9), Direction.EAST, bent);
        List<Rig> broken = List.of(wrongBend, gap, across, wrongFront);
        List<List<BlockState>> laid = new ArrayList<>();
        bigFloor(helper);
        checkRoom(helper, control);
        for (Rig rig : broken) {
            checkRoom(helper, rig);
            laid.add(new ArrayList<>(pieces(rig)));
        }
        // The bend's far end turned north, away from the rest of its chain.
        laid.get(0).set(2, PistonBreaking.LOOSE_BENT_EXPANDER.get().state(Direction.WEST, Direction.NORTH));
        laid.get(1).set(2, Blocks.AIR.defaultBlockState());
        laid.get(2).set(2, PistonBreaking.LOOSE_EXPANDER.get().state(Direction.Axis.Z));
        laid.get(3).set(4, front(Direction.EAST, false));
        for (int i = 0; i < broken.size(); i++) {
            for (int k = 0; k < laid.get(i).size(); k++) {
                put(helper, broken.get(i).cells().get(k), laid.get(i).get(k));
            }
        }
        putPieces(helper, control, inOrder(0, control.fullyOut()));
        boolean[] seen = watchWhole(helper, List.of(control));
        helper.startSequence()
                .thenWaitUntil(() -> assertFoldedAway(helper, List.of(control), "The control"))
                .thenIdle(SETTLE)
                .thenExecute(() -> {
                    assertSeenWhole(helper, List.of(control), seen, "The control");
                    for (int i = 0; i < broken.size(); i++) {
                        String wrong = notLoose(helper, broken.get(i), laid.get(i));
                        helper.assertTrue(wrong == null, "A chain that doesn't line up changed: " + wrong);
                    }
                    helper.assertTrue(countBig(helper, state -> state.getBlock() instanceof TelescopingPistonBlock) == 1, "Not just the control assembled");
                })
                .thenSucceed();
    }

    /** A path of n parts snaking east and west along rows, three blocks a row apart at most, from a base facing east at x 0. */
    private static List<ExpanderPath.Part> snake(int n) {
        List<ExpanderPath.Part> parts = new ArrayList<>();
        ExpanderPath.Dir going = ExpanderPath.Dir.EAST;
        int x = 0;
        while (parts.size() < n) {
            int next = x + going.x;
            if ((going == ExpanderPath.Dir.EAST && next == BIG - 2) || (going == ExpanderPath.Dir.WEST && next == 1)) {
                // Turn at the end of the row: south, then back the other way.
                parts.add(bend(ExpanderPath.Dir.SOUTH));
                going = going.opposite();
                if (parts.size() < n) {
                    parts.add(bend(going));
                }
            } else {
                parts.add(STRAIGHT);
            }
            x = next;
        }
        return parts;
    }

    /**
     * D6, D24. A chain of as many expanders as the limit allows assembles; one with one more
     * stays as it lies.
     */
    private static void aChainOverTheLimitStaysApart(GameTestHelper helper) {
        int max = Expanders.maxExpanders();
        helper.assertTrue(max <= 40, "The length limit is " + max + ": this test has room for chains of up to 40");
        Rig most = new Rig(new BlockPos(0, 1, 0), Direction.EAST, snake(max));
        Rig over = new Rig(new BlockPos(0, 1, 8), Direction.EAST, snake(max + 1));
        bigFloor(helper);
        checkRoom(helper, most);
        checkRoom(helper, over);
        List<BlockState> overPieces = pieces(over);
        putPieces(helper, over, inOrder(over.fullyOut(), 0));
        putPieces(helper, most, inOrder(most.fullyOut(), 0));
        boolean[] seen = watchWhole(helper, List.of(most));
        helper.startSequence()
                .thenWaitUntil(() -> assertFoldedAway(helper, List.of(most), "A chain as long as the limit, " + max))
                .thenIdle(SETTLE)
                .thenExecute(() -> {
                    assertSeenWhole(helper, List.of(most), seen, "A chain as long as the limit, " + max);
                    String wrong = notLoose(helper, over, overPieces);
                    helper.assertTrue(wrong == null, "A chain of " + (max + 1) + " expanders, over the limit, changed: " + wrong);
                })
                .thenSucceed();
    }

    /**
     * D25. A Back and a Front with a straight expander between them and a gap: a piston of the
     * game's pushes a loose expander into the gap, and the chain assembles.
     */
    private static void aPushedExpanderCompletesAChain(GameTestHelper helper) {
        Rig rig = new Rig(new BlockPos(3, 1, 4), Direction.EAST, straights(2));
        bigFloor(helper);
        checkRoom(helper, rig);
        putPieces(helper, rig, List.of(0, 2, 3));
        put(helper, new BlockPos(4, 1, 5), PistonBreaking.LOOSE_EXPANDER.get().state(Direction.Axis.X));
        put(helper, new BlockPos(4, 1, 6), piston(Direction.NORTH));
        boolean[] seen = watchWhole(helper, List.of(rig));
        helper.startSequence()
                .thenIdle(SETTLE)
                .thenExecute(() -> {
                    helper.assertTrue(at(helper, rig.base()).is(PistonBreaking.PISTON_BACK.get()), "The chain with a gap assembled: " + describe(at(helper, rig.base())));
                    power(helper, new BlockPos(4, 1, 7));
                })
                .thenWaitUntil(() -> assertFoldedAway(helper, List.of(rig), "After the expander was pushed in"))
                .thenExecute(() -> {
                    assertSeenWhole(helper, List.of(rig), seen, "After the expander was pushed in");
                    helper.assertTrue(piecesLeft(helper) == 0, piecesLeft(helper) + " loose pieces are left");
                })
                .thenSucceed();
    }

    /** D22. A loose expander, straight or bent, broken by a survival player drops exactly its own item. */
    private static void breakingALooseExpanderDropsItself(GameTestHelper helper) {
        floor(helper);
        collectDrops(helper);
        put(helper, new BlockPos(2, 1, 2), PistonBreaking.LOOSE_EXPANDER.get().state(Direction.Axis.Z));
        breakAsPlayer(helper, new BlockPos(2, 1, 2));
        Map<Item, Integer> drops = collectDrops(helper);
        helper.assertTrue(drops.equals(Map.of(PistonBreaking.PISTON_EXPANDER.get(), 1)) && at(helper, new BlockPos(2, 1, 2)).isAir(), "A loose straight expander broken dropped " + drops);
        put(helper, new BlockPos(5, 1, 5), PistonBreaking.LOOSE_BENT_EXPANDER.get().state(Direction.UP, Direction.EAST));
        breakAsPlayer(helper, new BlockPos(5, 1, 5));
        drops = collectDrops(helper);
        helper.assertTrue(drops.equals(Map.of(PistonBreaking.BENT_PISTON_EXPANDER.get(), 1)) && at(helper, new BlockPos(5, 1, 5)).isAir(), "A loose bent expander broken dropped " + drops);
        helper.succeed();
    }

    /** Right-clicks this face of this block with this stack, through the game mode, as a player's click is. */
    private static InteractionResult clickFace(GameTestHelper helper, FakePlayer player, BlockPos pos, Direction face, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos block = helper.absolutePos(pos);
        Vec3 hitAt = Vec3.atCenterOf(block).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
        return player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(hitAt, face, block, false));
    }

    /**
     * D22. A straight expander lies along the axis of the face it is put against, like a log. A
     * bent one has one end at the block it was put against and the other the way, at right angles
     * to that, nearest to where the player looks. Each one placed is used up. Sneak-right-click
     * with an empty hand turns a bent one's far end to the next way at right angles; a plain
     * click doesn't.
     */
    private static void placingExpandersSetsTheirEnds(GameTestHelper helper) {
        floor(helper);
        put(helper, new BlockPos(4, 1, 4), Blocks.STONE.defaultBlockState());
        FakePlayer player = survivalPlayer(helper, 0.0F, 0.0F);
        ItemStack straights = new ItemStack(PistonBreaking.PISTON_EXPANDER.get(), 3);
        LooseExpanderBlock loose = PistonBreaking.LOOSE_EXPANDER.get();
        clickFace(helper, player, new BlockPos(1, 0, 1), Direction.UP, straights);
        assertIs(helper, new BlockPos(1, 1, 1), loose.state(Direction.Axis.Y), "A straight expander put on top of the floor");
        clickFace(helper, player, new BlockPos(4, 1, 4), Direction.EAST, straights);
        assertIs(helper, new BlockPos(5, 1, 4), loose.state(Direction.Axis.X), "A straight expander put against the east face");
        clickFace(helper, player, new BlockPos(4, 1, 4), Direction.NORTH, straights);
        assertIs(helper, new BlockPos(4, 1, 3), loose.state(Direction.Axis.Z), "A straight expander put against the north face");
        helper.assertTrue(straights.isEmpty(), "Placing three straight expanders left " + straights.getCount());

        ItemStack bents = new ItemStack(PistonBreaking.BENT_PISTON_EXPANDER.get(), 2);
        LooseBentExpanderBlock bent = PistonBreaking.LOOSE_BENT_EXPANDER.get();
        // On the floor, looking level to the north: one end down, the other north.
        player.setXRot(0.0F);
        player.setYRot(180.0F);
        clickFace(helper, player, new BlockPos(7, 0, 7), Direction.UP, bents);
        assertIs(helper, new BlockPos(7, 1, 7), bent.state(Direction.DOWN, Direction.NORTH), "A bent expander put on the floor, looking north");
        // Against the stone's south face, looking up and a little east: one end north, at the stone, the other up.
        player.setXRot(-60.0F);
        player.setYRot(-30.0F);
        clickFace(helper, player, new BlockPos(4, 1, 4), Direction.SOUTH, bents);
        assertIs(helper, new BlockPos(4, 1, 5), bent.state(Direction.NORTH, Direction.UP), "A bent expander put against a south face, looking up");
        helper.assertTrue(bents.isEmpty(), "Placing two bent expanders left " + bents.getCount());

        // Turning: after north come south, west, east, and north again; down and up are skipped, being along the other end.
        player.setShiftKeyDown(true);
        Direction[] turns = {Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.NORTH};
        for (Direction next : turns) {
            clickFace(helper, player, new BlockPos(7, 1, 7), Direction.UP, ItemStack.EMPTY);
            assertIs(helper, new BlockPos(7, 1, 7), bent.state(Direction.DOWN, next), "A bent expander turned by a sneaking empty hand");
        }
        player.setShiftKeyDown(false);
        clickFace(helper, player, new BlockPos(7, 1, 7), Direction.UP, ItemStack.EMPTY);
        assertIs(helper, new BlockPos(7, 1, 7), bent.state(Direction.DOWN, Direction.NORTH), "The control: a plain click with an empty hand turned it");
        helper.assertTrue(collectDrops(helper).isEmpty(), "Placing and turning expanders dropped something");
        helper.succeed();
    }

    /** D8. Creative pick-block on a telescoping piston gives the one Telescoping Piston item, holding its parts. */
    private static void pickingATelescopingPistonGivesTheOneItem(GameTestHelper helper) {
        floor(helper);
        BlockPos pos = new BlockPos(4, 1, 4);
        List<ExpanderPath.Part> parts = List.of(STRAIGHT, bend(ExpanderPath.Dir.UP), STRAIGHT);
        telescoping(helper, pos, true, Direction.SOUTH, parts);
        FakePlayer player = survivalPlayer(helper, 0.0F, 0.0F);
        player.setGameMode(GameType.CREATIVE);
        BlockState state = at(helper, pos);
        for (boolean includeData : new boolean[] {false, true}) {
            ItemStack picked = state.getBlock().getCloneItemStack(helper.getLevel(), helper.absolutePos(pos), state, includeData, player);
            helper.assertTrue(picked.is(PistonBreaking.STICKY_TELESCOPING_PISTON_ITEM.get()) && picked.getCount() == 1,
                    "Picking a sticky telescoping piston gave " + picked + ", not one sticky telescoping piston");
            helper.assertTrue(new ExpanderParts(Direction.SOUTH, parts).equals(picked.get(PistonBreaking.EXPANDERS.get())),
                    "The picked item carries " + picked.get(PistonBreaking.EXPANDERS.get()) + ", not its parts facing south");
        }
        player.setGameMode(GameType.SURVIVAL);
        helper.succeed();
    }

    /**
     * D27. A Telescoping Piston item from 0.3.0, carrying its parts, still places, and its bend
     * turns with it (D9): set up facing east with a bend south, placed facing north it bends
     * east. Powered, it goes all the way out along that path; unpowered it folds; broken, it
     * falls apart.
     */
    private static void anOldTelescopingPistonItemStillPlacesAndWorks(GameTestHelper helper) {
        bigFloor(helper);
        ItemStack old = new ItemStack(PistonBreaking.TELESCOPING_PISTON_ITEM.get());
        old.set(PistonBreaking.EXPANDERS.get(), new ExpanderParts(Direction.EAST, List.of(STRAIGHT, bend(ExpanderPath.Dir.SOUTH))));
        Rig rig = new Rig(new BlockPos(6, 1, 8), Direction.NORTH, List.of(STRAIGHT, bend(ExpanderPath.Dir.EAST)));
        // Looking south, level: the game's piston would face north, toward the player.
        FakePlayer player = survivalPlayer(helper, 0.0F, 0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, old);
        BlockPos floorBlock = helper.absolutePos(new BlockPos(6, 0, 8));
        old.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floorBlock).add(0.0, 0.5, 0.0), Direction.UP, floorBlock, false)));
        assertTelescoping(helper, rig.base(), false, Direction.NORTH, rig.parts(), "A 0.3.0 telescoping piston placed facing north");
        helper.assertTrue(old.isEmpty(), "Placing the old item in survival didn't use it up");
        helper.startSequence()
                .thenExecute(() -> power(helper, rig.power()))
                .thenWaitUntil(() -> assertOut(helper, rig, rig.fullyOut(), "The old item placed and powered"))
                .thenExecute(() -> unpower(helper, rig.power()))
                .thenWaitUntil(() -> assertFoldedAway(helper, List.of(rig), "The old item placed, unpowered"))
                .thenExecute(() -> {
                    breakAsPlayer(helper, rig.base());
                    assertFallsApart(helper, rig, "Breaking the piston placed from a 0.3.0 item");
                })
                .thenSucceed();
    }
}
