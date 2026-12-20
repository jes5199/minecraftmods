package io.github.jes5199.pistonbreaking;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Where the shaft turns: two half rods meeting at a hub (EXPANDERS.md D16). {@code back} is the
 * side the shaft comes in by from the base, {@code front} the side it goes on by toward the head.
 */
public class ExpanderElbowBlock extends ExpanderPartBlock {
    public static final EnumProperty<Direction> BACK = TelescopingHeadBlock.BACK;
    public static final EnumProperty<Direction> FRONT = EnumProperty.create("front", Direction.class);

    private final VoxelShape[] shapes = new VoxelShape[36];

    public ExpanderElbowBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BACK, Direction.DOWN).setValue(FRONT, Direction.NORTH));
        for (Direction back : Direction.values()) {
            for (Direction front : Direction.values()) {
                shapes[back.ordinal() * 6 + front.ordinal()] = or(HUB, rodHalf(back), rodHalf(front));
            }
        }
    }

    public BlockState state(Direction back, Direction front) {
        return defaultBlockState().setValue(BACK, back).setValue(FRONT, front);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BACK, FRONT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes[state.getValue(BACK).ordinal() * 6 + state.getValue(FRONT).ordinal()];
    }

    @Override
    List<Direction> towardBase(BlockState state) {
        return List.of(state.getValue(BACK));
    }

    /** Coming back from the head, the walk enters by the front and leaves by the back. */
    @Override
    Direction passThrough(BlockState state, Direction going) {
        return state.getValue(FRONT) == going.getOpposite() ? state.getValue(BACK) : null;
    }
}
