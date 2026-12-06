package io.github.jes5199.luckyblockfight;

import java.util.LinkedHashMap;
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
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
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
    /** A test fails if it hasn't succeeded after this many ticks. 20 ticks are one second. */
    private static final int MAX_TICKS = 100;

    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, LuckyBlockFight.MODID);
    private static final Map<String, Consumer<GameTestHelper>> TESTS = new LinkedHashMap<>();

    static {
        test("redstone_block_stairs_power_a_lamp", GameTests::redstoneBlockStairsPowerALamp);
        test("stairs_keep_light_and_slipperiness", GameTests::stairsKeepLightAndSlipperiness);
        test("crafting_table_stairs_open_crafting", GameTests::craftingTableStairsOpenCrafting);
        test("slime_stairs_are_sticky", GameTests::slimeStairsAreSticky);
    }

    private GameTests() {
    }

    private static void test(String name, Consumer<GameTestHelper> body) {
        if (TESTS.put(name, body) != null) {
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
        for (String name : TESTS.keySet()) {
            ResourceKey<Consumer<GameTestHelper>> function = ResourceKey.create(Registries.TEST_FUNCTION, id(name));
            event.registerTest(id(name), new FunctionGameTestInstance(function, new TestData<>(environment, structure, MAX_TICKS, 0, true)));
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

        /** Right-clicks a block with an empty hand. */
        void use(GameTestHelper helper, BlockPos pos) {
            ServerLevel level = helper.getLevel();
            BlockPos absolute = helper.absolutePos(pos);
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
            level.getBlockState(absolute).useWithoutItem(level, this, hit);
        }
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
}
