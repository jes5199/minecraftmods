package io.github.jes5199.pistonbreaking;

import java.util.List;
import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A block of an unfolded telescoping piston: its head, a length of shaft, or an elbow
 * (EXPANDERS.md D8, D15, D16). It drops nothing, can't be moved by pistons, and is never in a
 * player's hands. It belongs to the piston its shaft leads back to (see {@link Telescope#owner}).
 * One that leads back to no piston, or to one that doesn't hold it, takes itself away.
 */
public abstract class ExpanderPartBlock extends Block {
    /** How long after a change nearby a part checks that it still belongs to a piston. */
    static final int CHECK_DELAY = 2;
    /** How long it waits to look again when it can't tell yet (the way back is moving, or not loaded). */
    static final int CHECK_AGAIN = 10;

    protected ExpanderPartBlock(Properties properties) {
        super(properties);
    }

    /** The ways to start walking from this block back toward the base. A shaft could go either way along its axis. */
    abstract List<Direction> towardBase(BlockState state);

    /**
     * Walking toward the base, the walk came into this block going {@code going}. The way it
     * leaves, or null if the shaft doesn't come through here like that.
     */
    abstract Direction passThrough(BlockState state, Direction going);

    // Shapes (D16), measured as Shapes6 measures them: 16 is the face a rod points at.

    static VoxelShape rodHalf(Direction toward) {
        return Shapes6.box(toward, 8, 16, 6);
    }

    static final VoxelShape HUB = Block.box(5, 5, 5, 11, 11, 11);

    // The ownership check (D8: no orphans).

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide()) {
            level.scheduleTick(pos, this, CHECK_DELAY);
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
        if (!level.isClientSide()) {
            level.scheduleTick(pos, this, CHECK_DELAY);
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour,
            BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        ticks.scheduleTick(pos, this, CHECK_DELAY);
        return state;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        check(level, pos);
    }

    /** A last resort for a part nothing told: /setblock in strict mode tells no neighbours. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        check(level, pos);
    }

    private void check(ServerLevel level, BlockPos pos) {
        Telescope.Owner owner = Telescope.owner(level, pos);
        if (owner.kind() == Telescope.OwnerKind.ORPHAN) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        } else if (owner.kind() == Telescope.OwnerKind.PENDING) {
            level.scheduleTick(pos, this, CHECK_AGAIN);
        }
    }

    // Breaking (D8): a part broken by a player breaks its piston, which falls apart at its base into a back, a front and its expanders.

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()) {
            BlockPos base = Telescope.owner(level, pos).base();
            if (base != null) {
                level.destroyBlock(base, !player.isCreative(), player);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> onHit) {
        BlockPos base = Telescope.owner(level, pos).base();
        super.onExplosionHit(state, level, pos, explosion, onHit);
        if (base != null && !level.getBlockState(pos).is(this) && level.getBlockState(base).getBlock() instanceof TelescopingPistonBlock) {
            level.destroyBlock(base, true);
        }
    }

    static VoxelShape or(VoxelShape... shapes) {
        VoxelShape all = Shapes.empty();
        for (VoxelShape shape : shapes) {
            all = Shapes.or(all, shape);
        }
        return all;
    }
}
