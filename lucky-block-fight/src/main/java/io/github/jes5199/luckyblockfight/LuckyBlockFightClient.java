package io.github.jes5199.luckyblockfight;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Client-only parts. This class never loads on a dedicated server. */
@Mod(value = LuckyBlockFight.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = LuckyBlockFight.MODID, value = Dist.CLIENT)
public class LuckyBlockFightClient {
    public LuckyBlockFightClient() {
    }

    /** There is no hunger, so the food bar is hidden. */
    @SubscribeEvent
    static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event) {
        if (event.getName().equals(VanillaGuiLayers.FOOD_LEVEL)) {
            event.setCanceled(true);
        }
    }
}
