package io.github.jes5199.pistonbreaking;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/** A Telescoping Piston as an item, carrying its expanders (D8). Its tooltip lists them. */
public class TelescopingPistonItem extends BlockItem {
    private static final int RUNS_PER_LINE = 4;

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
        // D4's shorter preview: the path in order, repeats run together, a few to a line.
        MutableComponent line = null;
        int onLine = 0;
        for (ExpanderPreview.Run run : ExpanderPreview.runs(carried.parts())) {
            Component piece = run.count() == 1 ? Expanders.describe(run.part())
                    : Component.translatable("tooltip.pistonbreaking.times", Expanders.describe(run.part()), run.count());
            if (line == null) {
                line = Component.literal("  ").append(piece);
            } else {
                line.append(", ").append(piece);
            }
            if (++onLine == RUNS_PER_LINE) {
                tooltip.accept(line.withStyle(ChatFormatting.DARK_GRAY));
                line = null;
                onLine = 0;
            }
        }
        if (line != null) {
            tooltip.accept(line.withStyle(ChatFormatting.DARK_GRAY));
        }
        tooltip.accept(Component.translatable("tooltip.pistonbreaking.set_up_facing",
                Component.translatable("tooltip.pistonbreaking.direction." + carried.facing().getName())).withStyle(ChatFormatting.DARK_GRAY));
    }
}
