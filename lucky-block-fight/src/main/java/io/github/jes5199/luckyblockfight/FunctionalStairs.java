package io.github.jes5199.luckyblockfight;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Stairs whose function needs block state of its own, like a lamp being lit. The base block's code
 * can't be borrowed for these, because it reads and writes that state on a block that must stay
 * stairs, so each kind is written again here to match vanilla.
 *
 * <p>The extra state doesn't change which model a stair uses unless its blockstate file says so.
 * {@code tools/lit_stairs.py} writes the lit looks for lamps and copper bulbs.
 */
public final class FunctionalStairs {
    private static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final IntegerProperty POWER = BlockStateProperties.POWER;
    private static final IntegerProperty NOTE = BlockStateProperties.NOTE;

    private static final int SPONGE_REACH = 6;
    private static final int SPONGE_LIMIT = 64;
    private static boolean soaking;

    private FunctionalStairs() {
    }

    /** The right kind of stairs for a function. Most functions need nothing more than the plain kind. */
    public static ExtraStairs.ExtraStairBlock create(BlockState baseState, StairFunctions.Function function, BlockBehaviour.Properties properties) {
        return switch (function) {
            case LAMP, GLOW -> new LitStairs(baseState, function, properties);
            case BULB -> new BulbStairs(baseState, function, properties);
            case TARGET -> new TargetStairs(baseState, function, properties);
            case NOTE -> new NoteStairs(baseState, function, properties);
            case FURNACE -> new ContainerStairs.FurnaceStairs(baseState, function, properties);
            case DISPENSER, DROPPER -> new ContainerStairs.DispenserStairs(baseState, function, properties);
            case STORAGE -> new ContainerStairs.StorageStairs(baseState, function, properties);
            default -> new ExtraStairs.ExtraStairBlock(baseState, function, properties);
        };
    }

    /** Redstone lamps, which are lit while powered, and redstone ore, which is lit by touch. */
    public static class LitStairs extends ExtraStairs.ExtraStairBlock {
        public LitStairs(BlockState baseState, StairFunctions.Function function, BlockBehaviour.Properties properties) {
            super(baseState, function, properties);
            registerDefaultState(defaultBlockState().setValue(LIT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(LIT);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            BlockState state = super.getStateForPlacement(context);
            if (state == null || this.function != StairFunctions.Function.LAMP) {
                return state;
            }
            return state.setValue(LIT, context.getLevel().hasNeighborSignal(context.getClickedPos()));
        }

        @Override
        protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
            super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
            if (this.function != StairFunctions.Function.LAMP || level.isClientSide()) {
                return;
            }
            boolean lit = state.getValue(LIT);
            if (lit != level.hasNeighborSignal(pos)) {
                if (lit) {
                    // Vanilla lamps wait 4 ticks before going dark, so a flickering signal keeps them lit.
                    level.scheduleTick(pos, this, 4);
                } else {
                    level.setBlock(pos, state.cycle(LIT), Block.UPDATE_CLIENTS);
                }
            }
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (this.function == StairFunctions.Function.LAMP && state.getValue(LIT) && !level.hasNeighborSignal(pos)) {
                level.setBlock(pos, state.cycle(LIT), Block.UPDATE_CLIENTS);
            }
        }

        @Override
        protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
            glow(state, level, pos);
            super.attack(state, level, pos, player);
        }

        @Override
        public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            if (!entity.isSteppingCarefully()) {
                glow(state, level, pos);
            }
            super.stepOn(level, pos, state, entity);
        }

        private void glow(BlockState state, Level level, BlockPos pos) {
            if (this.function == StairFunctions.Function.GLOW && !level.isClientSide() && !state.getValue(LIT)) {
                level.setBlockAndUpdate(pos, state.setValue(LIT, true));
            }
        }

