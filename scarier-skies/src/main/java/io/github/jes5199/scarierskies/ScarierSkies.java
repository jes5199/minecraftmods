package io.github.jes5199.scarierskies;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

/**
 * Scarier Skies. jes: "every cloud that can fit it has the face of a hostile mob", the face cut
 * out of the cloud so the sky shows through its eyes and mouth. README.md holds the decisions.
 *
 * <p>Client only: this class is built only on a client, and the one change to the game
 * ({@code mixin/CloudRendererMixin}) is in the client list of {@code scarierskies.mixins.json}. A
 * dedicated server never builds it, and since the mod has no network traffic, servers don't need it.
 */
@Mod(value = ScarierSkies.MODID, dist = Dist.CLIENT)
public final class ScarierSkies {
    public static final String MODID = "scarierskies";
    public static final Logger LOGGER = LogUtils.getLogger();
    /** Logged when the client builds the mod. CI checks that a dedicated server never logs it. */
    public static final String CLIENT_LINE = "Scarier Skies: watching the clouds";

    public ScarierSkies() {
        LOGGER.info(CLIENT_LINE);
    }
}
