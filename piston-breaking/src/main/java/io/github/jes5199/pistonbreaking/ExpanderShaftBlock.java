package io.github.jes5199.pistonbreaking;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One block of straight shaft: a rod 4 pixels thick along its axis (EXPANDERS.md D16). */
public class ExpanderShaftBlock extends ExpanderPartBlock {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;

    private final Map<Direction.Axis, VoxelShape> shapes = new EnumMap<>(Direction.Axis.class);

    public ExpanderShaftBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Y));
        for (Direction.Axis axis : Direction.Axis.values()) {
            shapes.put(axis, Shapes6.box(positive(axis), 0, 16, 6));
        }
    }

    public BlockState state(Direction.Axis axis) {
        return defaultBlockState().setValue(AXIS, axis);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state.getValue(AXIS));
    }

    @Override
    List<Direction> towardBase(BlockState state) {
        Direction.Axis axis = state.getValue(AXIS);
        return List.of(positive(axis), positive(axis).getOpposite());
    }

    private static Direction positive(Direction.Axis axis) {
        return switch (axis) {
            case X -> Direction.EAST;
            case Y -> Direction.UP;
            case Z -> Direction.SOUTH;
        };
    }

    @Override
    Direction passThrough(BlockState state, Direction going) {
        return going.getAxis() == state.getValue(AXIS) ? going : null;
    }
}
