package io.github.jes5199.themock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * What fills a lit frame. Standing in it takes you to the Mock, or from the Mock back to where
 * portals to it can be made. It works the way a Nether portal does: the same wait for players,
 * the same pause before it will take you again.
 */
public class MockPortalBlock extends Block implements Portal {
    /** The way the portal runs: X or Z for one that stands up, Y for one that lies flat. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    /** Only for a portal lying flat: whether the long side of its opening runs east to west. It changes nothing but the look. */
    public static final BooleanProperty TURNED = BooleanProperty.create("turned");
    private static final VoxelShape FLAT = Block.box(0.0, 6.0, 0.0, 16.0, 10.0, 16.0);
    /** Which piece of the surface's one big pattern this block shows. It changes nothing but the look. */
    public static final IntegerProperty COLUMN = IntegerProperty.create("column", 0, MockPortalRules.PATTERN_ACROSS - 1);
    public static final IntegerProperty ROW = IntegerProperty.create("row", 0, MockPortalRules.PATTERN_DOWN - 1);
    private static final VoxelShape ALONG_X = Block.box(0.0, 0.0, 6.0, 16.0, 16.0, 10.0);
    private static final VoxelShape ALONG_Z = Block.box(6.0, 0.0, 0.0, 10.0, 16.0, 16.0);
    /** How long a player must stand in the portal, in ticks. Four seconds, as in a Nether portal. */
    public static final int PLAYER_WAIT = 80;

    public MockPortalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(COLUMN, 0).setValue(ROW, 0).setValue(TURNED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, COLUMN, ROW, TURNED);
    }

    /**
     * The portal block for this place. Its piece of the pattern comes from where it is in the
     * world, so that neighbours always show neighbouring pieces, whatever frame they are in.
     */
    public BlockState at(BlockPos pos, Direction.Axis axis, boolean turned) {
        if (axis == Direction.Axis.Y) {
            int shortSide = turned ? pos.getZ() : pos.getX();
            int longSide = turned ? pos.getX() : pos.getZ();
            return defaultBlockState().setValue(AXIS, axis).setValue(TURNED, turned)
                    .setValue(COLUMN, MockPortalRules.patternColumn(shortSide)).setValue(ROW, MockPortalRules.patternRowFlat(longSide));
        }
        int along = axis == Direction.Axis.X ? pos.getX() : pos.getZ();
        return defaultBlockState().setValue(AXIS, axis)
                .setValue(COLUMN, MockPortalRules.patternColumn(along)).setValue(ROW, MockPortalRules.patternRow(pos.getY()));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        switch (state.getValue(AXIS)) {
            case X:
                return ALONG_X;
            case Z:
                return ALONG_Z;
            default:
                return FLAT;
        }
    }

    /** The portal goes out when what is next to it, in its own flat plane, is no longer portal or frame. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
            BlockPos besidePos, BlockState beside, RandomSource random) {
        Direction.Axis axis = state.getValue(AXIS);
        boolean inPlane = axis == Direction.Axis.Y ? side.getAxis() != Direction.Axis.Y : side.getAxis() == Direction.Axis.Y || side.getAxis() == axis;
        if (inPlane && !beside.is(this) && !beside.is(Blocks.OBSIDIAN) && !beside.is(Blocks.CRYING_OBSIDIAN)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, side, besidePos, beside, random);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean flag) {
        if (entity.canUsePortal(false)) {
            entity.setAsInsidePortal(this, pos);
        }
    }

    @Override
    public int getPortalTransitionTime(ServerLevel level, Entity entity) {
        return entity instanceof Player player && !player.isCreative() ? PLAYER_WAIT : 0;
    }

    @Override
    public Portal.Transition getLocalTransition() {
        return Portal.Transition.CONFUSION;
    }

    @Override
    public TeleportTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        String otherSide = MockPortalRules.otherSide(MockPortals.dimension(level));
        if (otherSide == null) {
            return null;
        }
        ServerLevel there = level.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(otherSide)));
        if (there == null) {
            return null;
        }
        BlockPos arrival = MockPortals.arrival(there, pos, level.getBlockState(pos).getOptionalValue(AXIS).orElse(Direction.Axis.X));
        return new TeleportTransition(there, Vec3.atBottomCenterOf(arrival), Vec3.ZERO, entity.getYRot(), entity.getXRot(),
                TeleportTransition.PLAY_PORTAL_SOUND.then(TeleportTransition.PLACE_PORTAL_TICKET));
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return ItemStack.EMPTY;
    }
}
