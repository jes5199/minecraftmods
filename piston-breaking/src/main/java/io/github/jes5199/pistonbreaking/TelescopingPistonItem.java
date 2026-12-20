package io.github.jes5199.pistonbreaking;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/** A Telescoping Piston as an item, carrying its expanders (D8). Its tooltip lists them. */
public class TelescopingPistonItem extends BlockItem {
    public TelescopingPistonItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        ExpanderParts carried = stack.get(PistonBreaking.EXPANDERS.get());
        if (carried == null) {
            return;
        }
        tooltip.accept(Component.translatable("tooltip.pistonbreaking.expanders", carried.parts().size()).withStyle(ChatFormatting.GRAY));
        for (ExpanderPath.Part part : carried.parts()) {
            tooltip.accept(Component.literal("  ").append(Expanders.describe(part)).withStyle(ChatFormatting.DARK_GRAY));
        }
        tooltip.accept(Component.translatable("tooltip.pistonbreaking.set_up_facing",
                Component.translatable("tooltip.pistonbreaking.direction." + carried.facing().getName())).withStyle(ChatFormatting.DARK_GRAY));
    }
}
