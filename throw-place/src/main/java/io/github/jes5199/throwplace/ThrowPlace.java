package io.github.jes5199.throwplace;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

/**
 * You start in an empty world on one floating grass block, with one more grass block in your
 * inventory. Whenever you throw an item away, you are given a random item to replace it.
 *
 * <p>The empty world itself comes from the data pack override of {@code minecraft:normal}.
 */
@Mod(ThrowPlace.MODID)
public class ThrowPlace {
    public static final String MODID = "throwplace";
    private static final Logger LOGGER = LogUtils.getLogger();

    /** Admin-only items that random rolls must never produce. Spawn eggs are excluded separately. */
    private static final TagKey<Item> EXCLUDED =
            TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MODID, "excluded"));

    private static final BlockPos STARTING_BLOCK = new BlockPos(0, 64, 0);
    private static final String RECEIVED_STARTING_ITEM = MODID + ":received_starting_item";

    /** At 20 ticks per second, 7 ticks allows just under 3 throws per second. */
    private static final int TICKS_BETWEEN_THROWS = 7;

    private final Map<ServerPlayer, Integer> lastThrowTick = new WeakHashMap<>();

    public ThrowPlace() {
        NeoForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onCreateWorldSpawn(LevelEvent.CreateSpawnPosition event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        level.setBlockAndUpdate(STARTING_BLOCK, Blocks.GRASS_BLOCK.defaultBlockState());
        event.getSettings().setSpawn(LevelData.RespawnData.of(level.dimension(), STARTING_BLOCK.above(), 0.0F, 0.0F));
        // The default radius would scatter players off the only block in the world.
        level.getGameRules().set(GameRules.RESPAWN_RADIUS, 0, level.getServer());
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        // Stored under the persisted tag so it survives the player dying and respawning.
        CompoundTag data = player.getPersistentData();
        CompoundTag persisted = data.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        if (persisted.getBooleanOr(RECEIVED_STARTING_ITEM, false)) {
            return;
        }
        persisted.putBoolean(RECEIVED_STARTING_ITEM, true);
        data.put(Player.PERSISTED_NBT_TAG, persisted);
        player.getInventory().add(new ItemStack(Items.GRASS_BLOCK));
    }

    @SubscribeEvent
    public void onItemToss(ItemTossEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel level = player.level();

        int now = level.getServer().getTickCount();
        Integer lastThrow = lastThrowTick.get(player);
        if (lastThrow != null && now - lastThrow < TICKS_BETWEEN_THROWS) {
            // The item has already left the inventory, and cancelling alone would delete it.
            event.setCanceled(true);
            ItemStack returned = event.getEntity().getItem().copy();
            LOGGER.debug("Throw too soon, returning {}", returned);
            // Queued because Ctrl+Q in the inventory screen keeps throwing while the slot holds the
            // same item. Returning it during that loop would refill the slot and never end.
            MinecraftServer server = level.getServer();
            server.schedule(server.wrapRunnable(() -> give(player, level, returned)));
            return;
        }
        lastThrowTick.put(player, now);

        List<Item> pool = BuiltInRegistries.ITEM.stream()
                .filter(item -> canRoll(item, level))
                .toList();
        Item rolled = pool.get(player.getRandom().nextInt(pool.size()));

        int thrownCount = event.getEntity().getItem().getCount();
        ItemStack replacement = new ItemStack(rolled, Math.min(thrownCount, rolled.getDefaultMaxStackSize()));
        LOGGER.debug("Thrown {}, replaced with {}", event.getEntity().getItem(), replacement);
        give(player, level, replacement);
    }

    private static boolean canRoll(Item item, ServerLevel level) {
        return item != Items.AIR
                && item.isEnabled(level.enabledFeatures())
                && !(item instanceof SpawnEggItem)
                && !item.builtInRegistryHolder().is(EXCLUDED);
    }

    /** Puts the item in the player's hand if that is empty, otherwise anywhere it fits. */
    private static void give(ServerPlayer player, ServerLevel level, ItemStack stack) {
        Inventory inventory = player.getInventory();
        if (inventory.getSelectedItem().isEmpty()) {
            inventory.setSelectedItem(stack);
            return;
        }
        inventory.add(stack);
        if (!stack.isEmpty()) {
            // Spawned directly because Player#drop would fire ItemTossEvent and roll again.
            level.addFreshEntity(new ItemEntity(level, player.getX(), player.getY(), player.getZ(), stack));
        }
    }
}