        @Override
        protected boolean isRandomlyTicking(BlockState state) {
            return this.function == StairFunctions.Function.GLOW ? state.getValue(LIT) : super.isRandomlyTicking(state);
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (this.function == StairFunctions.Function.GLOW && state.getValue(LIT)) {
                level.setBlockAndUpdate(pos, state.setValue(LIT, false));
            }
        }
    }

    /** Copper bulbs: each new redstone signal switches the light, and a comparator reads it. */
    public static class BulbStairs extends ExtraStairs.ExtraStairBlock {
        public BulbStairs(BlockState baseState, StairFunctions.Function function, BlockBehaviour.Properties properties) {
            super(baseState, function, properties);
            registerDefaultState(defaultBlockState().setValue(LIT, false).setValue(POWERED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(LIT, POWERED);
        }

        @Override
        protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
            super.onPlace(state, level, pos, oldState, movedByPiston);
            if (oldState.getBlock() != state.getBlock() && level instanceof ServerLevel serverLevel) {
                checkAndFlip(state, serverLevel, pos);
            }
        }

        @Override
        protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
            super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
            if (level instanceof ServerLevel serverLevel) {
                checkAndFlip(state, serverLevel, pos);
            }
        }

        private void checkAndFlip(BlockState state, ServerLevel level, BlockPos pos) {
            boolean signal = level.hasNeighborSignal(pos);
            if (signal == state.getValue(POWERED)) {
                return;
            }
            BlockState next = state;
            if (!state.getValue(POWERED)) {
                next = next.cycle(LIT);
                level.playSound(null, pos, next.getValue(LIT) ? SoundEvents.COPPER_BULB_TURN_ON : SoundEvents.COPPER_BULB_TURN_OFF, SoundSource.BLOCKS);
            }
            level.setBlockAndUpdate(pos, next.setValue(POWERED, signal));
        }

        @Override
        protected boolean hasAnalogOutputSignal(BlockState state) {
            return true;
        }

        @Override
        protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
            return level.getBlockState(pos).getValue(LIT) ? 15 : 0;
        }
    }

    /** Targets: a projectile hit gives redstone power for a moment, more for a hit near the middle. */
    public static class TargetStairs extends ExtraStairs.ExtraStairBlock {
        public TargetStairs(BlockState baseState, StairFunctions.Function function, BlockBehaviour.Properties properties) {
            super(baseState, function, properties);
            registerDefaultState(defaultBlockState().setValue(POWER, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(POWER);
        }

        @Override
        protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
            BlockPos pos = hit.getBlockPos();
            if (level.isClientSide() || level.getBlockTicks().hasScheduledTick(pos, this)) {
                return;
            }
            Vec3 at = hit.getLocation();
            char face = switch (hit.getDirection().getAxis()) {
                case X -> 'x';
                case Y -> 'y';
                case Z -> 'z';
            };
            int power = StairFunctions.targetPower(at.x - Math.floor(at.x), at.y - Math.floor(at.y), at.z - Math.floor(at.z), face);
            level.setBlockAndUpdate(pos, state.setValue(POWER, power));
            // Arrows stick in the target, so they hold the signal for longer than a snowball does.
            level.scheduleTick(pos, this, projectile instanceof AbstractArrow ? 20 : 8);
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (state.getValue(POWER) != 0) {
                level.setBlockAndUpdate(pos, state.setValue(POWER, 0));
            }
        }

        @Override
        protected boolean isSignalSource(BlockState state) {
            return true;
        }

        @Override
        protected int ownSignal(BlockState state, BlockGetter level, BlockPos pos) {
            return state.getValue(POWER);
        }

        @Override
        protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
            return state.getValue(POWER);
        }
    }

    /**
     * Note blocks. The note is kept in the block's state as in vanilla. The instrument isn't: it's
     * worked out from the blocks above and below each time a note plays.
     */
    public static class NoteStairs extends ExtraStairs.ExtraStairBlock {
        public NoteStairs(BlockState baseState, StairFunctions.Function function, BlockBehaviour.Properties properties) {
            super(baseState, function, properties);
            registerDefaultState(defaultBlockState().setValue(NOTE, 0).setValue(POWERED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(NOTE, POWERED);
        }

        private static NoteBlockInstrument instrument(BlockGetter level, BlockPos pos) {
            NoteBlockInstrument above = level.getBlockState(pos.above()).instrument();
            if (above.worksAboveNoteBlock()) {
                return above;
            }
            NoteBlockInstrument below = level.getBlockState(pos.below()).instrument();
            return below.worksAboveNoteBlock() ? NoteBlockInstrument.HARP : below;
        }

        private void playNote(Entity entity, Level level, BlockPos pos) {
            if (instrument(level, pos).worksAboveNoteBlock() || level.getBlockState(pos.above()).isAir()) {
                level.blockEvent(pos, this, 0, 0);
                level.gameEvent(entity, GameEvent.NOTE_BLOCK_PLAY, pos);
            }
        }

        @Override
        protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
            super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
            boolean signal = level.hasNeighborSignal(pos);
            if (signal != state.getValue(POWERED)) {
                if (signal) {
                    playNote(null, level, pos);
                }
                level.setBlockAndUpdate(pos, state.setValue(POWERED, signal));
            }
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
            if (!level.isClientSide()) {
                level.setBlockAndUpdate(pos, state.cycle(NOTE));
                playNote(player, level, pos);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
            if (!level.isClientSide()) {
                playNote(player, level, pos);
            }
        }

        /** Runs on both sides, like vanilla's, so the client draws the note and plays the sound. */
        @Override
        protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int param) {
            NoteBlockInstrument instrument = instrument(level, pos);
            if (instrument.hasCustomSound()) {
                // Player heads with their own sound. Vanilla reads it from the head's data.
                return false;
            }
            float pitch = 1.0F;
            if (instrument.isTunable()) {
                int note = state.getValue(NOTE);
                pitch = NoteBlock.getPitchFromNote(note);
                level.addParticle(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, note / 24.0, 0.0, 0.0);
            }
            level.playSeededSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    instrument.getSoundEvent(), SoundSource.RECORDS, 3.0F, pitch, level.getRandom().nextLong());
            return true;
        }
    }

    /**
     * Sponge stairs soak up water like a sponge: up to {@value #SPONGE_LIMIT} blocks of it within
     * {@value #SPONGE_REACH} blocks, spreading through the water from the stairs. Then they turn
     * into wet sponge stairs, facing the same way.
     */
    static void soakUpWater(Level level, BlockPos origin) {
        if (level.isClientSide() || soaking) {
            return;
        }
        // Removing water tells the neighbours, the stairs included, which would start this again.
        soaking = true;
        try {
            if (removeWater(level, origin) > 0) {
                swap(level, origin, "wet_sponge");
                level.playSound(null, origin, SoundEvents.SPONGE_ABSORB, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
        } finally {
            soaking = false;
        }
    }

    private static int removeWater(Level level, BlockPos origin) {
        record Step(BlockPos pos, int distance) {
        }
        ArrayDeque<Step> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(new Step(origin, 0));
        seen.add(origin);
        int removed = 0;
        while (!queue.isEmpty() && removed < SPONGE_LIMIT) {
            Step step = queue.remove();
            for (Direction direction : Direction.values()) {
                BlockPos pos = step.pos().relative(direction);
                if (!seen.add(pos) || !level.getFluidState(pos).is(FluidTags.WATER)) {
                    continue;
                }
                BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof BucketPickup pickup) {
                    // Water itself, and anything waterlogged, which keeps its block.
                    if (pickup.pickupBlock(null, level, pos, state).isEmpty()) {
                        continue;
                    }
                } else {
                    // Kelp and seagrass, which only exist under water.
                    Block.dropResources(state, level, pos);
                    level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                }
                removed++;
                if (removed >= SPONGE_LIMIT) {
                    break;
                }
                if (step.distance() + 1 < SPONGE_REACH) {
                    queue.add(new Step(pos, step.distance() + 1));
                }
            }
        }
        return removed;
    }

    /** Wet sponge stairs dry out in the nether, as wet sponges do. */
    static void dryOut(Level level, BlockPos pos) {
        if (level.isClientSide() || level.dimension() != Level.NETHER) {
            return;
        }
        swap(level, pos, "sponge");
        level.levelEvent(2009, pos, 0);
        level.playSound(null, pos, SoundEvents.WET_SPONGE_DRIES, SoundSource.BLOCKS, 1.0F, (1.0F + level.getRandom().nextFloat() * 0.2F) * 0.7F);
    }

    /** Swaps stairs for the stairs of another base block, keeping the way they face. Never waterlogged. */
    private static void swap(Level level, BlockPos pos, String base) {
        BlockState old = level.getBlockState(pos);
        ExtraStairs.fromBase(base).ifPresent(stairs -> {
            BlockState next = stairs.get().withPropertiesOf(old);
            if (next.hasProperty(BlockStateProperties.WATERLOGGED)) {
                next = next.setValue(BlockStateProperties.WATERLOGGED, false);
            }
            level.setBlock(pos, next, Block.UPDATE_ALL);
        });
    }
}
