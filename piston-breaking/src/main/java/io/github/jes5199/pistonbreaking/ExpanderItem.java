package io.github.jes5199.pistonbreaking;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** A Piston Expander or Bent Piston Expander. Its tooltip says how to use it (D1, D2, D3, D4). */
public class ExpanderItem extends Item {
    private final boolean bent;

    public ExpanderItem(boolean bent, Properties properties) {
        super(properties);
        this.bent = bent;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        tooltip.accept(Component.translatable(bent ? "tooltip.pistonbreaking.bent_expander.use" : "tooltip.pistonbreaking.expander.use").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.pistonbreaking.expander.remove").withStyle(ChatFormatting.DARK_GRAY));
    }
}
