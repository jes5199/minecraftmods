package io.github.jes5199.themock;

import net.minecraft.client.model.monster.enderman.EndermanModel;
import net.minecraft.client.renderer.entity.EndermanRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EnderEyesLayer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.state.EndermanRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client-only parts: how a Mockerman is drawn. This class never loads on a dedicated server. */
@Mod(value = TheMock.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = TheMock.MODID, value = Dist.CLIENT)
public class TheMockClient {
    public TheMockClient() {
    }

    @SubscribeEvent
    static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(TheMock.MOCKERMAN.get(), MockermanRenderer::new);
    }

    /** The Enderman's shape and movements, in the Mockerman's blue skin and with its own eyes. */
    static class MockermanRenderer extends EndermanRenderer {
        private static final Identifier SKIN = Identifier.fromNamespaceAndPath(TheMock.MODID, "textures/entity/mockerman/mockerman.png");

        MockermanRenderer(EntityRendererProvider.Context context) {
            super(context);
            layers.removeIf(layer -> layer instanceof EnderEyesLayer);
            addLayer(new MockerEyesLayer(this));
        }

        @Override
        public Identifier getTextureLocation(EndermanRenderState state) {
            return SKIN;
        }
    }

    /** Eyes that glow in the dark, like an Enderman's, drawn from the mod's own picture. */
    static class MockerEyesLayer extends EyesLayer<EndermanRenderState, EndermanModel<EndermanRenderState>> {
        private static final RenderType EYES =
                RenderTypes.eyes(Identifier.fromNamespaceAndPath(TheMock.MODID, "textures/entity/mockerman/mockerman_eyes.png"));

        MockerEyesLayer(RenderLayerParent<EndermanRenderState, EndermanModel<EndermanRenderState>> renderer) {
            super(renderer);
        }

        @Override
        public RenderType renderType() {
            return EYES;
        }
    }
}
