package io.github.jes5199.luckyblockfight;

import java.io.IOException;
import java.nio.file.Path;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingGetProjectileEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerSetSpawnEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public class GameEvents {
    @SubscribeEvent
    public void onCreateWorldSpawn(LevelEvent.CreateSpawnPosition event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        MinecraftServer server = level.getServer();
        // The default radius would scatter players off the platform.
        level.getGameRules().set(GameRules.RESPAWN_RADIUS, 0, server);
        level.getGameRules().set(GameRules.ADVANCE_TIME, false, server);
        level.dimensionType().defaultClock().ifPresent(clock -> server.clockManager().setTotalTicks(clock, Arena.NOON));
        Arena.build(level);
        event.getSettings().setSpawn(LevelData.RespawnData.of(level.dimension(), Arena.SPAWN, Arena.SPAWN_YAW, 0.0F));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onBreak(BreakBlockEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockPos pos = event.getPos().immutable();
        // The platform and the endless blocks are places in the overworld. The same coordinates
        // in the nether are ordinary blocks.
        boolean overworld = level.dimension() == Level.OVERWORLD;
        if (overworld && Arena.isProtected(pos)) {
            event.setCanceled(true);
            return;
        }
        if (!event.getState().is(LuckyBlockFight.LUCKY_BLOCK.get()) || !(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        if (overworld && Arena.isEndlessBlock(pos)) {
            // The endless block is never actually removed, so whoever stands on it doesn't drop into
            // the hole. Cancelling also tells the client to put the block straight back.
            event.setCanceled(true);
            Rewards.drop(level, pos.above(), player);
            return;
        }
        MinecraftServer server = level.getServer();
        // Runs once the block is gone, so the rewards don't spawn inside it.
        server.schedule(server.wrapRunnable(() -> Rewards.drop(level, pos, player)));
    }

    @SubscribeEvent
    public void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getLevel().dimension() != Level.OVERWORLD) {
            return;
        }
        // Lucky blocks that are blown up are destroyed without giving rewards.
        event.getAffectedBlocks().removeIf(pos -> Arena.isProtected(pos) || Arena.isEndlessBlock(pos));
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MinecraftServer server = player.level().getServer();
            FightData.get(server).onDeath(server, player.getUUID());
        }
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            FightData.get(player.level().getServer()).onLogin(player);
        }
    }

    /** The platform is the only spawn point, so beds and respawn anchors can't change it. */
    @SubscribeEvent
    public void onSetSpawn(PlayerSetSpawnEvent event) {
        event.setCanceled(true);
    }

    /** There is no hunger. The food bar is also hidden on the client. */
    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.getFoodData().getFoodLevel() < 20) {
            player.getFoodData().setFoodLevel(20);
        }
        // Players heal on their own, so nobody stays in the nether for long.
        if (inNether(player) && player.isAlive() && SafeZone.mustLeave(player.getHealth())) {
            Arena.teleportToSpawn(player);
            player.sendSystemMessage(Component.literal("You have more than 5 hearts, so you're out of the nether."), true);
        }
    }

    /** The nether is a safe zone: only players with five hearts or fewer can go in. */
    @SubscribeEvent
    public void onTravel(EntityTravelToDimensionEvent event) {
        if (event.getDimension() == Level.NETHER && event.getEntity() instanceof ServerPlayer player
                && !SafeZone.mayEnter(player.getHealth())) {
            event.setCanceled(true);
            player.sendSystemMessage(Component.literal("You can only enter the nether with 5 hearts or fewer."), true);
        }
    }

    /** Players can't hurt each other in the nether, with a sword, an arrow or anything else of theirs. */
    @SubscribeEvent
    public void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player victim && inNether(victim)
                && event.getSource().getEntity() instanceof Player attacker && attacker != victim) {
            event.setCanceled(true);
        }
    }

    private static boolean inNether(Player player) {
        return player.level().dimension() == Level.NETHER;
    }

    /** Bows and crossbows fire without arrows. The arrow handed over here isn't in the inventory. */
    @SubscribeEvent
    public void onGetProjectile(LivingGetProjectileEvent event) {
        if (event.getProjectileItemStack().isEmpty() && event.getProjectileWeaponItemStack().getItem() instanceof ProjectileWeaponItem) {
            event.setProjectileItemStack(new ItemStack(Items.ARROW));
        }
    }

    /**
     * Fired arrows can't be picked up. Tridents still can, or a thrown trident would be lost.
     *
     * <p>Also keeps every mob out of the nether, however it would have arrived: spawning, coming
     * through a portal, or being saved there before this rule existed.
     */
    @SubscribeEvent
    public void onEntityJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof Mob
                && event.getLevel().dimension() == Level.NETHER) {
            event.setCanceled(true);
            return;
        }
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof AbstractArrow arrow && !(arrow instanceof ThrownTrident)) {
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        }
    }

    @SubscribeEvent
    public void onTagsUpdated(TagsUpdatedEvent event) {
        Rewards.clearCache();
    }

    /**
     * Turns off spawn protection on dedicated servers. The platform is the spawn point, so with
     * protection on, players who aren't operators couldn't press its buttons or break the nearer
     * lucky blocks. This also saves spawn-protection=0 to server.properties.
     */
    @SubscribeEvent
    public void turnOffSpawnProtection(ServerStartedEvent event) {
        // Checked first so the dedicated server class is never touched inside the game client.
        if (event.getServer().isDedicatedServer() && event.getServer() instanceof DedicatedServer server
                && server.spawnProtectionRadius() > 0) {
            server.setSpawnProtectionRadius(0);
            LuckyBlockFight.LOGGER.info("Turned off spawn protection so everyone can use the platform");
        }
    }

    /** Only used when making the extra stairs list. See {@link ExtraStairs}. */
    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) throws IOException {
        String file = System.getProperty(ExtraStairs.FIND_PROPERTY);
        if (file != null) {
            ExtraStairs.writeCandidates(event.getServer(), Path.of(file));
        }
    }
}
