package io.github.jes5199.pistonbreaking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.PistonType;

/**
 * Splits an open piston that another piston pushes or pulls from the side. jes (tg 23214): "we
 * want an open piston that gets pushed from the side by another piston to snap the open piston
 * into the two parts and move the half". The game asks first whether a block can be moved, and
 * only then moves it. So: when it asks about either half of an open piston, side-on, the answer
 * is what that half would say on its own; when it moves, the piston is split just before.
 */
public final class PistonSplit {
    /** Places a block without telling its neighbours, so that neither half breaks the other. */
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private PistonSplit() {
    }

    /**
     * The half this block would be if a push or pull going this way split its piston, or null if
     * it wouldn't: it isn't part of a whole open piston, or the push comes end-on.
     */
    public static BlockState halfFor(BlockState state, BlockGetter level, BlockPos pos, Direction push) {
        if (isOpenBase(state)) {
            Direction facing = state.getValue(PistonBaseBlock.FACING);
            if (fromTheSide(facing, push) && fits(state, level.getBlockState(pos.relative(facing)))) {
                return PistonBreaking.PISTON_BACK.get().defaultBlockState().setValue(PistonHalf.FACING, facing);
            }
        } else if (state.is(Blocks.PISTON_HEAD)) {
            Direction facing = state.getValue(PistonHeadBlock.FACING);
            if (fromTheSide(facing, push) && fits(level.getBlockState(pos.relative(facing.getOpposite())), state)) {
                PistonHalf front = (state.getValue(PistonHeadBlock.TYPE) == PistonType.STICKY ? PistonBreaking.STICKY_PISTON_FRONT : PistonBreaking.PISTON_FRONT).get();
                return front.defaultBlockState().setValue(PistonHalf.FACING, facing);
            }
        }
        return null;
    }

    /** If a push or pull going this way splits the piston this block is part of, splits it. */
    public static void split(Level level, BlockPos pos, Direction push) {
        BlockState state = level.getBlockState(pos);
        if (halfFor(state, level, pos, push) == null) {
            return;
        }
        BlockPos basePos;
        BlockState base;
        if (isOpenBase(state)) {
            basePos = pos;
            base = state;
        } else {
            basePos = pos.relative(state.getValue(PistonHeadBlock.FACING).getOpposite());
            base = level.getBlockState(basePos);
        }
        Direction facing = base.getValue(PistonBaseBlock.FACING);
        BlockPos headPos = basePos.relative(facing);
        BlockState head = level.getBlockState(headPos);
        BlockState back = halfFor(base, level, basePos, push);
        BlockState front = halfFor(head, level, headPos, push);
        // The base goes first. Then the head no longer has a base to take with it when it goes.
        level.setBlock(basePos, back, QUIETLY);
        level.setBlock(headPos, front, QUIETLY);
    }

    private static boolean isOpenBase(BlockState state) {
        return (state.is(Blocks.PISTON) || state.is(Blocks.STICKY_PISTON)) && state.getValue(PistonBaseBlock.EXTENDED);
    }

    /** Whether this base and this head are one whole open piston. A piston moving in or out has no head yet, so it never fits. */
    private static boolean fits(BlockState base, BlockState head) {
        if (!isOpenBase(base) || !head.is(Blocks.PISTON_HEAD)) {
            return false;
        }
        boolean sticky = base.is(Blocks.STICKY_PISTON);
        return head.getValue(PistonHeadBlock.FACING) == base.getValue(PistonBaseBlock.FACING)
                && (head.getValue(PistonHeadBlock.TYPE) == PistonType.STICKY) == sticky;
    }

    private static boolean fromTheSide(Direction facing, Direction push) {
        return SplitRule.fromTheSide(step(facing), step(push));
    }

    private static int[] step(Direction direction) {
        return new int[] {direction.getStepX(), direction.getStepY(), direction.getStepZ()};
    }
}
