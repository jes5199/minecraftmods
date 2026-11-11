package io.github.jes5199.luckyblockfight;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;

/**
 * The layout of the world and everything that changes it: building it, teleporting, and resetting.
 *
 * <p>Seen from above, the balls sit on the X axis and the platform is 30 blocks out along +Z,
 * facing north toward them. The platform floor is one block below the ball centers, so players
 * standing on it are level with the centers.
 */
public final class Arena {
    public static final int CENTER_Y = 100;
    public static final int RADIUS = 25;
    /** 15 blocks of empty space between the balls: X -7 to 7. */
    public static final int BALL_1_X = -33;
    public static final int BALL_2_X = 33;
    /** Blocks within this squared distance of a center are part of a ball, which makes it 51 wide with one top block. */
    private static final int BALL_LIMIT = RADIUS * RADIUS + RADIUS;

    private static final int FLOOR_Y = CENTER_Y - 1;
    private static final int BUTTON_Z = 29;
    private static final int WALL_Z = 32;
    public static final BlockPos SPAWN = new BlockPos(0, CENTER_Y, 30);
    /** Facing north, toward the balls. */
    public static final float SPAWN_YAW = 180.0F;
    public static final BlockPos SIGN_1 = new BlockPos(-1, CENTER_Y + 1, 31);
    public static final BlockPos SIGN_2 = new BlockPos(1, CENTER_Y + 1, 31);

    public static final long NOON = 6000L;
    private static final int RESET_WINDOW_TICKS = 5 * 20;
    /** Reset clears every block within this many chunks of the origin, so 256 by 256 blocks. */
    private static final int CLEAR_CHUNKS = 8;

    private static int lastResetPress = -1;

    private Arena() {
    }

    public static BlockPos endlessBlock(int ballX) {
        return new BlockPos(ballX, CENTER_Y + RADIUS, 0);
    }

    public static boolean isEndlessBlock(BlockPos pos) {
        return pos.equals(endlessBlock(BALL_1_X)) || pos.equals(endlessBlock(BALL_2_X));
    }

