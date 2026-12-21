package io.github.jes5199.pistonbreaking;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Piston Expander lying in the world (EXPANDERS.md D22): a length of shaft along one axis,
 * placed like a log, along the axis of the face it is put against. It is an ordinary block that
 * pistons push and pull, and drops its item. Between a Piston Back and a Piston Front, lined up,
 * it becomes part of a telescoping piston ({@link Assembly}).
 */
public class LooseExpanderBlock extends Block {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;

    private final Map<Direction.Axis, VoxelShape> shapes = new EnumMap<>(Direction.Axis.class);

    public LooseExpanderBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Y));
        for (Direction.Axis axis : Direction.Axis.values()) {
            // Fatter than the rod it looks like, 8 pixels across, so that it is easy to click.
            shapes.put(axis, Shapes6.box(positive(axis), 0, 16, 4));
        }
    }

    static Direction positive(Direction.Axis axis) {
        return switch (axis) {
            case X -> Direction.EAST;
            case Y -> Direction.UP;
            case Z -> Direction.SOUTH;
        };
    }

    public BlockState state(Direction.Axis axis) {
        return defaultBlockState().setValue(AXIS, axis);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    /** Like a log: along the axis of the face it is placed against. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return state(context.getClickedFace().getAxis());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state.getValue(AXIS));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        Direction.Axis axis = state.getValue(AXIS);
        if (axis == Direction.Axis.Y || rotation == Rotation.NONE || rotation == Rotation.CLOCKWISE_180) {
            return state;
        }
        return state.setValue(AXIS, axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
    }

    /** D25: placed, set, pushed or pulled here, it looks for a whole chain on the next tick, as a piston half does. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean movedByPiston) {
        if (!level.isClientSide() && !old.is(this)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Assembly.assemble(level, pos);
    }
}
