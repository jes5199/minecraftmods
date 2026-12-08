package io.github.jes5199.themock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * A Mocker pearl. Used on any block of a finished frame, it lights the portal to the Mock and is
 * used up. That it is the pearl that lights the portal is an assumption jes hasn't confirmed.
 */
public class MockerPearlItem extends Item {
    public MockerPearlItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        PortalFrame.Cell used = MockPortals.cell(level.getBlockState(pos));
        if (used != PortalFrame.Cell.CRYING_OBSIDIAN && used != PortalFrame.Cell.OBSIDIAN) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!MockPortals.light(level, pos)) {
            return InteractionResult.FAIL;
        }
        context.getItemInHand().consume(1, context.getPlayer());
        return InteractionResult.SUCCESS;
    }
}