    /** The platform floor, score wall, buttons and signs, which nobody can break or blow up. */
    public static boolean isProtected(BlockPos pos) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        if (x < -1 || x > 1) {
            return false;
        }
        boolean floor = y == FLOOR_Y && z >= BUTTON_Z && z <= WALL_Z - 1;
        boolean wall = z == WALL_Z && y >= CENTER_Y && y <= CENTER_Y + 2;
        boolean button = y == CENTER_Y && z == BUTTON_Z;
        return floor || wall || button || pos.equals(SIGN_1) || pos.equals(SIGN_2);
    }

    /** Builds both balls and the platform, as on a fresh world. */
    public static void build(ServerLevel level) {
        BlockState lucky = LuckyBlockFight.LUCKY_BLOCK.get().defaultBlockState();
        buildBall(level, BALL_1_X, lucky.setValue(LuckyBlock.FACE, LuckyBlock.Face.BALL_1));
        buildBall(level, BALL_2_X, lucky.setValue(LuckyBlock.FACE, LuckyBlock.Face.BALL_2));
        buildPlatform(level);
        FightData.get(level.getServer()).updateSigns(level.getServer());
    }

    private static void buildBall(ServerLevel level, int centerX, BlockState state) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dy = -RADIUS; dy <= RADIUS; dy++) {
                for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                    if (dx * dx + dy * dy + dz * dz <= BALL_LIMIT) {
                        // Clients only: neighbour updates for 70,000 identical blocks are wasted work.
                        level.setBlock(pos.set(centerX + dx, CENTER_Y + dy, dz), state, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    private static void buildPlatform(ServerLevel level) {
        BlockState bedrock = Blocks.BEDROCK.defaultBlockState();
        for (int x = -1; x <= 1; x++) {
            for (int z = BUTTON_Z; z < WALL_Z; z++) {
                level.setBlockAndUpdate(new BlockPos(x, FLOOR_Y, z), bedrock);
            }
            for (int y = CENTER_Y; y <= CENTER_Y + 2; y++) {
                level.setBlockAndUpdate(new BlockPos(x, y, WALL_Z), bedrock);
            }
        }
        placeButton(level, -1, LuckyBlockFight.BALL_1_BUTTON.get());
        placeButton(level, 0, LuckyBlockFight.RESET_BUTTON.get());
        placeButton(level, 1, LuckyBlockFight.BALL_2_BUTTON.get());
        BlockState sign = Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.NORTH);
        level.setBlockAndUpdate(SIGN_1, sign);
        level.setBlockAndUpdate(SIGN_2, sign);
        placeLabel(level, -1, "\"Ball 1\"");
        placeLabel(level, 0, "{text:\"RESET\",color:\"red\",bold:true}");
        placeLabel(level, 1, "\"Ball 2\"");
    }

    /**
     * Floating text over a button. Reset removes every entity first, so these never pile up.
     * Text displays have no public setters, so they're made the way the summon command makes them.
     */
    private static void placeLabel(ServerLevel level, int x, String text) {
        MinecraftServer server = level.getServer();
        String command = String.format(Locale.ROOT, "summon minecraft:text_display %.2f %.2f %.2f {billboard:\"center\",text:%s}",
                x + 0.5, CENTER_Y + 0.45, BUTTON_Z + 0.5, text);
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(level).withSuppressedOutput(), command);
    }

    private static void placeButton(ServerLevel level, int x, Block button) {
        BlockState state = button.defaultBlockState()
                .setValue(ButtonBlock.FACE, AttachFace.FLOOR)
                .setValue(ButtonBlock.FACING, Direction.NORTH);
        level.setBlockAndUpdate(new BlockPos(x, CENTER_Y, BUTTON_Z), state);
    }

    public static void setSign(ServerLevel level, BlockPos pos, Component firstLine, Component secondLine) {
        if (!(level.getBlockEntity(pos) instanceof SignBlockEntity sign)) {
            return;
        }
        SignText text = SignText.EMPTY.asMutable().setLine(1, firstLine).setLine(2, secondLine).asImmutable();
        sign.setText(text, SignTextSlot.FRONT);
        // Waxed so players can't edit the score.
        sign.setWaxed(true);
        level.sendBlockUpdated(pos, sign.getBlockState(), sign.getBlockState(), Block.UPDATE_CLIENTS);
    }

    public static void teleportToBall(ServerPlayer player, int ballX) {
        teleport(player, ballX + 0.5, CENTER_Y + RADIUS + 1, 0.5, player.getYRot());
    }

    public static void teleportToSpawn(ServerPlayer player) {
        teleport(player, SPAWN.getX() + 0.5, SPAWN.getY(), SPAWN.getZ() + 0.5, SPAWN_YAW);
    }

    private static void teleport(ServerPlayer player, double x, double y, double z, float yaw) {
        player.teleportTo(player.level().getServer().overworld(), x, y, z, Set.of(), yaw, 0.0F, true);
        player.resetFallDistance();
    }

    public static void pressReset(ServerPlayer player) {
        int now = player.level().getServer().getTickCount();
        // The tick count restarts with each world, so a press from another session never counts.
        boolean recent = lastResetPress >= 0 && now >= lastResetPress && now - lastResetPress <= RESET_WINDOW_TICKS;
        if (!recent) {
            lastResetPress = now;
            player.sendSystemMessage(Component.literal("Press again within 5 seconds to reset the world."), true);
            return;
        }
        lastResetPress = -1;
        reset(player.level().getServer());
    }

    /** Rebuilds the world, empties every inventory and sets both scores to 0. */
    public static void reset(MinecraftServer server) {
        ServerLevel level = server.overworld();
        clearBlocks(level);
        // After the blocks, because removing a container spills its contents.
        removeLooseEntities(level);
        build(level);

        FightData data = FightData.get(server);
        data.reset(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            clearPlayer(player);
            data.markUpToDate(player);
            teleportToSpawn(player);
        }
        data.updateSigns(server);
        server.getPlayerList().broadcastSystemMessage(Component.literal("The world has been reset."), false);
    }

    private static void clearBlocks(ServerLevel level) {
        List<BlockPos> filled = new ArrayList<>();
        for (int chunkX = -CLEAR_CHUNKS; chunkX < CLEAR_CHUNKS; chunkX++) {
            for (int chunkZ = -CLEAR_CHUNKS; chunkZ < CLEAR_CHUNKS; chunkZ++) {
                LevelChunk chunk = level.getChunk(chunkX, chunkZ);
                LevelChunkSection[] sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    LevelChunkSection section = sections[i];
                    if (section.hasOnlyAir()) {
                        continue;
                    }
                    int baseY = SectionPos.sectionToBlockCoord(level.getSectionYFromSectionIndex(i));
                    for (int y = 0; y < 16; y++) {
                        for (int z = 0; z < 16; z++) {
                            for (int x = 0; x < 16; x++) {
                                if (!section.getBlockState(x, y, z).isAir()) {
                                    filled.add(new BlockPos(chunk.getPos().getMinBlockX() + x, baseY + y, chunk.getPos().getMinBlockZ() + z));
                                }
                            }
                        }
                    }
                }
            }
        }
        BlockState air = Blocks.AIR.defaultBlockState();
        for (BlockPos pos : filled) {
            level.setBlock(pos, air, Block.UPDATE_CLIENTS);
        }
    }

    private static void removeLooseEntities(ServerLevel level) {
        int size = CLEAR_CHUNKS * 16;
        AABB area = new AABB(-size, level.getMinY(), -size, size, level.getMaxY() + 1, size);
        List<Entity> loose = level.getEntities((Entity) null, area, entity -> !(entity instanceof Player));
        for (Entity entity : loose) {
            entity.discard();
        }
    }

    /** Empties everything the player is carrying or storing, and restores their health. */
    public static void clearPlayer(ServerPlayer player) {
        player.closeContainer();
        player.containerMenu.setCarried(ItemStack.EMPTY);
        player.getInventory().clearContent();
        player.getEnderChestInventory().clearContent();
        player.removeAllEffects();
        player.clearFire();
        player.setHealth(player.getMaxHealth());
    }
}
