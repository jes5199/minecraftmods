package io.github.jes5199.pistonbreaking;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A piston with expanders installed (EXPANDERS.md). Folded it is one block that looks like the
 * game's piston with a small mark, holding its parts in a {@link TelescopingPistonBlockEntity},
 * which also moves it. While any of it is out it looks like the game's pushed-out piston base.
 * Having a block entity, it can't be pushed by other pistons, folded or not (D19).
 */
public class TelescopingPistonBlock extends DirectionalBlock implements EntityBlock {
    /** Whether any of the shaft is out. The block entity keeps how much. */
    public static final BooleanProperty EXTENDED = PistonBaseBlock.EXTENDED;

    private final boolean sticky;
    /** Pushed out: the game's pushed-out piston base, and the start of the shaft in its open face. */
    private final java.util.Map<Direction, VoxelShape> extendedShapes = new java.util.EnumMap<>(Direction.class);

    public TelescopingPistonBlock(boolean sticky, Properties properties) {
        super(properties);
        this.sticky = sticky;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(EXTENDED, false));
        for (Direction facing : Direction.values()) {
            extendedShapes.put(facing, Shapes.or(Shapes6.box(facing, 0, 12, 0), Shapes6.box(facing, 12, 16, 6)));
        }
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
        builder.add(FACING, EXTENDED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(EXTENDED) ? extendedShapes.get(state.getValue(FACING)) : Shapes.block();
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return state.getValue(EXTENDED);
    }

    /** The movement runs on the server only. Players see it through the block changes it makes. */
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != PistonBreaking.TELESCOPING_PISTON_ENTITY.get()) {
            return null;
        }
        return (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof TelescopingPistonBlockEntity piston) {
                piston.serverTick(tickLevel);
            }
        };
    }

    /** Faces the player who places it, as the game's piston does. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite()).setValue(EXTENDED, false);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.getValue(EXTENDED) ? state : state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TelescopingPistonBlockEntity(pos, state);
    }

    /**
     * D8: broken by hand or by an explosion, folded or out, it falls apart: a Piston Back, the
     * Front it was built with, and every expander it holds, all at the base. This is the one
     * place its drops come from; it has no loot table. An explosion takes nothing (no decay), and
     * silk touch makes no difference. The shaft it had out goes with no drops of its own.
     */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        BlockEntity entity = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        return fallApart(sticky, entity instanceof TelescopingPistonBlockEntity piston ? piston.parts() : List.of());
    }

    /** D8: the pieces a telescoping piston with these parts falls apart into. */
    public static List<ItemStack> fallApart(boolean sticky, List<ExpanderPath.Part> parts) {
        List<ItemStack> drops = new ArrayList<>();
        drops.add(new ItemStack(PistonBreaking.PISTON_BACK_ITEM.get()));
        drops.add(new ItemStack((sticky ? PistonBreaking.STICKY_PISTON_FRONT_ITEM : PistonBreaking.PISTON_FRONT_ITEM).get()));
        int straight = 0;
        for (ExpanderPath.Part part : parts) {
            straight += part.type() == ExpanderPath.PartType.STRAIGHT ? 1 : 0;
        }
        addStacks(drops, PistonBreaking.PISTON_EXPANDER.get(), straight);
        addStacks(drops, PistonBreaking.BENT_PISTON_EXPANDER.get(), parts.size() - straight);
        return drops;
    }

    private static void addStacks(List<ItemStack> drops, Item item, int count) {
        while (count > 0) {
            ItemStack stack = new ItemStack(item);
            int n = Math.min(count, stack.getMaxStackSize());
            stack.setCount(n);
            drops.add(stack);
            count -= n;
        }
    }

    /** Creative pick-block: the one Telescoping Piston item, holding this piston's parts (D8, D9), as a 0.3.0 piston broke into. */
    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        ItemStack stack = super.getCloneItemStack(level, pos, state, includeData);
        if (level.getBlockEntity(pos) instanceof TelescopingPistonBlockEntity piston && !piston.parts().isEmpty()) {
            stack.set(PistonBreaking.EXPANDERS.get(), new ExpanderParts(piston.facing(), piston.parts()));
        }
        return stack;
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
