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

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.BlockFamilies;
import net.minecraft.data.BlockFamily;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredBlock;

/**
 * Stairs for full blocks that vanilla gives none, like bedrock stairs.
 *
 * <p>The list of base blocks is a resource file, {@value #LIST}, made in two steps: running a
 * server with {@code -Dluckyblockfight.findStairBases=<file>} writes every candidate, then
 * {@code tools/GenerateStairs.java} keeps the ones whose textures it can find and writes their
 * models, loot tables and names. Registering from that file keeps blocks and assets in step.
 */
public final class ExtraStairs {
    private static final String LIST = "/luckyblockfight/extra_stair_bases.txt";
    public static final String FIND_PROPERTY = "luckyblockfight.findStairBases";

    public static final List<DeferredBlock<ExtraStairBlock>> BLOCKS = new ArrayList<>();

    private ExtraStairs() {
    }

    /** Vanilla's stair constructor is protected. */
    public static class ExtraStairBlock extends StairBlock {
        public ExtraStairBlock(BlockState baseState, BlockBehaviour.Properties properties) {
            super(baseState, properties);
        }
    }

    public static void register() {
        for (String line : readList()) {
            Identifier baseId = Identifier.parse(line);
            String name = baseId.getPath() + "_stairs";
            DeferredBlock<ExtraStairBlock> block = LuckyBlockFight.BLOCKS.registerBlock(name,
                    p -> new ExtraStairBlock(BuiltInRegistries.BLOCK.getValue(baseId).defaultBlockState(), p),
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
     * The same copy vanilla uses for its own stairs, except that colour, light and glow are fixed to
     * the base block's default look. Some bases decide those from their own state, like a log's
     * direction or a lamp being lit, and stairs don't have that state.
     */
    private static BlockBehaviour.Properties stairProperties(Block base) {
        BlockState look = base.defaultBlockState();
        int light = look.getLightEmission();
        return BlockBehaviour.Properties.ofLegacyCopy(base)
                .mapColor(base.defaultMapColor())
                .lightLevel(state -> light)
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
