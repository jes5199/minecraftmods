package io.github.jes5199.pistonbreaking.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.SignalGetter;
import net.minecraft.world.level.block.piston.PistonBaseBlock;

/** Lets a telescoping piston ask for power the way the game's piston does (its side and quasi-connected rules), not a copy of them. */
@Mixin(PistonBaseBlock.class)
public interface PistonBaseBlockAccess {
    @Invoker("getNeighborSignal")
    boolean pistonbreaking$neighborSignal(SignalGetter level, BlockPos pos, Direction pushDirection);
}
