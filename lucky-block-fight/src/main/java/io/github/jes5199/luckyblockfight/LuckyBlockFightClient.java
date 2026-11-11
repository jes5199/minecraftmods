package io.github.jes5199.luckyblockfight;

import java.util.List;

import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.TextureAtlasStitchedEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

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

    @SubscribeEvent
    static void onRegisterPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(FacesPayload.TYPE, (payload, context) -> FaceTextures.apply(payload));
    }

    /** Grass stairs take the biome's grass colour on top, like a grass block. */
    @SubscribeEvent
    static void onBlockTints(RegisterColorHandlersEvent.BlockTintSources event) {
        ExtraStairs.fromBase("grass_block").ifPresent(stairs -> event.register(List.of(BlockTintSources.grassBlock()), stairs.get()));
    }

    @SubscribeEvent
    static void onAtlasStitched(TextureAtlasStitchedEvent event) {
        if (event.getAtlas().location().equals(TextureAtlas.LOCATION_BLOCKS)) {
            FaceTextures.repaint();
        }
    }

    @SubscribeEvent
    static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        FaceTextures.clear();
    }
}
