package io.github.jes5199.themock.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import io.github.jes5199.themock.MockEndPortal;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.state.pattern.BlockPattern;

/**
 * Changes the game's own code. When the game asks what a finished End portal looks like, it is
 * given the ring with the 4 purple corner frames, so 12 Eyes of Ender alone no longer open it.
 */
@Mixin(EndPortalFrameBlock.class)
public abstract class EndPortalFrameBlockMixin {
    @Inject(method = "getOrCreatePortalShape", at = @At("HEAD"), cancellable = true)
    private static void themock$askForTheCornersToo(CallbackInfoReturnable<BlockPattern> result) {
        result.setReturnValue(MockEndPortal.pattern());
    }
}
