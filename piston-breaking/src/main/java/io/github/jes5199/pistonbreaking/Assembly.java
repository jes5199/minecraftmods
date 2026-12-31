package io.github.jes5199.pistonbreaking;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Piston Back, loose expanders and a Piston Front, lined up, become a telescoping piston,
 * pushed out, just where they were built (EXPANDERS.md D23 to D26). The rule is
 * {@link ChainRule}'s; this reads the world for it and makes the piston.
 */
public final class Assembly {
    /** How near a player must be to be told that a chain is too long. */
    private static final double TELL_WITHIN = 16.0;

    private Assembly() {
    }

    /** What this block is to a chain. */
    static ChainRule.Cell cell(BlockState state) {
        if (state.getBlock() instanceof PistonHalf half) {
            ExpanderPath.Dir facing = ExpanderParts.dir(state.getValue(PistonHalf.FACING));
            return half.kind() == PistonHalf.Kind.BACK ? new ChainRule.Back(facing) : new ChainRule.Front(facing, half.kind() == PistonHalf.Kind.STICKY_FRONT);
        }
        if (state.getBlock() instanceof LooseExpanderBlock) {
            return new ChainRule.Straight(ExpanderParts.dir(LooseExpanderBlock.positive(state.getValue(LooseExpanderBlock.AXIS))));
        }
        if (state.getBlock() instanceof LooseBentExpanderBlock) {
            return new ChainRule.Bent(ExpanderParts.dir(state.getValue(LooseBentExpanderBlock.BACK)), ExpanderParts.dir(state.getValue(LooseBentExpanderBlock.FRONT)));
        }
        return ChainRule.OTHER;
    }

    /** The world as the chain rule sees it, from {@code origin}. A place that isn't loaded is nothing: a chain doesn't run into it. */
    static Function<ExpanderPath.Vec, ChainRule.Cell> lookup(Level level, BlockPos origin) {
        return v -> {
            BlockPos pos = at(origin, v);
            return level.isLoaded(pos) ? cell(level.getBlockState(pos)) : ChainRule.OTHER;
        };
    }

    static BlockPos at(BlockPos origin, ExpanderPath.Vec v) {
        return origin.offset(v.x(), v.y(), v.z());
    }

    /**
     * D25. A Back, a Front or a loose expander has just come into place at {@code pos}, by
     * whatever means: if it completes a chain, the chain becomes a piston. With no expanders that
     * is the game's own piston, as before (D24). Returns whether it made one.
     */
    public static boolean assemble(Level level, BlockPos pos) {
        if (level.isClientSide()) {
            return false;
        }
        for (ExpanderPath.Vec back : ChainRule.backsFor(lookup(level, pos))) {
            BlockPos backPos = at(pos, back);
            ChainRule.Result result = ChainRule.walk(lookup(level, backPos), Expanders.maxExpanders());
            if (result.ok()) {
                ChainRule.Chain chain = result.chain();
                if (chain.parts().isEmpty()) {
                    return PistonHalf.snapPair(level, backPos, at(backPos, chain.front()));
                }
                return build(level, backPos, chain);
            }
            ChainRule.TooLongMessage tooLong = ChainRule.tooLongMessage(result, Expanders.maxExpanders());
            if (tooLong != null) {
                tellNearby(level, backPos, Component.translatable(tooLong.key(), tooLong.expanders(), tooLong.max()));
            }
        }
        return false;
    }

    /**
     * D26. The Back becomes the base, holding the chain's parts, all the way out; each expander
     * becomes the shaft or elbow the piston would have put there, and the Front its head. Nothing
     * is dropped: every block is replaced in place, quietly, and only then are the neighbours
     * told. From the next tick it follows its power, as any telescoping piston does: with none,
     * it folds in.
     */
    static boolean build(Level level, BlockPos backPos, ChainRule.Chain chain) {
        Direction facing = ExpanderParts.direction(chain.facing());
        BlockState base = TelescopingPistonBlock.telescopingFor(chain.sticky()).defaultBlockState()
                .setValue(TelescopingPistonBlock.FACING, facing).setValue(TelescopingPistonBlock.EXTENDED, true);
        level.setBlock(backPos, base, Block.UPDATE_CLIENTS);
        if (!(level.getBlockEntity(backPos) instanceof TelescopingPistonBlockEntity piston)) {
            PistonBreaking.LOGGER.error("A telescoping piston assembled at {} has no block entity", backPos);
            return false;
        }
        piston.assembled(chain.parts());
        List<ExpanderPath.Node> path = piston.path();
        List<BlockPos> changed = new ArrayList<>();
        changed.add(backPos);
        for (int k = 1; k <= piston.fullyOut(); k++) {
            BlockPos pos = piston.at(path, k);
            level.setBlock(pos, piston.expectedState(path, k), Block.UPDATE_CLIENTS);
            changed.add(pos);
        }
        for (BlockPos pos : changed) {
            level.updateNeighborsAt(pos, level.getBlockState(pos).getBlock());
        }
        return true;
    }

    private static void tellNearby(Level level, BlockPos pos, Component what) {
        for (Player player : level.players()) {
            if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= TELL_WITHIN * TELL_WITHIN) {
                Expanders.tell(level, player, what);
            }
        }
    }
}
