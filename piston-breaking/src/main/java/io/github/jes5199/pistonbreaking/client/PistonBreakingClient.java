package io.github.jes5199.pistonbreaking.client;

import io.github.jes5199.pistonbreaking.PistonBreaking;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Piston Breaking's client side: the expander preview (EXPANDERS.md D4). The loader builds this
 * only on the client, so a dedicated server never loads it, nor the game's client classes it uses.
 * Nothing in the rest of the mod refers to this package.
 */
@Mod(value = PistonBreaking.MODID, dist = Dist.CLIENT)
public final class PistonBreakingClient {
    public PistonBreakingClient() {
        NeoForge.EVENT_BUS.addListener(ExpanderPreviewRenderer::onExtractBlockOutline);
        // CI's client check looks for this line.
        PistonBreaking.LOGGER.info("Piston Breaking client: the expander preview is listening");
    }
}
