package io.github.jes5199.themock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * An eye of mocker. Used on an empty purple frame it goes in, the way an Eye of Ender goes into
 * one of the game's frames, and if it is the last of the 16 the End portal opens. It does not go
 * into the game's own frames, and it is not thrown to find a stronghold.
 */
public class EyeOfMockerItem extends Item {
    public EyeOfMockerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState frame = level.getBlockState(pos);
        if (!frame.is(TheMock.MOCKER_PORTAL_FRAME.get()) || frame.getValue(EndPortalFrameBlock.HAS_EYE)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BlockState filled = frame.setValue(EndPortalFrameBlock.HAS_EYE, true);
        Block.pushEntitiesUp(frame, filled, level, pos);
        level.setBlock(pos, filled, Block.UPDATE_CLIENTS);
        level.updateNeighbourForOutputSignal(pos, TheMock.MOCKER_PORTAL_FRAME.get());
        context.getItemInHand().shrink(1);
        level.levelEvent(1503, pos, 0);
        MockEndPortal.openIfComplete(level, pos);
        return InteractionResult.SUCCESS;
    }
}
