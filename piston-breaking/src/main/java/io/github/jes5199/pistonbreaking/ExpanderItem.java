package io.github.jes5199.pistonbreaking;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * A Piston Expander or Bent Piston Expander. Its tooltip says how to use it (D1, D2, D3). Putting
 * it on a piston is done by {@link Expanders}, before the click reaches the item; a click that gets
 * here went into nothing, so it says where an expander goes ({@link Expanders#missedUseMessage}).
 * The game only asks the item once the block clicked hasn't used the click, so a chest, door or
 * crafting table still opens as usual.
 */
public class ExpanderItem extends Item {
    private final boolean bent;

    public ExpanderItem(boolean bent, Properties properties) {
        super(properties);
        this.bent = bent;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        tooltip.accept(Component.translatable("tooltip.pistonbreaking.expander.use").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.pistonbreaking.expander.remove").withStyle(ChatFormatting.GRAY));
        if (bent) {
            tooltip.accept(Component.translatable("tooltip.pistonbreaking.bent_expander.turn").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /** Clicked on a block that didn't use the click. FAIL, once told, so the game doesn't go on to use it on the air as well and say it twice. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !hints(player, context.getHand())) {
            return InteractionResult.PASS;
        }
        Expanders.tell(context.getLevel(), player, Expanders.missedUseMessage(context.getLevel().getBlockState(context.getClickedPos()), player.isSecondaryUseActive()));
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
