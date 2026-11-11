package io.github.jes5199.luckyblockfight;

import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.phys.BlockHitResult;

/** A platform button that only reacts to a player pressing it, never to arrows or explosions. */
public class ArenaButtonBlock extends ButtonBlock {
    public enum Action { BALL_1, RESET, BALL_2 }

    private final Action action;

    public ArenaButtonBlock(Action action, Properties properties) {
        super(BlockSetType.OAK, 30, properties);
        this.action = action;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (state.getValue(POWERED)) {
            return InteractionResult.CONSUME;
        }
        this.press(state, level, pos, player);
        if (player instanceof ServerPlayer serverPlayer) {
            switch (this.action) {
                case BALL_1 -> Arena.teleportToBall(serverPlayer, Arena.BALL_1_X);
                case BALL_2 -> Arena.teleportToBall(serverPlayer, Arena.BALL_2_X);
                case RESET -> Arena.pressReset(serverPlayer);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Vanilla presses wooden buttons when an arrow lands in them. */
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
    }

    /** Vanilla presses buttons caught in an explosion, which would let TNT trigger a reset. */
    @Override
    protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> onHit) {
    }
}
