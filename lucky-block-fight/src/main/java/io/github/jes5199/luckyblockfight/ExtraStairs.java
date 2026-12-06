package io.github.jes5199.luckyblockfight;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.BlockFamilies;
import net.minecraft.data.BlockFamily;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CartographyTableMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.registries.DeferredBlock;

/**
 * Stairs for full blocks that vanilla gives none, like bedrock stairs.
 *
 * <p>The list of base blocks is a resource file, {@value #LIST}, made in two steps: running a
 * server with {@code -Dluckyblockfight.findStairBases=<file>} writes every candidate, then
 * {@code tools/GenerateStairs.java} keeps the ones whose textures it can find and writes their
 * models, loot tables and names. Registering from that file keeps blocks and assets in step.
 *
 * <p>Stairs also do what their base block does where that works on a stair shape. Properties like
 * slipperiness and light are copied. {@link StairFunctions} lists the behaviour that is borrowed
 * from the base block's code.
 */
public final class ExtraStairs {
    private static final String LIST = "/luckyblockfight/extra_stair_bases.txt";
    public static final String FIND_PROPERTY = "luckyblockfight.findStairBases";

    public static final List<DeferredBlock<ExtraStairBlock>> BLOCKS = new ArrayList<>();

    private ExtraStairs() {
    }

    /**
     * Vanilla's stair constructor is protected.
     *
     * <p>Borrowed behaviour calls the base block's own code with the base block's state, never
     * the stairs' state, because that code may read properties stairs don't have. Only behaviour
     * that leaves the block itself alone is borrowed this way. Grass spreading, for one, would
     * swap the stairs for a full block.
     */
    public static class ExtraStairBlock extends StairBlock {
        protected final BlockState source;
        protected final StairFunctions.Function function;

        public ExtraStairBlock(BlockState baseState, StairFunctions.Function function, BlockBehaviour.Properties properties) {
            super(baseState, properties);
            this.source = baseState;
            this.function = function;
        }

        public StairFunctions.Function function() {
            return this.function;
        }

        /** The vanilla block these stairs are made from. */
        public Block base() {
            return this.source.getBlock();
        }

        @Override
        public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
            if (this.function == StairFunctions.Function.BOUNCE || this.function == StairFunctions.Function.CUSHION) {
                this.source.getBlock().fallOn(level, this.source, pos, entity, fallDistance);
            } else {
                super.fallOn(level, state, pos, entity, fallDistance);
            }
        }

        /** How high things bounce is a copied property. How much a fall hurts isn't. */
        @Override
        public float getFallDistanceReduction() {
            return this.source.getBlock().getFallDistanceReduction();
        }

