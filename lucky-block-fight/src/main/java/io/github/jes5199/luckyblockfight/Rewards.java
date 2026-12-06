package io.github.jes5199.luckyblockfight;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;

/**
 * What a broken lucky block drops: 45% a weapon or armor, 30% building blocks, 25% lucky blocks.
 * Weapons and armor split that 45% evenly, and every kind within a group is equally likely.
 *
 * <p>Every item in the boosted_rewards tag gets a 1% chance of its own, taken out of the building
 * blocks' 30%, so the obsidian a nether portal needs turns up often enough to build one.
 * {@link RewardTable} has the numbers.
 *
 * <p>The item lists live in the mod's item tags, so they can be changed without touching code.
 */
public final class Rewards {
    private static final TagKey<Item> WEAPONS = tag("weapons");
    private static final TagKey<Item> ARMOR = tag("armor");
    /** Building blocks that drop more often than the rest. They come in building block amounts. */
    private static final TagKey<Item> BOOSTED_REWARDS = tag("boosted_rewards");
    /** Building blocks that aren't full blocks or stairs, like chests and enchanting tables. */
    private static final TagKey<Item> EXTRA_BUILDING_BLOCKS = tag("extra_building_blocks");
    /** Full blocks that still don't count, like command blocks and bookshelves. */
    private static final TagKey<Item> NOT_BUILDING_BLOCKS = tag("not_building_blocks");

    private static List<Item> buildingBlocks;

    private Rewards() {
    }

    private static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(LuckyBlockFight.MODID, name));
    }

    /** Tags can change on /reload, so the building block list is worked out again after one. */
    public static void clearCache() {
        buildingBlocks = null;
    }

    public static void drop(ServerLevel level, BlockPos pos, ServerPlayer player) {
        RandomSource random = level.getRandom();
        int roll = random.nextInt(100);
        List<Item> boosted = fromTag(BOOSTED_REWARDS, level);
        RewardTable.Kind kind = RewardTable.kind(roll, boosted.size());
        if (kind == RewardTable.Kind.GEAR) {
            Item item = pick(fromTag(random.nextBoolean() ? WEAPONS : ARMOR, level), random);
            if (item == null) {
                return;
            }
            pop(level, pos, item, 1 + random.nextInt(2));
            if (item == Items.TNT && !player.getInventory().contains(stack -> stack.is(Items.FLINT_AND_STEEL))) {
                pop(level, pos, Items.FLINT_AND_STEEL, 1);
            }
        } else if (kind == RewardTable.Kind.BOOSTED) {
            pop(level, pos, boosted.get(RewardTable.boostedIndex(roll, boosted.size())), 1 + random.nextInt(5));
        } else if (kind == RewardTable.Kind.BUILDING_BLOCKS) {
            Item item = pick(buildingBlocks(level), random);
            if (item != null) {
                pop(level, pos, item, 1 + random.nextInt(5));
            }
        } else {
            pop(level, pos, LuckyBlockFight.LUCKY_BLOCK_ITEM.get(), 1 + random.nextInt(5));
        }
    }

    /** One item at a time, because some rewards like swords and shulker boxes don't stack. */
    private static void pop(ServerLevel level, BlockPos pos, Item item, int count) {
        for (int i = 0; i < count; i++) {
            Block.popResource(level, pos, new ItemStack(item));
        }
    }

    private static Item pick(List<Item> items, RandomSource random) {
        return items.isEmpty() ? null : items.get(random.nextInt(items.size()));
    }

    private static List<Item> fromTag(TagKey<Item> tag, ServerLevel level) {
        List<Item> items = new ArrayList<>();
        for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) {
            Item item = holder.value();
            if (item.isEnabled(level.enabledFeatures()) && !items.contains(item)) {
                items.add(item);
            }
        }
        return items;
    }

    private static List<Item> buildingBlocks(ServerLevel level) {
        if (buildingBlocks == null) {
            buildingBlocks = BuiltInRegistries.ITEM.stream()
                    .filter(item -> item instanceof BlockItem)
                    .filter(item -> item.isEnabled(level.enabledFeatures()))
                    .filter(item -> !item.builtInRegistryHolder().is(NOT_BUILDING_BLOCKS))
                    .filter(item -> isFullBlock(((BlockItem) item).getBlock())
                            || item.builtInRegistryHolder().is(BlockItemTags.STAIRS.item())
                            || item.builtInRegistryHolder().is(EXTRA_BUILDING_BLOCKS))
                    .toList();
            LuckyBlockFight.LOGGER.info("Lucky blocks can give {} kinds of building block", buildingBlocks.size());
        }
        return buildingBlocks;
    }

    static boolean isExcludedFromBuildingBlocks(Item item) {
        return item.builtInRegistryHolder().is(NOT_BUILDING_BLOCKS);
    }

    static boolean isFullBlock(Block block) {
        try {
            return block.defaultBlockState().isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        } catch (RuntimeException e) {
            // A few blocks need a real world to work out their shape. They aren't full blocks.
            return false;
        }
    }
}
