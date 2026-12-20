package io.github.jes5199.pistonbreaking.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import io.github.jes5199.pistonbreaking.PistonSplit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;

/**
 * Changes the game's own piston code in three small places, so that an open piston pushed or
 * pulled from the side splits into its halves (jes, tg 23214). Pushed end-on it stays as it was.
 */
@Mixin(PistonBaseBlock.class)
public abstract class PistonBaseBlockMixin {
    /**
     * Asked whether a block can be moved: for either half of an open piston, side-on, the answer
     * is what that half would say on its own. Nothing in the world changes yet.
     */
    @Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
    private static void pistonbreaking$halvesCanMove(BlockState state, Level level, BlockPos pos, Direction push, boolean allowDestroy,
            Direction pistonFacing, CallbackInfoReturnable<Boolean> result) {
        BlockState half = PistonSplit.halfFor(state, level, pos, push);
        if (half != null) {
            result.setReturnValue(PistonBaseBlock.isPushable(half, level, pos, push, allowDestroy, pistonFacing));
        }
    }

    /** Just before the blocks move, each open piston among them is split, so that only the half moves. */
    @Redirect(method = "moveBlocks", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/piston/PistonStructureResolver;getToPush()Ljava/util/List;"))
    private List<BlockPos> pistonbreaking$splitBeforeMoving(PistonStructureResolver resolver, Level level, BlockPos pistonPos, Direction facing, boolean extending) {
        List<BlockPos> toPush = resolver.getToPush();
        for (BlockPos pos : toPush) {
            PistonSplit.split(level, pos, resolver.getPushDirection());
        }
        return toPush;
    }

    /**
     * A sticky piston only pulls a block that pulls like an ordinary block, or a piston. The head
     * of an open piston is neither, but when the game has already agreed it can move, it is about
     * to be split into a front, which is.
     */
    @Redirect(method = "triggerEvent", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getPistonPushReaction()Lnet/minecraft/world/level/material/PushReaction;"))
    private PushReaction pistonbreaking$aSplitHeadCanBePulled(BlockState state) {
        return state.is(Blocks.PISTON_HEAD) ? PushReaction.PUSH_PULL : state.getPistonPushReaction();
    }
}
