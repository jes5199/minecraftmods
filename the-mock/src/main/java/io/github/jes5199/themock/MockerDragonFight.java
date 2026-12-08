package io.github.jes5199.themock;

import java.util.Optional;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Keeps one Mocker Dragon over the middle of the Mock, pays out when it is beaten, and brings
 * it back when it is called. What stage the fight is at is saved with the Mock.
 */
public final class MockerDragonFight {
    /** What is saved: the stage, and which dragon is the Mock's own (empty when there is none). */
    public record State(String stage, String dragon) {
        public static final State NEW = new State(MockerDragonRules.Stage.WAITING.name(), "");
        public static final MapCodec<State> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.STRING.fieldOf("stage").forGetter(State::stage),
                Codec.STRING.fieldOf("dragon").forGetter(State::dragon)).apply(instance, State::new));

        public MockerDragonRules.Stage at() {
            return MockerDragonRules.Stage.valueOf(stage);
        }

        public Optional<UUID> dragonId() {
            return dragon.isEmpty() ? Optional.empty() : Optional.of(UUID.fromString(dragon));
        }
    }

    private MockerDragonFight() {
    }

    public static boolean isTheMock(Level level) {
        return MockPortalRules.THE_MOCK.equals(MockPortals.dimension(level));
    }

    public static State state(ServerLevel mock) {
        return mock.getData(TheMock.DRAGON_FIGHT);
    }

    private static void set(ServerLevel mock, MockerDragonRules.Stage stage, String dragon) {
        mock.setData(TheMock.DRAGON_FIGHT, new State(stage.name(), dragon));
    }

    /** Once a second: if the Mock is waiting for a dragon and the middle is awake, the dragon appears. */
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel mock) || !isTheMock(mock) || mock.getGameTime() % 20 != 0) {
            return;
        }
        if (!MockerDragonRules.shouldAppear(state(mock).at())) {
            return;
        }
        BlockPos middle = new BlockPos(MockerDragonRules.MIDDLE_X, MockerDragonRules.FLOOR_Y, MockerDragonRules.MIDDLE_Z);
        if (mock.isPositionEntityTicking(middle)) {
            appear(mock);
        }
    }

    /** The top of the land in the middle of the Mock. Builds a floor there first if there is no land. */
    public static BlockPos middleGround(ServerLevel mock) {
        int x = MockerDragonRules.MIDDLE_X;
        int z = MockerDragonRules.MIDDLE_Z;
        if (MockPortals.topOfLand(mock, x, z) <= mock.getMinY()) {
            int radius = MockerDragonRules.FLOOR_RADIUS;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dz * dz <= radius * radius) {
                        mock.setBlock(new BlockPos(x + dx, MockerDragonRules.FLOOR_Y, z + dz), TheMock.MOCK_STONE.get().defaultBlockState(), Block.UPDATE_ALL);
                    }
                }
            }
        }
        return new BlockPos(x, MockPortals.topOfLand(mock, x, z), z);
    }

    private static int x() {
        return MockerDragonRules.MIDDLE_X;
    }

    private static int z() {
        return MockerDragonRules.MIDDLE_Z;
    }

    private static void appear(ServerLevel mock) {
        BlockPos ground = middleGround(mock);
        MockerDragon dragon = new MockerDragon(TheMock.MOCKER_DRAGON.get(), mock);
        dragon.setFightOrigin(new BlockPos(MockerDragonRules.MIDDLE_X, 0, MockerDragonRules.MIDDLE_Z));
        dragon.setPos(ground.getX() + 0.5, ground.getY() + MockerDragonRules.HEIGHT_OVER_GROUND, ground.getZ() + 0.5);
        // A new dragon only hovers on the spot. This sets it circling, as the End does for its dragon.
        dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        mock.addFreshEntity(dragon);
        set(mock, MockerDragonRules.Stage.FIGHTING, dragon.getUUID().toString());
        TheMock.LOGGER.info("A Mocker Dragon appeared over the middle of the Mock at {}. The game's record of the height there says {}",
                dragon.blockPosition().toShortString(), mock.getHeight(Heightmap.Types.MOTION_BLOCKING, x(), z()));
    }

    /**
     * A dragon has finished dying. It drops 2 pearls, or 3 one time in ten, where it died. Over
     * empty air the pearls would fall out of the world, so there they hang where the dragon was.
     */
    static void beaten(ServerLevel level, MockerDragon dragon) {
        int pearls = MockerDragonRules.pearls(dragon.getRandom().nextDouble());
        ItemEntity drop = new ItemEntity(level, dragon.getX(), dragon.getY(), dragon.getZ(), new ItemStack(TheMock.MOCKER_PEARL.get(), pearls), 0.0, 0.0, 0.0);
        drop.setDefaultPickUpDelay();
        if (!hasGroundBelow(level, dragon.blockPosition())) {
            drop.setNoGravity(true);
        }
        level.addFreshEntity(drop);
        gone(level, dragon);
    }

    /** If this was the Mock's own dragon, the fight is over until the dragon is called back. */
    static void gone(ServerLevel level, MockerDragon dragon) {
        if (!isTheMock(level)) {
            return;
        }
        State state = state(level);
        if (state.at() == MockerDragonRules.Stage.FIGHTING && state.dragon().equals(dragon.getUUID().toString())) {
            set(level, MockerDragonRules.Stage.BEATEN, "");
        }
    }

    private static boolean hasGroundBelow(ServerLevel level, BlockPos from) {
        BlockPos.MutableBlockPos at = from.mutable();
        while (at.getY() >= level.getMinY()) {
            if (!level.getBlockState(at).isAir()) {
                return true;
            }
            at.move(0, -1, 0);
        }
        return false;
    }

    /**
     * A Mocker pearl was used on a block. In the Mock, on Mock Stone near the middle, after the
     * dragon has been beaten, that calls the dragon back. Returns whether it did.
     */
    public static boolean callBack(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel mock) || !isTheMock(mock) || !mock.getBlockState(pos).is(TheMock.MOCK_STONE.get())) {
            return false;
        }
        if (!MockerDragonRules.nearMiddle(pos.getX(), pos.getZ()) || !MockerDragonRules.canBeCalledBack(state(mock).at())) {
            return false;
        }
        set(mock, MockerDragonRules.Stage.WAITING, "");
        return true;
    }
}
