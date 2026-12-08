package io.github.jes5199.themock;

import net.minecraft.world.level.block.EndPortalFrameBlock;

/**
 * "the corners are purple frames that hold eyes of mocker" (jes, 21832). An End portal frame in
 * every way but its colour and the eye it takes: it faces a way, holds an eye or not, and can't
 * be broken.
 */
public class MockerPortalFrameBlock extends EndPortalFrameBlock {
    public MockerPortalFrameBlock(Properties properties) {
        super(properties);
    }
}
