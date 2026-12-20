package io.github.jes5199.pistonbreaking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Which telescoping piston a block of shaft belongs to (EXPANDERS.md D8: "Extended segments
 * belong to their originating piston and must not duplicate items or become orphaned"). Nothing
 * is stored in the part: the shaft is followed back to the base. A head goes back along its rod,
 * a straight block along its axis, an elbow out by its other end. The base must then say that it
 * has this very block out at that point on its path.
 */
public final class Telescope {
    public enum OwnerKind {
        /** A piston holds it. */
        OWNED,
        /** No piston holds it: it should go. */
        ORPHAN,
        /** Can't tell yet: the way back runs through a block that is moving, or isn't loaded. */
        PENDING
    }

    public record Owner(OwnerKind kind, BlockPos base) {
        static final Owner ORPHAN = new Owner(OwnerKind.ORPHAN, null);
        static final Owner PENDING = new Owner(OwnerKind.PENDING, null);
    }

    private Telescope() {
    }

    public static Owner owner(Level level, BlockPos pos) {
        BlockState start = level.getBlockState(pos);
        if (!(start.getBlock() instanceof ExpanderPartBlock part)) {
            return Owner.ORPHAN;
        }
        boolean pending = false;
        for (Direction first : part.towardBase(start)) {
            Owner owner = walk(level, pos, start, first);
            if (owner.kind() == OwnerKind.OWNED) {
                return owner;
            }
            pending |= owner.kind() == OwnerKind.PENDING;
        }
        return pending ? Owner.PENDING : Owner.ORPHAN;
    }

    private static Owner walk(Level level, BlockPos start, BlockState startState, Direction going) {
        BlockPos at = start;
        for (int steps = 1; steps <= ExpanderPath.MAX_MAX_EXPANDERS + 1; steps++) {
            at = at.relative(going);
            if (!level.isLoaded(at)) {
                return Owner.PENDING;
            }
            BlockState here = level.getBlockState(at);
            if (here.getBlock() instanceof TelescopingPistonBlock) {
                if (level.getBlockEntity(at) instanceof TelescopingPistonBlockEntity piston && piston.holds(start, startState, steps)) {
                    return new Owner(OwnerKind.OWNED, at);
                }
                return Owner.ORPHAN;
            }
            if (here.is(Blocks.MOVING_PISTON)) {
                return Owner.PENDING;
            }
            if (!(here.getBlock() instanceof ExpanderPartBlock part)) {
                return Owner.ORPHAN;
            }
            going = part.passThrough(here, going);
            if (going == null) {
                return Owner.ORPHAN;
            }
        }
        return Owner.ORPHAN;
    }
}