        @Override
        public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            if (this.function == StairFunctions.Function.BOUNCE) {
                this.source.getBlock().stepOn(level, pos, this.source, entity);
            } else {
                super.stepOn(level, pos, state, entity);
            }
        }

        /** Pistons ask these two, not the block's class, what moves along with it. */
        @Override
        public boolean isSlimeBlock(BlockState state) {
            return this.function == StairFunctions.Function.BOUNCE;
        }

        @Override
        public boolean isStickyBlock(BlockState state) {
            return this.function == StairFunctions.Function.BOUNCE;
        }

        @Override
        protected boolean isSignalSource(BlockState state) {
            return this.function == StairFunctions.Function.POWER || super.isSignalSource(state);
        }

        @Override
        protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
            return this.function == StairFunctions.Function.POWER
                    ? this.source.getSignal(level, pos, direction) : super.getSignal(state, level, pos, direction);
        }

        @Override
        protected int ownSignal(BlockState state, BlockGetter level, BlockPos pos) {
            return this.function == StairFunctions.Function.POWER
                    ? this.source.getOwnSignal(level, pos) : super.ownSignal(state, level, pos);
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (this.function == StairFunctions.Function.GROW_BUDS || this.function == StairFunctions.Function.MELT) {
                this.source.randomTick(level, pos, random);
            } else {
                super.randomTick(state, level, pos, random);
            }
        }

        @Override
        protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
            super.onPlace(state, level, pos, oldState, movedByPiston);
            if (this.function == StairFunctions.Function.SPONGE && !oldState.is(this)) {
                FunctionalStairs.soakUpWater(level, pos);
            } else if (this.function == StairFunctions.Function.WET_SPONGE) {
                FunctionalStairs.dryOut(level, pos);
            }
        }

        @Override
        protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
            super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
            if (this.function == StairFunctions.Function.SPONGE) {
                FunctionalStairs.soakUpWater(level, pos);
            }
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
            if (!StairFunctions.opensScreen(this.function)) {
                return super.useWithoutItem(state, level, pos, player, hitResult);
            }
            if (!level.isClientSide()) {
                player.openMenu(new SimpleMenuProvider(
                        (id, inventory, opener) -> menu(id, inventory, ContainerLevelAccess.create(level, pos)),
                        Component.translatable(screenTitle())));
            }
            return InteractionResult.SUCCESS;
        }

        private String screenTitle() {
            return switch (this.function) {
                case LOOM -> "container.loom";
                case CARTOGRAPHY -> "container.cartography_table";
                case SMITHING -> "container.upgrade";
                default -> "container.crafting";
            };
        }

        /**
         * The same screens as the tables. Vanilla's menus close themselves when the block they
         * were opened from isn't the vanilla table, so each one is told to accept these stairs.
         */
        private AbstractContainerMenu menu(int id, Inventory inventory, ContainerLevelAccess access) {
            Block stairs = this;
            return switch (this.function) {
                case LOOM -> new LoomMenu(id, inventory, access) {
                    @Override
                    public boolean stillValid(Player player) {
                        return stillValid(access, player, stairs);
                    }
                };
                case CARTOGRAPHY -> new CartographyTableMenu(id, inventory, access) {
                    @Override
                    public boolean stillValid(Player player) {
                        return stillValid(access, player, stairs);
                    }
                };
                case SMITHING -> new SmithingMenu(id, inventory, access) {
                    @Override
                    public boolean stillValid(Player player) {
                        return stillValid(access, player, stairs);
                    }
                };
                default -> new CraftingMenu(id, inventory, access) {
                    @Override
                    public boolean stillValid(Player player) {
                        return stillValid(access, player, stairs);
                    }
                };
            };
        }
    }

    public static void register() {
        for (String line : readList()) {
            Identifier baseId = Identifier.parse(line);
            String name = baseId.getPath() + "_stairs";
            DeferredBlock<ExtraStairBlock> block = LuckyBlockFight.BLOCKS.registerBlock(name,
                    p -> FunctionalStairs.create(BuiltInRegistries.BLOCK.getValue(baseId).defaultBlockState(),
                            StairFunctions.of(baseId.getPath()), p),
                    () -> stairProperties(BuiltInRegistries.BLOCK.getValue(baseId)));
            LuckyBlockFight.ITEMS.registerSimpleBlockItem(name, block);
            BLOCKS.add(block);
        }
    }

    /** The extra stairs made from a vanilla block, like "grass_block", if there are any. */
    public static java.util.Optional<DeferredBlock<ExtraStairBlock>> fromBase(String basePath) {
        String id = basePath + "_stairs";
        return BLOCKS.stream().filter(block -> block.getId().getPath().equals(id)).findFirst();
    }

    /**
     * The same copy vanilla uses for its own stairs, except that colour and glow are fixed to the
     * base block's default look. Some bases decide those from their own state, like a log's
     * direction, and stairs don't have that state. Light is the base block's light, lit or unlit,
     * for the stairs that can be lit like their base.
     */
    private static BlockBehaviour.Properties stairProperties(Block base) {
        BlockState look = base.defaultBlockState();
        int light = look.getLightEmission();
        int litLight = look.hasProperty(BlockStateProperties.LIT)
                ? look.setValue(BlockStateProperties.LIT, true).getLightEmission() : light;
        return BlockBehaviour.Properties.ofLegacyCopy(base)
                .mapColor(base.defaultMapColor())
                .lightLevel(state -> state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT) ? litLight : light)
                .emissiveRendering(state -> false);
    }

    private static List<String> readList() {
        List<String> lines = new ArrayList<>();
        try (InputStream in = ExtraStairs.class.getResourceAsStream(LIST)) {
            if (in == null) {
                return lines;
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.isBlank()) {
                    lines.add(line.strip());
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Couldn't read " + LIST, e);
        }
        return lines;
    }

    /** Writes every vanilla full block that counts as a building block and has no stairs. */
    public static void writeCandidates(MinecraftServer server, Path file) throws IOException {
        Set<Block> haveStairs = basesWithStairs();
        List<String> candidates = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            Item item = block.asItem();
            if (!id.getNamespace().equals("minecraft") || item == Items.AIR || block instanceof StairBlock
                    || haveStairs.contains(block) || !item.isEnabled(server.getWorldData().enabledFeatures())) {
                continue;
            }
            if (Rewards.isFullBlock(block) && !Rewards.isExcludedFromBuildingBlocks(item)) {
                candidates.add(id.toString());
            }
        }
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            for (String id : candidates) {
                writer.write(id + "\n");
            }
        }
        LuckyBlockFight.LOGGER.info("Wrote {} stair base candidates to {}", candidates.size(), file.toAbsolutePath());
    }

    /**
     * Vanilla's block families list most stairs. Names catch the rest: brick_stairs is made from
     * bricks, purpur_stairs from purpur_block, oak_stairs from oak_planks.
     */
    private static Set<Block> basesWithStairs() {
        Set<Block> bases = new HashSet<>();
        BlockFamilies.getAllFamilies().forEach(family -> {
            if (family.get(BlockFamily.Variant.STAIRS) != null) {
                bases.add(family.getBaseBlock());
            }
        });
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!(block instanceof StairBlock)) {
                continue;
            }
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            String stem = id.getPath().substring(0, id.getPath().length() - "_stairs".length());
            for (String guess : new String[] {stem, stem + "s", stem + "_block", stem + "_planks"}) {
                BuiltInRegistries.BLOCK.getOptional(Identifier.fromNamespaceAndPath(id.getNamespace(), guess)).ifPresent(bases::add);
            }
        }
        return bases;
    }
}
