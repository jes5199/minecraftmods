package io.github.jes5199.themock.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import io.github.jes5199.themock.MockPortals;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.context.UseOnContext;

/**
 * Changes the game's own code. "yes we should allow flint and steel as well" (jes, 21855): before
 * flint and steel does anything of its own, it is asked whether it was used on a finished frame
 * of a portal to the Mock. If so the portal lights and nothing else happens: no fire is set.
 */
@Mixin(FlintAndSteelItem.class)
public abstract class FlintAndSteelItemMixin {
    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void themock$lightTheMockPortal(UseOnContext context, CallbackInfoReturnable<InteractionResult> result) {
        if (MockPortals.lightWithFlintAndSteel(context)) {
            result.setReturnValue(InteractionResult.SUCCESS);
        }
    }
}
