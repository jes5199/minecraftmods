package io.github.jes5199.pistonbreaking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * A piston with expanders installed (EXPANDERS.md). In this first milestone it is always folded:
 * one block that looks like the game's piston with a small mark, holding its parts in a
 * {@link TelescopingPistonBlockEntity}. Power does nothing yet; the movement is milestone 2.
 */
public class TelescopingPistonBlock extends DirectionalBlock implements EntityBlock {
    private final boolean sticky;

    public TelescopingPistonBlock(boolean sticky, Properties properties) {
        super(properties);
        this.sticky = sticky;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public boolean sticky() {
        return sticky;
    }

    /** The game's piston this becomes when its last expander is taken off (D3). */
    public Block plain() {
        return sticky ? Blocks.STICKY_PISTON : Blocks.PISTON;
    }

    public static TelescopingPistonBlock telescopingFor(boolean sticky) {
        return (sticky ? PistonBreaking.STICKY_TELESCOPING_PISTON : PistonBreaking.TELESCOPING_PISTON).get();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** Faces the player who places it, as the game's piston does. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TelescopingPistonBlockEntity(pos, state);
    }

    /** An item with no expanders on it (from a command, say) places a plain piston, not an empty telescoping one. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof TelescopingPistonBlockEntity piston && piston.parts().isEmpty()) {
            level.setBlock(pos, plain().defaultBlockState().setValue(PistonBaseBlock.FACING, state.getValue(FACING)), Block.UPDATE_ALL);
        }
    }
}
