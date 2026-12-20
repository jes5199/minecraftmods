package io.github.jes5199.pistonbreaking;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.PistonType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Half of a piston: a back, a front or a sticky front. It is placed the way a piston is, facing
 * away from whoever places it. On its own it is an ordinary block: a back does nothing when
 * powered, and a front is pushed and pulled like any block. When a front sits on a back's open
 * face, pointing the same way, the two become a real piston from the game, pushed out, and from
 * then on the game's own piston rules apply.
 */
public class PistonHalf extends DirectionalBlock {
    public enum Kind {
        BACK,
        FRONT,
        STICKY_FRONT
    }

    private final Kind kind;
    private final Map<Direction, VoxelShape> shapes;

    public PistonHalf(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        this.shapes = kind == Kind.BACK ? Shapes6.back() : Shapes6.front();
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    public Kind kind() {
        return kind;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state.getValue(FACING));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    /**
     * Placed by a player, set by a command, or pushed here by a piston: look for the other half
     * on the next tick, once whatever placed this block has finished.
     */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean movedByPiston) {
        if (!level.isClientSide() && !old.is(this)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        snap(level, pos);
    }

    /** If the half at this place has its other half, makes the two a real piston. Returns whether it did. */
    public static boolean snap(Level level, BlockPos pos) {
        BlockState here = level.getBlockState(pos);
        if (!(here.getBlock() instanceof PistonHalf half)) {
            return false;
        }
        Direction facing = here.getValue(FACING);
        BlockPos backPos = half.kind == Kind.BACK ? pos : pos.relative(facing.getOpposite());
        BlockPos frontPos = backPos.relative(facing);
        BlockState back = level.getBlockState(backPos);
        BlockState front = level.getBlockState(frontPos);
        if (!(back.getBlock() instanceof PistonHalf backHalf) || backHalf.kind != Kind.BACK
                || !(front.getBlock() instanceof PistonHalf frontHalf) || frontHalf.kind == Kind.BACK) {
            return false;
        }
        if (!SnapRule.fits(xyz(backPos), step(back.getValue(FACING)), xyz(frontPos), step(front.getValue(FACING)))) {
            return false;
        }
        boolean sticky = frontHalf.kind == Kind.STICKY_FRONT;
        BlockState head = Blocks.PISTON_HEAD.defaultBlockState()
                .setValue(PistonHeadBlock.FACING, facing).setValue(PistonHeadBlock.TYPE, sticky ? PistonType.STICKY : PistonType.DEFAULT);
        BlockState base = (sticky ? Blocks.STICKY_PISTON : Blocks.PISTON).defaultBlockState()
                .setValue(PistonBaseBlock.FACING, facing).setValue(PistonBaseBlock.EXTENDED, true);
        // The head goes in first, quietly, so that the base finds it there. Then the base: the
        // game checks a newly placed piston for power, and one that is pushed out with no power
        // pulls back in by itself, as any piston does.
        level.setBlock(frontPos, head, Block.UPDATE_CLIENTS);
        level.setBlock(backPos, base, Block.UPDATE_ALL);
        level.updateNeighborsAt(frontPos, Blocks.PISTON_HEAD);
        return true;
    }

    private static int[] xyz(BlockPos pos) {
        return new int[] {pos.getX(), pos.getY(), pos.getZ()};
    }

    private static int[] step(Direction facing) {
        return new int[] {facing.getStepX(), facing.getStepY(), facing.getStepZ()};
    }
}
