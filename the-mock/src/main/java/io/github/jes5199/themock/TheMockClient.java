package io.github.jes5199.themock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.dragon.EnderDragonModel;
import net.minecraft.client.model.monster.enderman.EndermanModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.EndermanRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EnderEyesLayer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.state.EnderDragonRenderState;
import net.minecraft.client.renderer.entity.state.EndermanRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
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
        event.registerEntityRenderer(TheMock.MOCKER_DRAGON.get(), MockerDragonRenderer::new);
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

    /**
     * The Ender Dragon's shape and movements in the Mocker Dragon's own skin. The Ender Dragon's
     * renderer has its pictures built in, so this draws the same model itself, turned and placed
     * the same way. It leaves out the Ender Dragon's dissolving and rays of light as it dies, and
     * the beam from a healing crystal: the Mock has no crystals.
     */
    static class MockerDragonRenderer extends EnderDragonRenderer {
        private static final Identifier SKIN = Identifier.fromNamespaceAndPath(TheMock.MODID, "textures/entity/mocker_dragon/mocker_dragon.png");
        private static final RenderType EYES =
                RenderTypes.eyes(Identifier.fromNamespaceAndPath(TheMock.MODID, "textures/entity/mocker_dragon/mocker_dragon_eyes.png"));
        private final EnderDragonModel model;

        MockerDragonRenderer(EntityRendererProvider.Context context) {
            super(context);
            this.model = new EnderDragonModel(context.bakeLayer(ModelLayers.ENDER_DRAGON));
        }

        @Override
        public void submit(EnderDragonRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            pose.pushPose();
            float turn = state.getHistoricalPos(7).yRot();
            float climb = (float) (state.getHistoricalPos(5).y() - state.getHistoricalPos(10).y());
            pose.rotateDegrees(Axis.YP, -turn);
            pose.rotateDegrees(Axis.XP, climb * 10.0F);
            pose.translate(0.0F, 0.0F, 1.0F);
            pose.scale(-1.0F, -1.0F, 1.0F);
            pose.translate(0.0F, -1.501F, 0.0F);
            int overlay = OverlayTexture.pack(0.0F, state.hasRedOverlay);
            collector.submitModel(model, state, pose, SKIN, state.lightCoords, overlay, state.outlineColor);
            collector.submitModel(model, state, pose, EYES, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            pose.popPose();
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
