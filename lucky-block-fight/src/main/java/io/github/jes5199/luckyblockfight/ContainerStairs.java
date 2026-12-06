package io.github.jes5199.luckyblockfight;

import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BlastFurnaceMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.inventory.SmokerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Stairs that hold items: furnaces, barrels, shulker boxes, dispensers and droppers.
 *
 * <p>Vanilla's own block entity types only accept vanilla's blocks, so the stairs have types of
 * their own. Furnace and dispenser stairs still run vanilla's furnace and dispenser code, which
 * takes whichever type it is handed. Storage is a plain 27 slot box.
 */
public final class ContainerStairs {
    public static final DeferredRegister<BlockEntityType<?>> TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, LuckyBlockFight.MODID);

    public static final Supplier<BlockEntityType<FurnaceBlockEntity>> FURNACE = TYPES.register("stair_furnace",
            () -> new BlockEntityType<>(FurnaceBlockEntity::new, stairsWith(StairFunctions.Function.FURNACE)));
    public static final Supplier<BlockEntityType<DispenserStairBlockEntity>> DISPENSER = TYPES.register("stair_dispenser",
            () -> new BlockEntityType<>(DispenserStairBlockEntity::new,
                    stairsWith(StairFunctions.Function.DISPENSER, StairFunctions.Function.DROPPER)));
    public static final Supplier<BlockEntityType<StorageBlockEntity>> STORAGE = TYPES.register("stair_storage",
            () -> new BlockEntityType<>(StorageBlockEntity::new, stairsWith(StairFunctions.Function.STORAGE)));

    private static final BooleanProperty TRIGGERED = BlockStateProperties.TRIGGERED;
    private static final int STORAGE_SLOTS = 27;

    private ContainerStairs() {
    }

    private static Set<Block> stairsWith(StairFunctions.Function... functions) {
        Set<StairFunctions.Function> wanted = Set.of(functions);
        return ExtraStairs.BLOCKS.stream().map(block -> (Block) block.get())
                .filter(block -> wanted.contains(((ExtraStairs.ExtraStairBlock) block).function()))
                .collect(Collectors.toSet());
    }

    private static Block baseOf(BlockState state) {
        return state.getBlock() instanceof ExtraStairs.ExtraStairBlock stairs ? stairs.base() : Blocks.AIR;
    }

    private static InteractionResult open(Level level, BlockPos pos, Player player) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof BaseContainerBlockEntity container) {
            player.openMenu(container);
        }
        return InteractionResult.SUCCESS;
    }

    private static int comparatorSignal(Level level, BlockPos pos) {
        return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
    }

    /** Furnaces, smokers and blast furnaces. Lit while burning, like the blocks they're made from. */
    public static class FurnaceStairs extends FunctionalStairs.LitStairs implements EntityBlock {
        public FurnaceStairs(BlockState baseState, StairFunctions.Function function, BlockBehaviour.Properties properties) {
            super(baseState, function, properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new FurnaceBlockEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            if (!(level instanceof ServerLevel) || type != FURNACE.get()) {
                return null;
            }
            return (tickLevel, pos, tickState, furnace) ->
                    AbstractFurnaceBlockEntity.serverTick((ServerLevel) tickLevel, pos, tickState, (AbstractFurnaceBlockEntity) furnace);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
            return open(level, pos, player);
        }

        @Override
        protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
            Containers.updateNeighboursAfterDestroy(state, level, pos);
        }

        @Override
        protected boolean hasAnalogOutputSignal(BlockState state) {
            return true;
        }

        @Override
        protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
            return comparatorSignal(level, pos);
        }
    }

    /** Vanilla's furnace, cooking whatever the stairs' base block cooks. */
    public static class FurnaceBlockEntity extends AbstractFurnaceBlockEntity {
        public FurnaceBlockEntity(BlockPos pos, BlockState state) {
            super(FURNACE.get(), pos, state, recipes(baseOf(state)));
        }

        private static RecipeType<? extends AbstractCookingRecipe> recipes(Block base) {
            if (base == Blocks.SMOKER) {
                return RecipeType.SMOKING;
            }
            return base == Blocks.BLAST_FURNACE ? RecipeType.BLASTING : RecipeType.SMELTING;
        }

        /**
         * Smokers and blast furnaces cook twice as fast and burn fuel twice as fast. Vanilla works
         * that out from the fuel and the block it's burning in, and it only knows its own blocks.
         */
        private boolean fast() {
            Block base = baseOf(getBlockState());
            return base == Blocks.SMOKER || base == Blocks.BLAST_FURNACE;
        }

        @Override
        protected float getSpeedMultiplier(ServerLevel level, ItemStack fuel) {
            return super.getSpeedMultiplier(level, fuel) * (fast() ? 2.0F : 1.0F);
        }

        @Override
        protected int getBurnDuration(ServerLevel level, ItemStack fuel) {
            return super.getBurnDuration(level, fuel) / (fast() ? 2 : 1);
        }

        @Override
        protected Component getDefaultName() {
            return getBlockState().getBlock().getName();
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
            Block base = baseOf(getBlockState());
            if (base == Blocks.SMOKER) {
                return new SmokerMenu(id, inventory, this, this.dataAccess);
            }
            return base == Blocks.BLAST_FURNACE
                    ? new BlastFurnaceMenu(id, inventory, this, this.dataAccess)
                    : new FurnaceMenu(id, inventory, this, this.dataAccess);
        }
    }

    /**
     * Dispensers and droppers. They fire out of the low side of the stairs, the side you walk up
     * from, when redstone power arrives.
     */
    public static class DispenserStairs extends ExtraStairs.ExtraStairBlock implements EntityBlock {
        public DispenserStairs(BlockState baseState, StairFunctions.Function function, BlockBehaviour.Properties properties) {
            super(baseState, function, properties);
            registerDefaultState(defaultBlockState().setValue(TRIGGERED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(TRIGGERED);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new DispenserStairBlockEntity(pos, state);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
            return open(level, pos, player);
        }

        @Override
        protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
            super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
            // The block above counts too, as it does for vanilla's dispenser.
            boolean signal = level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.above());
            boolean triggered = state.getValue(TRIGGERED);
            if (signal && !triggered) {
                level.scheduleTick(pos, this, 4);
                level.setBlock(pos, state.setValue(TRIGGERED, true), Block.UPDATE_CLIENTS);
            } else if (!signal && triggered) {
                level.setBlock(pos, state.setValue(TRIGGERED, false), Block.UPDATE_CLIENTS);
            }
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!(level.getBlockEntity(pos) instanceof DispenserStairBlockEntity dispenser)) {
                return;
            }
            int slot = dispenser.getRandomSlot(level.getRandom());
            if (slot < 0) {
                // The click of an empty dispenser.
                level.levelEvent(1001, pos, 0);
                return;
            }
            ItemStack stack = dispenser.getItem(slot);
            // Vanilla's item behaviours ask a dispenser's state which way it points, so they're
            // handed the state of a real one pointing out of the stairs.
            Direction out = state.getValue(StairBlock.FACING).getOpposite();
            boolean dropper = this.function == StairFunctions.Function.DROPPER;
            BlockState stand = (dropper ? Blocks.DROPPER : Blocks.DISPENSER).defaultBlockState().setValue(DispenserBlock.FACING, out);
            DispenseItemBehavior behavior = dropper ? null : DispenserBlock.DISPENSER_REGISTRY.get(stack.getItem());
            if (behavior == null) {
                behavior = new DefaultDispenseItemBehavior();
            }
            dispenser.setItem(slot, behavior.dispense(new BlockSource(level, pos, stand, dispenser), stack));
        }

        @Override
        protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
            Containers.updateNeighboursAfterDestroy(state, level, pos);
        }

        @Override
        protected boolean hasAnalogOutputSignal(BlockState state) {
            return true;
        }

        @Override
        protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
            return comparatorSignal(level, pos);
        }
    }

    public static class DispenserStairBlockEntity extends DispenserBlockEntity {
        public DispenserStairBlockEntity(BlockPos pos, BlockState state) {
            super(DISPENSER.get(), pos, state);
        }

        @Override
        protected Component getDefaultName() {
            return getBlockState().getBlock().getName();
        }
    }

    /** Barrels and shulker boxes: 27 slots. Breaking the stairs spills what's inside, shulker or not. */
    public static class StorageStairs extends ExtraStairs.ExtraStairBlock implements EntityBlock {
        public StorageStairs(BlockState baseState, StairFunctions.Function function, BlockBehaviour.Properties properties) {
            super(baseState, function, properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new StorageBlockEntity(pos, state);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
            return open(level, pos, player);
        }

        @Override
        protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
            Containers.updateNeighboursAfterDestroy(state, level, pos);
        }

        @Override
        protected boolean hasAnalogOutputSignal(BlockState state) {
            return true;
        }

        @Override
        protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
            return comparatorSignal(level, pos);
        }
    }

    public static class StorageBlockEntity extends BaseContainerBlockEntity {
        private NonNullList<ItemStack> items = NonNullList.withSize(STORAGE_SLOTS, ItemStack.EMPTY);

        public StorageBlockEntity(BlockPos pos, BlockState state) {
            super(STORAGE.get(), pos, state);
        }

        @Override
        public int getContainerSize() {
            return STORAGE_SLOTS;
        }

        @Override
        protected NonNullList<ItemStack> getItems() {
            return this.items;
        }

        @Override
        protected void setItems(NonNullList<ItemStack> items) {
            this.items = items;
        }

        @Override
        protected Component getDefaultName() {
            return getBlockState().getBlock().getName();
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
            return ChestMenu.threeRows(id, inventory, this);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            this.items = NonNullList.withSize(STORAGE_SLOTS, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(input, this.items);
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            ContainerHelper.saveAllItems(output, this.items);
        }
    }
}
