package io.github.jes5199.pistonbreaking;

import java.util.List;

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

/**
 * The head of an unfolded telescoping piston: a plate facing the way it pushes, on a rod that
 * leads back to the shaft. Where the head stops on an elbow, the way it pushes is the elbow's new
 * way and the rod comes from the old way, so the head is bent there too (EXPANDERS.md D16).
 */
public class TelescopingHeadBlock extends ExpanderPartBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    /** The side the rod leaves by, toward the base. Opposite FACING except where the head sits on an elbow. */
    public static final EnumProperty<Direction> BACK = EnumProperty.create("back", Direction.class);

    private final boolean sticky;
    private final VoxelShape[] shapes = new VoxelShape[36];

    public TelescopingHeadBlock(boolean sticky, Properties properties) {
        super(properties);
        this.sticky = sticky;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(BACK, Direction.DOWN));
        for (Direction facing : Direction.values()) {
            for (Direction back : Direction.values()) {
                VoxelShape plate = or(Shapes6.box(facing, 12, 16, 0), Shapes6.box(facing, 8, 12, 6), rodHalf(back));
                shapes[facing.ordinal() * 6 + back.ordinal()] = back == facing.getOpposite() ? plate : or(plate, HUB);
            }
        }
    }

    public boolean sticky() {
        return sticky;
    }

    public static TelescopingHeadBlock headFor(boolean sticky) {
        return (sticky ? PistonBreaking.STICKY_TELESCOPING_HEAD : PistonBreaking.TELESCOPING_HEAD).get();
    }

    public BlockState state(Direction facing, Direction back) {
        return defaultBlockState().setValue(FACING, facing).setValue(BACK, back);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BACK);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes[state.getValue(FACING).ordinal() * 6 + state.getValue(BACK).ordinal()];
    }

    @Override
    List<Direction> towardBase(BlockState state) {
        return List.of(state.getValue(BACK));
    }

    /** A head is always the end of a shaft, so a walk never passes through one. */
    @Override
    Direction passThrough(BlockState state, Direction going) {
        return null;
    }
}
