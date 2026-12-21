package io.github.jes5199.pistonbreaking;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * A Piston Expander or Bent Piston Expander. Its tooltip says how to use it (D1, D2, D3, D22).
 * Putting it on a folded piston is done by {@link Expanders}, before the click reaches the item,
 * and comes first. A click that gets here wasn't on a folded piston: on a piston that is out, or
 * sneaking on the game's piston, it says why nothing happened ({@link Expanders#refusedUseMessage});
 * anywhere else it places the loose expander block (D22), and if it can't, says where an expander
 * goes ({@link Expanders#missedUseMessage}). The game only asks the item once the block clicked
 * hasn't used the click, so a chest, door or crafting table still opens as usual.
 */
public class ExpanderItem extends BlockItem {
    private final boolean bent;

    public ExpanderItem(Block block, boolean bent, Properties properties) {
        super(block, properties);
        this.bent = bent;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        tooltip.accept(Component.translatable("tooltip.pistonbreaking.expander.use").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.pistonbreaking.expander.remove").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.pistonbreaking.expander.place").withStyle(ChatFormatting.GRAY));
        if (bent) {
            tooltip.accept(Component.translatable("tooltip.pistonbreaking.bent_expander.turn").withStyle(ChatFormatting.DARK_GRAY));
            tooltip.accept(Component.translatable("tooltip.pistonbreaking.bent_expander.rotate").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /**
     * Clicked on a block that didn't use the click. On a piston that is out, or sneaking on the
     * game's piston, says why and does nothing (FAIL, so the game doesn't go on to use it on the
     * air as well and say it twice). Otherwise places the loose block; if that can't be done,
     * says where an expander goes.
     */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Component refused = Expanders.refusedUseMessage(context.getLevel().getBlockState(context.getClickedPos()), player != null && player.isSecondaryUseActive());
        if (refused != null && player != null) {
            if (!hints(player, context.getHand())) {
                return InteractionResult.PASS;
            }
            Expanders.tell(context.getLevel(), player, refused);
            return InteractionResult.FAIL;
        }
        InteractionResult placed = super.useOn(context);
        if (placed.consumesAction() || player == null || !hints(player, context.getHand())) {
            return placed;
        }
        Expanders.tell(context.getLevel(), player, Expanders.missedUseMessage(null, player.isSecondaryUseActive()));
        return InteractionResult.FAIL;
    }

    /** Clicked on the air. PASS, so an item in the other hand still gets its turn. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hints(player, hand)) {
            Expanders.tell(level, player, Expanders.missedUseMessage(null, player.isSecondaryUseActive()));
        }
        return InteractionResult.PASS;
    }

    /** In the off hand it only speaks up when the main hand is empty, so it doesn't nag behind a tool that just has no use there. */
    private static boolean hints(Player player, InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND || player.getMainHandItem().isEmpty();
    }
}
