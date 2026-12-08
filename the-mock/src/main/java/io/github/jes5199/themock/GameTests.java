package io.github.jes5199.themock;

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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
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

    // The tests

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
