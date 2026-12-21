package io.github.jes5199.pistonbreaking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Bent Piston Expander lying in the world (EXPANDERS.md D22): two half rods meeting at a cube,
 * at right angles. {@code back} is the end that points at the block it was placed against, and
 * {@code front} the end that points toward where the player looked; in a chain either end can be
 * the one the chain comes in by. Sneak-right-click it with an empty hand to turn {@code front} to
 * the next way at right angles to {@code back}. Like a straight one it is an ordinary block, and
 * between a Back and a Front, lined up, becomes part of a piston ({@link Assembly}).
 */
public class LooseBentExpanderBlock extends Block {
    public static final EnumProperty<Direction> BACK = ExpanderElbowBlock.BACK;
    public static final EnumProperty<Direction> FRONT = ExpanderElbowBlock.FRONT;

    private final VoxelShape[] shapes = new VoxelShape[36];

    public LooseBentExpanderBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BACK, Direction.DOWN).setValue(FRONT, Direction.NORTH));
        // Fatter than the rods it looks like, 8 pixels across, so that it is easy to click.
        VoxelShape hub = Block.box(4, 4, 4, 12, 12, 12);
        for (Direction back : Direction.values()) {
            for (Direction front : Direction.values()) {
                shapes[back.ordinal() * 6 + front.ordinal()] = ExpanderPartBlock.or(hub, Shapes6.box(back, 8, 16, 4), Shapes6.box(front, 8, 16, 4));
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

    /** One end at the block it is placed against; the other, of the four ways at right angles to that, the nearest to where the player looks (D2's rule, ExpanderPath.bendToward). */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction back = context.getClickedFace().getOpposite();
        Player player = context.getPlayer();
        Vec3 look = player != null ? player.getLookAngle() : Vec3.ZERO;
        Direction front = ExpanderParts.direction(ExpanderPath.bendToward(ExpanderParts.dir(back), look.x, look.y, look.z));
        return state(back, front);
    }

    /** The next way after this one, in the game's order, at right angles to {@code back}. */
    public static Direction nextFront(Direction back, Direction front) {
        Direction[] all = Direction.values();
        for (int i = 1; i <= all.length; i++) {
            Direction d = all[(front.ordinal() + i) % all.length];
            if (d.getAxis() != back.getAxis()) {
                return d;
            }
        }
        return front;
    }

    /** Sneaking with an empty hand turns the front end on to the next way at right angles (the game asks the block only when the hand is empty). */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.setBlock(pos, state.setValue(FRONT, nextFront(state.getValue(BACK), state.getValue(FRONT))), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.3F, 1.8F);
            // Turned to line up, it may now complete a chain.
            level.scheduleTick(pos, this, 1);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes[state.getValue(BACK).ordinal() * 6 + state.getValue(FRONT).ordinal()];
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state(rotation.rotate(state.getValue(BACK)), rotation.rotate(state.getValue(FRONT)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state(mirror.mirror(state.getValue(BACK)), mirror.mirror(state.getValue(FRONT)));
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
