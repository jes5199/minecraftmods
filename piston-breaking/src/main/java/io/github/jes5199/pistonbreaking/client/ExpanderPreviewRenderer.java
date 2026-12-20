package io.github.jes5199.pistonbreaking.client;

import java.util.List;

import io.github.jes5199.pistonbreaking.ExpanderParts;
import io.github.jes5199.pistonbreaking.ExpanderPath;
import io.github.jes5199.pistonbreaking.ExpanderPreview;
import io.github.jes5199.pistonbreaking.Expanders;
import io.github.jes5199.pistonbreaking.PistonBreaking;
import io.github.jes5199.pistonbreaking.TelescopingPistonBlock;
import io.github.jes5199.pistonbreaking.TelescopingPistonBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;

/**
 * D4, drawn. When the game works out the outline of the block the player looks at, and that block
 * is a piston, this asks {@link ExpanderPreview} which outlines to add and draws them with the
 * game's own outline drawing, alongside the usual outline. All the deciding is there; this only
 * reads the world and draws.
 */
final class ExpanderPreviewRenderer {
    /** A block's outline, a little smaller than the block, so that neighbouring ones show apart. */
    private static final VoxelShape BOX = Shapes.box(0.0625, 0.0625, 0.0625, 0.9375, 0.9375, 0.9375);

    private ExpanderPreviewRenderer() {
    }

    static void onExtractBlockOutline(ExtractBlockOutlineRenderStateEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            return;
        }
        BlockPos pos = event.getBlockPos();
        BlockState state = event.getBlockState();
        ExpanderPath.Dir facing;
        List<ExpanderPath.Part> parts;
        boolean telescoping;
        boolean folded;
        if (state.is(Blocks.PISTON) || state.is(Blocks.STICKY_PISTON)) {
            facing = ExpanderParts.dir(state.getValue(PistonBaseBlock.FACING));
            parts = List.of();
            telescoping = false;
            folded = !state.getValue(PistonBaseBlock.EXTENDED);
        } else if (state.getBlock() instanceof TelescopingPistonBlock && event.getLevel().getBlockEntity(pos) instanceof TelescopingPistonBlockEntity entity) {
            facing = ExpanderParts.dir(state.getValue(TelescopingPistonBlock.FACING));
            parts = entity.parts();
            telescoping = true;
            folded = entity.isFolded();
        } else {
            return;
        }
        Vec3 look = player.getLookAngle();
        List<ExpanderPreview.Box> boxes = ExpanderPreview.boxes(facing, parts, telescoping, folded, held(player), look.x, look.y, look.z, Expanders.maxExpanders());
        if (boxes.isEmpty()) {
            return;
        }
        float lineWidth = minecraft.gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
        // Only what was read here is kept for drawing, not the level, as NeoForge asks.
        event.addCustomRenderer((outline, collector, poseStack, levelState) -> {
            Vec3 camera = levelState.cameraRenderState.pos;
            for (ExpanderPreview.Box box : boxes) {
                poseStack.pushPose();
                poseStack.translate(pos.getX() + box.pos().x() - camera.x, pos.getY() + box.pos().y() - camera.y, pos.getZ() + box.pos().z() - camera.z);
                collector.submitShapeOutline(poseStack, BOX, RenderTypes.lines(), box.look().argb, lineWidth, outline.isTranslucent());
                poseStack.popPose();
            }
            return false; // the piston's own outline is drawn as usual
        });
    }

    /** The expander a click would install: the main hand's if it holds one, or the off hand's if the main hand is empty. The game tries the main hand first. */
    private static ExpanderPreview.Held held(LocalPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.is(PistonBreaking.PISTON_EXPANDER.get())) {
                return ExpanderPreview.Held.STRAIGHT_EXPANDER;
            }
            if (stack.is(PistonBreaking.BENT_PISTON_EXPANDER.get())) {
                return ExpanderPreview.Held.BENT_EXPANDER;
            }
            if (!stack.isEmpty()) {
                return ExpanderPreview.Held.NOTHING_USEFUL;
            }
        }
        return ExpanderPreview.Held.NOTHING_USEFUL;
    }
}
