package io.github.jes5199.luckyblockfight;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BlastFurnaceMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Tests that run inside a real server, started with {@code gradlew runGameTestServer}. They check
 * what the unit tests can't reach: how blocks behave once they are in a world.
 *
 * <p>To add a test, write a method that takes a {@link GameTestHelper} and add a line for it to
 * the list at the top. Every test gets its own empty space of {@value #SIZE} blocks a side, with
 * positions counted from 0 at one corner, and must end by calling {@code succeed()}, or by
 * finishing a sequence with {@code thenSucceed()}. A test that never does fails when its time is
 * up. The game only looks for these tests on a test server, never in a normal game.
 */
public final class GameTests {
    /** How wide, deep and tall each test's space is. tools/make_empty_structure.py writes it. */
    public static final int SIZE = 5;
    /** A test fails if it hasn't succeeded after this many ticks, unless it asks for more. 20 ticks are one second. */
    private static final int MAX_TICKS = 100;

    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, LuckyBlockFight.MODID);
    /** Each test's name and how many ticks it may take. */
    private static final Map<String, Integer> TESTS = new LinkedHashMap<>();

    static {
        test("redstone_block_stairs_power_a_lamp", GameTests::redstoneBlockStairsPowerALamp);
        test("stairs_keep_light_and_slipperiness", GameTests::stairsKeepLightAndSlipperiness);
        test("crafting_table_stairs_open_crafting", GameTests::craftingTableStairsOpenCrafting);
        test("slime_stairs_are_sticky", GameTests::slimeStairsAreSticky);
        test("lamp_stairs_light_while_powered", GameTests::lampStairsLightWhilePowered);
        test("bulb_stairs_switch_on_each_signal", GameTests::bulbStairsSwitchOnEachSignal);
        test("redstone_ore_stairs_glow_when_hit", GameTests::redstoneOreStairsGlowWhenHit);
        test("target_stairs_give_power_when_hit", GameTests::targetStairsGivePowerWhenHit);
        test("note_block_stairs_tune_and_take_power", GameTests::noteBlockStairsTuneAndTakePower);
        test("sponge_stairs_soak_up_water", GameTests::spongeStairsSoakUpWater);
        test("furnace_stairs_cook", 300, GameTests::furnaceStairsCook);
        test("blast_furnace_stairs_cook_faster", 300, GameTests::blastFurnaceStairsCookFaster);
        test("storage_stairs_hold_and_spill", GameTests::storageStairsHoldAndSpill);
        test("dispenser_stairs_fire_out_of_the_low_side", GameTests::dispenserStairsFireOutOfTheLowSide);
        test("dropper_stairs_drop_items", GameTests::dropperStairsDropItems);
        test("lucky_block_counts_as_land_and_stops_water", GameTests::luckyBlockCountsAsLandAndStopsWater);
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
            LuckyBlockFight.LOGGER.info("Game test {} started", id(name));
            body.accept(helper);
        });
    }

    public static void register(IEventBus modBus) {
        FUNCTIONS.register(modBus);
        modBus.addListener(GameTests::onRegisterGameTests);
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(LuckyBlockFight.MODID, name);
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
        LuckyBlockFight.LOGGER.info("Registered {} game tests", TESTS.size());
    }

    // What tests share

    /** The extra stairs made from a vanilla block, like "slime_block". */
    static Block stairs(String base) {
        return ExtraStairs.fromBase(base).orElseThrow(() -> new IllegalStateException("There are no " + base + " stairs")).get();
    }

    /** Puts a block in the test's space and gives back its state as the world now has it. */
    static BlockState place(GameTestHelper helper, BlockPos pos, Block block) {
        helper.setBlock(pos, block);
        return helper.getBlockState(pos);
    }

    /**
     * A player who stands on top of a block and remembers the screen that using a block opens.
     * NeoForge's fake players ignore screens, and nothing is on the other end to show one to.
     */
    static final class TestPlayer extends FakePlayer {
        private @Nullable AbstractContainerMenu opened;

        TestPlayer(GameTestHelper helper, BlockPos standingOn) {
            super(helper.getLevel(), new GameProfile(UUID.randomUUID(), "test-player"));
            Vec3 feet = helper.absoluteVec(Vec3.atBottomCenterOf(standingOn.above()));
            snapTo(feet.x, feet.y, feet.z);
        }

        @Override
        public OptionalInt openMenu(@Nullable MenuProvider provider, @Nullable Consumer<RegistryFriendlyByteBuf> extraData) {
            if (provider == null) {
                return OptionalInt.empty();
            }
            this.opened = provider.createMenu(1, getInventory(), this);
            if (this.opened == null) {
                return OptionalInt.empty();
            }
            this.containerMenu = this.opened;
            return OptionalInt.of(1);
        }

        /** The screen the last use opened, or null for none. */
        @Nullable AbstractContainerMenu opened() {
            return this.opened;
        }

        /** Left-clicks a block, as when starting to mine it. */
        void hit(GameTestHelper helper, BlockPos pos) {
            ServerLevel level = helper.getLevel();
            BlockPos absolute = helper.absolutePos(pos);
            level.getBlockState(absolute).attack(level, absolute, this);
        }

        /** Right-clicks a block with an empty hand. */
        void use(GameTestHelper helper, BlockPos pos) {
            ServerLevel level = helper.getLevel();
            BlockPos absolute = helper.absolutePos(pos);
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
            level.getBlockState(absolute).useWithoutItem(level, this, hit);
        }
    }

    private static boolean lit(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockState(pos).getValue(BlockStateProperties.LIT);
    }

    private static int light(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockState(pos).getLightEmission();
    }

    private static BaseContainerBlockEntity container(GameTestHelper helper, BlockPos pos) {
        BlockEntity found = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        if (!(found instanceof BaseContainerBlockEntity container)) {
            throw new IllegalStateException("The block at " + pos + " holds no items: " + found);
        }
        return container;
    }

    /** Everything of one kind within 4 blocks of a block, like the arrows a dispenser fired. */
    private static <T extends Entity> List<T> near(GameTestHelper helper, BlockPos pos, Class<T> kind) {
        return helper.getLevel().getEntitiesOfClass(kind, new AABB(helper.absolutePos(pos)).inflate(4.0));
    }

    /** How far an entity is from a block's middle toward a side, in the test's own directions. */
    private static double distanceToward(GameTestHelper helper, BlockPos pos, Entity entity, Direction side) {
        Vec3 from = Vec3.atCenterOf(helper.absolutePos(pos));
        Vec3 to = Vec3.atCenterOf(helper.absolutePos(pos.relative(side)));
        return entity.position().subtract(from).dot(to.subtract(from));
    }

    // The tests

    /** A lamp beside redstone block stairs lights up. A lamp beside obsidian stairs stays dark. */
    private static void redstoneBlockStairsPowerALamp(GameTestHelper helper) {
        BlockPos poweredLamp = new BlockPos(0, 1, 0);
        BlockPos darkLamp = new BlockPos(0, 1, 4);
        place(helper, poweredLamp, Blocks.REDSTONE_LAMP);
        place(helper, darkLamp, Blocks.REDSTONE_LAMP);
        helper.assertBlockProperty(poweredLamp, RedstoneLampBlock.LIT, false);
        place(helper, poweredLamp.east(), stairs("redstone_block"));
        place(helper, darkLamp.east(), stairs("obsidian"));
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    helper.assertBlockProperty(poweredLamp, RedstoneLampBlock.LIT, true);
                    helper.assertBlockProperty(darkLamp, RedstoneLampBlock.LIT, false);
                })
                .thenSucceed();
    }

    /** These come from properties the stairs copy, which is why they need no code of their own. */
    private static void stairsKeepLightAndSlipperiness(GameTestHelper helper) {
        BlockState glowstone = place(helper, new BlockPos(1, 1, 1), stairs("glowstone"));
        helper.assertTrue(glowstone.getLightEmission() == 15, "Glowstone stairs give light " + glowstone.getLightEmission() + ", not 15");
        BlockState obsidian = place(helper, new BlockPos(3, 1, 1), stairs("obsidian"));
        helper.assertTrue(obsidian.getLightEmission() == 0, "Obsidian stairs give light " + obsidian.getLightEmission() + ", not 0");

        float ice = Blocks.ICE.getFriction();
        float iceStairs = stairs("ice").getFriction();
        helper.assertTrue(ice > Blocks.STONE.getFriction(), "Ice is no more slippery than stone, so this test proves nothing");
        helper.assertTrue(iceStairs == ice, "Ice stairs have friction " + iceStairs + ", but ice has " + ice);
        helper.succeed();
    }

    /**
     * Using crafting table stairs opens a crafting screen that stays open. Vanilla's own crafting
     * screen closes at once when it isn't opened from a real crafting table, which is checked here
     * too, so this test can tell the two apart.
     */
    private static void craftingTableStairsOpenCrafting(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        place(helper, pos, stairs("crafting_table"));
        TestPlayer player = new TestPlayer(helper, pos);
        player.use(helper, pos);

        AbstractContainerMenu menu = player.opened();
        helper.assertTrue(menu instanceof CraftingMenu, "Using crafting table stairs opened " + menu + ", not a crafting screen");
        helper.assertTrue(menu.stillValid(player), "The crafting screen wants to close straight away");
        ContainerLevelAccess here = ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(pos));
        helper.assertFalse(new CraftingMenu(2, player.getInventory(), here).stillValid(player),
                "Vanilla's crafting screen accepts the stairs, so this test proves nothing");

        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    helper.assertTrue(player.containerMenu == menu, "The crafting screen was closed");
                    helper.assertTrue(menu.stillValid(player), "The crafting screen wants to close after a few ticks");
                    // Once the stairs are gone the screen has to close, like any table's.
                    helper.setBlock(pos, Blocks.AIR);
                    helper.assertFalse(menu.stillValid(player), "The crafting screen stays open with the stairs gone");
                })
                .thenSucceed();
    }

    /** Pistons ask the block's state these two questions to decide what moves together. */
    private static void slimeStairsAreSticky(GameTestHelper helper) {
        BlockState slime = place(helper, new BlockPos(1, 1, 1), stairs("slime_block"));
        helper.assertTrue(slime.isStickyBlock(), "Slime stairs don't stick to pistons");
        helper.assertTrue(slime.isSlimeBlock(), "Slime stairs don't count as slime");
        BlockState obsidian = place(helper, new BlockPos(3, 1, 1), stairs("obsidian"));
        helper.assertFalse(obsidian.isStickyBlock(), "Obsidian stairs stick to pistons");
        helper.succeed();
    }

    /** Lamp stairs light up with power beside them and go dark a moment after it's gone. */
    private static void lampStairsLightWhilePowered(GameTestHelper helper) {
        BlockPos lamp = new BlockPos(1, 1, 1);
        BlockPos alone = new BlockPos(1, 1, 4);
        place(helper, lamp, stairs("redstone_lamp"));
        place(helper, alone, stairs("redstone_lamp"));
        helper.assertFalse(lit(helper, lamp), "Lamp stairs are lit with no power");
        helper.assertTrue(light(helper, lamp) == 0, "Unlit lamp stairs give light " + light(helper, lamp));
        helper.setBlock(lamp.east(), Blocks.REDSTONE_BLOCK);
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(lit(helper, lamp), "Lamp stairs stay dark beside a redstone block");
                    helper.assertTrue(light(helper, lamp) == 15, "Lit lamp stairs give light " + light(helper, lamp) + ", not 15");
                    helper.assertFalse(lit(helper, alone), "Lamp stairs with no power lit up");
                    helper.setBlock(lamp.east(), Blocks.AIR);
                })
                .thenIdle(10)
                .thenExecute(() -> helper.assertFalse(lit(helper, lamp), "Lamp stairs stay lit after the power is gone"))
                .thenSucceed();
    }

    /** Bulb stairs change on each new signal, not while it lasts or when it ends. */
    private static void bulbStairsSwitchOnEachSignal(GameTestHelper helper) {
        BlockPos bulb = new BlockPos(1, 1, 1);
        place(helper, bulb, stairs("waxed_copper_bulb"));
        helper.assertFalse(lit(helper, bulb), "Bulb stairs start lit");
        helper.setBlock(bulb.east(), Blocks.REDSTONE_BLOCK);
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(lit(helper, bulb), "Bulb stairs didn't light on the first signal");
                    helper.assertTrue(light(helper, bulb) == 15, "Lit bulb stairs give light " + light(helper, bulb) + ", not 15");
                    helper.assertTrue(helper.getBlockState(bulb).getValue(BlockStateProperties.POWERED), "Bulb stairs don't know they're powered");
                    helper.setBlock(bulb.east(), Blocks.AIR);
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(lit(helper, bulb), "Bulb stairs went dark when the signal ended");
                    helper.setBlock(bulb.east(), Blocks.REDSTONE_BLOCK);
                })
                .thenIdle(2)
                .thenExecute(() -> helper.assertFalse(lit(helper, bulb), "Bulb stairs didn't switch off on the second signal"))
                .thenSucceed();
    }

    private static void redstoneOreStairsGlowWhenHit(GameTestHelper helper) {
        BlockPos ore = new BlockPos(2, 1, 2);
        place(helper, ore, stairs("redstone_ore"));
        helper.assertFalse(lit(helper, ore), "Redstone ore stairs start out glowing");
        TestPlayer player = new TestPlayer(helper, ore);
        player.hit(helper, ore);
        helper.assertTrue(lit(helper, ore), "Redstone ore stairs don't glow when hit");
        helper.assertTrue(light(helper, ore) == 9, "Glowing redstone ore stairs give light " + light(helper, ore) + ", not 9");
        helper.succeed();
    }

    /** An arrow in the middle of target stairs gives full power, which then runs out. */
    private static void targetStairsGivePowerWhenHit(GameTestHelper helper) {
        BlockPos target = new BlockPos(2, 1, 2);
        BlockPos lamp = target.east();
        BlockState state = place(helper, target, stairs("target"));
        place(helper, lamp, Blocks.REDSTONE_LAMP);
        helper.assertTrue(state.getValue(BlockStateProperties.POWER) == 0, "Target stairs start with power");

        AbstractArrow arrow = helper.spawn(EntityTypes.ARROW, target.above(2));
        BlockPos absolute = helper.absolutePos(target);
        // The middle of the top face.
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute).add(0.0, 0.5, 0.0), Direction.UP, absolute, false);
        state.onProjectileHit(helper.getLevel(), state, hit, arrow);
        int power = helper.getBlockState(target).getValue(BlockStateProperties.POWER);
        helper.assertTrue(power == 15, "A hit in the middle gave power " + power + ", not 15");
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, true))
                .thenIdle(30)
                .thenExecute(() -> {
                    int later = helper.getBlockState(target).getValue(BlockStateProperties.POWER);
                    helper.assertTrue(later == 0, "Target stairs still give power " + later + " long after the hit");
                })
                .thenSucceed();
    }

    private static void noteBlockStairsTuneAndTakePower(GameTestHelper helper) {
        BlockPos note = new BlockPos(2, 1, 2);
        place(helper, note, stairs("note_block"));
        TestPlayer player = new TestPlayer(helper, note.east());
        player.use(helper, note);
        player.use(helper, note);
        int tuned = helper.getBlockState(note).getValue(BlockStateProperties.NOTE);
        helper.assertTrue(tuned == 2, "Two uses left note block stairs on note " + tuned + ", not 2");
        helper.setBlock(note.west(), Blocks.REDSTONE_BLOCK);
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(helper.getBlockState(note).getValue(BlockStateProperties.POWERED), "Note block stairs ignore redstone power");
                    int kept = helper.getBlockState(note).getValue(BlockStateProperties.NOTE);
                    helper.assertTrue(kept == 2, "Power changed the note to " + kept);
                })
                .thenSucceed();
    }

    /**
     * In this version of the game a block only counts as solid ground, in the game's record of
     * how high the land is, if it is listed in the game's "blocks motion" tags. A Lucky Block
     * must be. Taking it out of the tag makes the first check here fail.
     *
     * <p>The second half checks that water flows up to a Lucky Block and stops, while a torch on
     * the other side of the same water is washed away. That holds with or without the tag: it
     * was tried both ways. It is kept as a plain check on the block, not as proof of the tag.
     */
    private static void luckyBlockCountsAsLandAndStopsWater(GameTestHelper helper) {
        BlockState lucky = LuckyBlockFight.LUCKY_BLOCK.get().defaultBlockState();
        helper.assertTrue(lucky.is(BlockTags.BLOCKS_MOTION_IN_HEIGHTMAP), "The game doesn't count a Lucky Block as solid ground");
        helper.assertFalse(LuckyBlockFight.RESET_BUTTON.get().defaultBlockState().is(BlockTags.BLOCKS_MOTION_IN_HEIGHTMAP),
                "The game counts a button as solid ground, so the check on the Lucky Block proves nothing");

        // A stone trough one block wide: Lucky Block, a gap, the water, a gap, a torch.
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                if (z != 2) {
                    helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
                }
            }
        }
        BlockPos block = new BlockPos(0, 1, 2);
        BlockPos beside = new BlockPos(1, 1, 2);
        BlockPos source = new BlockPos(2, 1, 2);
        BlockPos torch = new BlockPos(4, 1, 2);
        helper.setBlock(block, lucky);
        helper.setBlock(torch, Blocks.TORCH);
        helper.assertTrue(helper.getBlockState(torch).is(Blocks.TORCH), "The torch wasn't placed, so this test proves nothing");
        helper.setBlock(source, Blocks.WATER);

        helper.startSequence().thenIdle(60).thenExecute(() -> {
            helper.assertTrue(helper.getBlockState(beside).is(Blocks.WATER), "The water didn't flow up to the Lucky Block: beside it is " + helper.getBlockState(beside));
            helper.assertTrue(helper.getBlockState(torch).is(Blocks.WATER), "The water didn't wash the torch away, so it wasn't flowing: there is " + helper.getBlockState(torch));
            BlockState after = helper.getBlockState(block);
            helper.assertTrue(after.is(LuckyBlockFight.LUCKY_BLOCK.get()), "Water flowing against a Lucky Block left " + after + " in its place");
            helper.assertTrue(after.getFluidState().isEmpty(), "There is water inside the Lucky Block");
        }).thenSucceed();
    }

    /** Sponge stairs beside water turn wet, facing the same way, and the water is gone. */
    private static void spongeStairsSoakUpWater(GameTestHelper helper) {
        BlockPos sponge = new BlockPos(2, 1, 2);
        BlockPos dry = new BlockPos(0, 3, 0);
        helper.setBlock(sponge.east(), Blocks.WATER);
        helper.setBlock(sponge.north(), Blocks.WATER);
        helper.assertTrue(helper.getBlockState(sponge.east()).is(Blocks.WATER), "The water wasn't placed, so this test proves nothing");
        BlockState placed = stairs("sponge").defaultBlockState().setValue(StairBlock.FACING, Direction.WEST);
        helper.setBlock(sponge, placed);
        place(helper, dry, stairs("sponge"));

        BlockState after = helper.getBlockState(sponge);
        helper.assertTrue(after.is(stairs("wet_sponge")), "Sponge stairs beside water became " + after.getBlock() + ", not wet sponge stairs");
        helper.assertTrue(after.getValue(StairBlock.FACING) == Direction.WEST, "The wet sponge stairs turned to face " + after.getValue(StairBlock.FACING));
        helper.assertFalse(helper.getBlockState(sponge.east()).is(Blocks.WATER), "The water beside the sponge stairs is still there");
        helper.assertFalse(helper.getBlockState(sponge.north()).is(Blocks.WATER), "The water behind the sponge stairs is still there");
        helper.assertTrue(helper.getBlockState(dry).is(stairs("sponge")), "Sponge stairs with no water near turned wet");
        helper.succeed();
    }

    /** Furnace stairs burn fuel, light up while they do, and turn a log into charcoal. */
    private static void furnaceStairsCook(GameTestHelper helper) {
        BlockPos furnace = new BlockPos(2, 1, 2);
        place(helper, furnace, stairs("furnace"));
        BaseContainerBlockEntity inside = container(helper, furnace);
        helper.assertTrue(inside instanceof ContainerStairs.FurnaceBlockEntity, "Furnace stairs hold " + inside);
        TestPlayer player = new TestPlayer(helper, furnace);
        player.use(helper, furnace);
        helper.assertTrue(player.opened() instanceof FurnaceMenu, "Using furnace stairs opened " + player.opened());
        helper.assertFalse(lit(helper, furnace), "Furnace stairs are lit while empty");

        inside.setItem(0, new ItemStack(Items.OAK_LOG));
        inside.setItem(1, new ItemStack(Items.COAL));
        helper.startSequence()
                .thenIdle(20)
                .thenExecute(() -> {
                    helper.assertTrue(lit(helper, furnace), "Furnace stairs aren't lit while burning");
                    helper.assertTrue(light(helper, furnace) == 13, "Burning furnace stairs give light " + light(helper, furnace) + ", not 13");
                    helper.assertTrue(inside.getItem(2).isEmpty(), "Furnace stairs finished cooking in one second");
                })
                .thenIdle(200)
                .thenExecute(() -> helper.assertTrue(inside.getItem(2).is(Items.CHARCOAL),
                        "After 11 seconds the furnace stairs made " + inside.getItem(2) + ", not charcoal"))
                .thenSucceed();
    }

    /**
     * Blast furnace stairs keep pace with a real blast furnace, tick for tick, from the same ore
     * and fuel. Furnace stairs are slower, so each kind is doing its own base block's cooking.
     */
    private static void blastFurnaceStairsCookFaster(GameTestHelper helper) {
        BlockPos blast = new BlockPos(0, 1, 0);
        BlockPos plain = new BlockPos(2, 1, 2);
        BlockPos vanilla = new BlockPos(4, 1, 4);
        place(helper, blast, stairs("blast_furnace"));
        place(helper, plain, stairs("furnace"));
        place(helper, vanilla, Blocks.BLAST_FURNACE);
        TestPlayer player = new TestPlayer(helper, blast);
        player.use(helper, blast);
        helper.assertTrue(player.opened() instanceof BlastFurnaceMenu, "Using blast furnace stairs opened " + player.opened());
        for (BlockPos pos : List.of(blast, plain, vanilla)) {
            // Two to smelt, so the fuel has to last as long in the stairs as in the real thing.
            container(helper, pos).setItem(0, new ItemStack(Items.RAW_IRON, 2));
            container(helper, pos).setItem(1, new ItemStack(Items.OAK_PLANKS));
        }
        int[] ticks = {0};
        helper.onEachTick(() -> {
            ticks[0]++;
            String stairsHold = describe(container(helper, blast)) + ", lit " + lit(helper, blast);
            String vanillaHolds = describe(container(helper, vanilla)) + ", lit " + lit(helper, vanilla);
            helper.assertTrue(stairsHold.equals(vanillaHolds), "On tick " + ticks[0] + " the blast furnace stairs hold " + stairsHold
                    + " but a blast furnace holds " + vanillaHolds);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(container(helper, vanilla).getItem(2).is(Items.IRON_INGOT), "The blast furnace hasn't made iron: " + describe(container(helper, vanilla)));
            helper.assertTrue(container(helper, plain).getItem(2).isEmpty(), "Furnace stairs smelted iron as fast as a blast furnace: " + describe(container(helper, plain)));
        });
    }

    private static String describe(BaseContainerBlockEntity furnace) {
        return "in " + furnace.getItem(0) + ", fuel " + furnace.getItem(1) + ", out " + furnace.getItem(2);
    }

    /** Barrel and shulker box stairs hold 27 stacks, tell a comparator, and spill when broken. */
    private static void storageStairsHoldAndSpill(GameTestHelper helper) {
        BlockPos barrel = new BlockPos(1, 1, 1);
        BlockPos shulker = new BlockPos(3, 1, 3);
        place(helper, barrel, stairs("barrel"));
        place(helper, shulker, stairs("red_shulker_box"));
        TestPlayer player = new TestPlayer(helper, barrel);
        player.use(helper, barrel);
        helper.assertTrue(player.opened() instanceof ChestMenu chest && chest.getRowCount() == 3,
                "Using barrel stairs opened " + player.opened() + ", not three rows of slots");
        helper.assertTrue(container(helper, shulker).getContainerSize() == 27,
                "Shulker box stairs have " + container(helper, shulker).getContainerSize() + " slots");

        BlockPos absolute = helper.absolutePos(barrel);
        BlockState state = helper.getBlockState(barrel);
        helper.assertTrue(state.getAnalogOutputSignal(helper.getLevel(), absolute, Direction.NORTH) == 0, "Empty barrel stairs give a comparator signal");
        container(helper, barrel).setItem(5, new ItemStack(Items.DIAMOND, 64));
        helper.assertTrue(state.getAnalogOutputSignal(helper.getLevel(), absolute, Direction.NORTH) > 0, "Barrel stairs holding diamonds give no comparator signal");
        helper.assertTrue(near(helper, barrel, ItemEntity.class).isEmpty(), "There are loose items before the barrel stairs are broken");

        helper.setBlock(barrel, Blocks.AIR);
        helper.startSequence()
                .thenIdle(1)
                .thenExecute(() -> {
                    List<ItemEntity> spilled = near(helper, barrel, ItemEntity.class);
                    // Spilled stacks come out in a few smaller piles.
                    int diamonds = spilled.stream().filter(item -> item.getItem().is(Items.DIAMOND)).mapToInt(item -> item.getItem().getCount()).sum();
                    helper.assertTrue(diamonds == 64 && spilled.stream().allMatch(item -> item.getItem().is(Items.DIAMOND)),
                            "Breaking the barrel stairs spilled " + spilled.stream().map(ItemEntity::getItem).toList() + ", not 64 diamonds");
                })
                .thenSucceed();
    }

    /** Dispenser stairs shoot an arrow out of the low side, the opposite of the way they face. */
    private static void dispenserStairsFireOutOfTheLowSide(GameTestHelper helper) {
        BlockPos dispenser = new BlockPos(2, 1, 2);
        helper.setBlock(dispenser, stairs("dispenser").defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        container(helper, dispenser).setItem(0, new ItemStack(Items.ARROW));
        helper.assertTrue(near(helper, dispenser, AbstractArrow.class).isEmpty(), "There is an arrow before the dispenser stairs fire");
        helper.setBlock(dispenser.east(), Blocks.REDSTONE_BLOCK);
        helper.startSequence()
                .thenIdle(6)
                .thenExecute(() -> {
                    helper.assertTrue(container(helper, dispenser).isEmpty(), "The dispenser stairs still hold their arrow");
                    List<AbstractArrow> arrows = near(helper, dispenser, AbstractArrow.class);
                    helper.assertTrue(arrows.size() == 1, "The dispenser stairs fired " + arrows.size() + " arrows");
                    double out = distanceToward(helper, dispenser, arrows.get(0), Direction.SOUTH);
                    helper.assertTrue(out > 0.5, "The arrow is " + out + " blocks toward the low side, so it went the wrong way");
                    helper.assertTrue(near(helper, dispenser, ItemEntity.class).isEmpty(), "The dispenser stairs dropped the arrow as an item too");
                })
                .thenSucceed();
    }

    /** Dropper stairs drop the same arrow as an item, and do nothing while the power stays on. */
    private static void dropperStairsDropItems(GameTestHelper helper) {
        BlockPos dropper = new BlockPos(2, 1, 2);
        helper.setBlock(dropper, stairs("dropper").defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        container(helper, dropper).setItem(0, new ItemStack(Items.ARROW, 2));
        helper.setBlock(dropper.east(), Blocks.REDSTONE_BLOCK);
        helper.startSequence()
                .thenIdle(20)
                .thenExecute(() -> {
                    helper.assertTrue(near(helper, dropper, AbstractArrow.class).isEmpty(), "The dropper stairs shot the arrow");
                    List<ItemEntity> dropped = near(helper, dropper, ItemEntity.class);
                    helper.assertTrue(dropped.size() == 1 && dropped.get(0).getItem().is(Items.ARROW),
                            "The dropper stairs dropped " + dropped.stream().map(ItemEntity::getItem).toList());
                    helper.assertTrue(container(helper, dropper).getItem(0).getCount() == 1,
                            "One signal took " + (2 - container(helper, dropper).getItem(0).getCount()) + " arrows from the dropper stairs");
                })
                .thenSucceed();
    }
}
