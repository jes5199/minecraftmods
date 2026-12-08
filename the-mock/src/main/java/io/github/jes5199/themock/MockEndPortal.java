package io.github.jes5199.themock;

import com.google.common.base.Predicates;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.block.state.pattern.BlockPattern;
import net.minecraft.world.level.block.state.pattern.BlockPatternBuilder;
import net.minecraft.world.level.block.state.predicate.BlockStatePredicate;

/**
 * "you must go through the Mock to reach the End" (jes, 21833). The game opens the End portal
 * when a ring of frames matches a pattern. This is that pattern with the 4 corners added: a
 * purple frame with an eye of mocker in each. The game is made to use it in place of its own.
 */
public final class MockEndPortal {
    private static BlockPattern pattern;

    private MockEndPortal() {
    }

    public static BlockPattern pattern() {
        if (pattern == null) {
            pattern = BlockPatternBuilder.start()
                    .aisle(EndPortalRing.PATTERN)
                    .where('?', BlockInWorld.hasState(BlockStatePredicate.ANY))
                    .where('^', side(Direction.SOUTH))
                    .where('>', side(Direction.WEST))
                    .where('v', side(Direction.NORTH))
                    .where('<', side(Direction.EAST))
                    .where(EndPortalRing.CORNER, BlockInWorld.hasState(
                            BlockStatePredicate.forBlock(TheMock.MOCKER_PORTAL_FRAME.get()).where(EndPortalFrameBlock.HAS_EYE, Predicates.equalTo(true))))
                    .build();
        }
        return pattern;
    }

    /** One of the game's own frames with an eye in it, facing a given way: exactly what the game asks for. */
    private static java.util.function.Predicate<BlockInWorld> side(Direction facing) {
        return BlockInWorld.hasState(BlockStatePredicate.forBlock(Blocks.END_PORTAL_FRAME)
                .where(EndPortalFrameBlock.HAS_EYE, Predicates.equalTo(true))
                .where(EndPortalFrameBlock.FACING, Predicates.equalTo(facing)));
    }

    /**
     * An eye has just gone into the frame at this place. If that completes a ring, the portal
     * opens, the way the game opens it for the last Eye of Ender. Returns whether it opened.
     */
    public static boolean openIfComplete(Level level, BlockPos frame) {
        BlockPattern.BlockPatternMatch match = pattern().find(level, frame);
        if (match == null) {
            return false;
        }
        BlockPos corner = match.getFrontTopLeft().offset(-3, 0, -3);
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                BlockPos inside = corner.offset(x, 0, z);
                level.destroyBlock(inside, true, null);
                level.setBlock(inside, Blocks.END_PORTAL.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        level.globalLevelEvent(1038, corner.offset(1, 0, 1), 0);
        return true;
    }
}
