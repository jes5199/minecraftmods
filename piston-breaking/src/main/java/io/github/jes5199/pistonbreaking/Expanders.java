package io.github.jes5199.pistonbreaking;

import java.util.List;
import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Installing and taking off expanders (EXPANDERS.md D1, D2, D3, D5, D6, D7). A plain right-click
 * with an expander installs it; a sneaking right-click takes the last part off. The game's piston has
 * no hook for using an item on it, so this listens for every right-click on a block instead, and
 * only acts on pistons: the game's (plain or sticky) and the telescoping ones. Every other click
 * goes on as usual; if nothing else uses it, {@link ExpanderItem} says where an expander goes
 * ({@link #missedUseMessage}). Each outcome is told to the player on the action bar.
 */
public final class Expanders {
    private static final ModConfigSpec.Builder CONFIG = new ModConfigSpec.Builder();
    /** D6. */
    public static final ModConfigSpec.IntValue MAX_EXPANDERS = CONFIG
            .comment("The most expanders one telescoping piston can hold.")
            .defineInRange("maxExpanders", ExpanderPath.DEFAULT_MAX_EXPANDERS, ExpanderPath.MIN_MAX_EXPANDERS, ExpanderPath.MAX_MAX_EXPANDERS);
    public static final ModConfigSpec SERVER_CONFIG = CONFIG.build();

    private Expanders() {
    }

    public static int maxExpanders() {
        try {
            return MAX_EXPANDERS.getAsInt();
        } catch (IllegalStateException notLoadedYet) {
            return ExpanderPath.DEFAULT_MAX_EXPANDERS;
        }
    }

    /** The part an expander item makes when this player installs it on a piston whose path now ends going {@code in}; null if it isn't an expander. */
    public static ExpanderPath.Part partFor(ItemStack stack, Player player, ExpanderPath.Dir in) {
        if (stack.is(PistonBreaking.PISTON_EXPANDER.get())) {
            return ExpanderPath.Part.straight();
        }
        if (stack.is(PistonBreaking.BENT_PISTON_EXPANDER.get())) {
            Vec3 look = player.getLookAngle();
            return ExpanderPath.Part.bend(ExpanderPath.bendToward(in, look.x, look.y, look.z));
        }
        return null;
    }

    public static ItemStack itemFor(ExpanderPath.Part part) {
        return new ItemStack(part.type() == ExpanderPath.PartType.STRAIGHT ? PistonBreaking.PISTON_EXPANDER.get() : PistonBreaking.BENT_PISTON_EXPANDER.get());
    }

    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        InteractionResult result = null;
        boolean expander = stack.is(PistonBreaking.PISTON_EXPANDER.get()) || stack.is(PistonBreaking.BENT_PISTON_EXPANDER.get());
        if (player.isSecondaryUseActive()) {
            // D3: sneaking takes off, with an empty hand or an expander in it, so that a part given back into the hand isn't put on again by the next click.
            if (event.getHand() == InteractionHand.MAIN_HAND && (stack.isEmpty() || expander)) {
                result = removeLast(event.getLevel(), event.getPos(), player);
            }
        } else if (expander) {
            result = install(event.getLevel(), event.getPos(), player, stack);
        }
        if (result != null) {
            event.setCanceled(true);
            event.setCancellationResult(result);
        }
    }

    /** What a piston at this place is, for installing: its facing, its parts so far, and whether it is sticky and folded. Null if it isn't a piston. */
    private record Target(Direction facing, List<ExpanderPath.Part> parts, boolean sticky, boolean folded, TelescopingPistonBlockEntity entity) {
    }

    private static Target target(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.PISTON) || state.is(Blocks.STICKY_PISTON)) {
            return new Target(state.getValue(PistonBaseBlock.FACING), List.of(), state.is(Blocks.STICKY_PISTON), !state.getValue(PistonBaseBlock.EXTENDED), null);
        }
        if (state.getBlock() instanceof TelescopingPistonBlock block && level.getBlockEntity(pos) instanceof TelescopingPistonBlockEntity entity) {
            return new Target(state.getValue(TelescopingPistonBlock.FACING), entity.parts(), block.sticky(), entity.isFolded(), entity);
        }
        return null;
    }

    /**
     * D1: adds the expander in this stack to the end of the piston's path, using one up in
     * survival. Returns null if the block isn't a piston (so the click goes on as usual), FAIL if
     * it is refused (D5, D6, D7: nothing is used up), SUCCESS if it was installed.
     */
    public static InteractionResult install(Level level, BlockPos pos, Player player, ItemStack stack) {
        Target target = target(level, pos);
        if (target == null) {
            return null;
        }
        if (!target.folded()) {
            tell(level, player, notFoldedMessage());
            return InteractionResult.FAIL;
        }
        ExpanderPath.Dir facing = ExpanderParts.dir(target.facing());
        ExpanderPath.Part part = partFor(stack, player, ExpanderPath.headFacing(facing, target.parts()));
        List<ExpanderPath.Part> longer = ExpanderPath.plus(target.parts(), part);
        ExpanderPath.Problem problem = ExpanderPath.check(facing, longer, maxExpanders());
        if (problem != null) {
            tell(level, player, Component.translatable("message.pistonbreaking.refused." + problem.name().toLowerCase(Locale.ROOT), maxExpanders()));
            return InteractionResult.FAIL;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        TelescopingPistonBlockEntity entity = target.entity();
        if (entity == null) {
            // The first expander turns the game's piston into a telescoping one, facing the same way.
            level.setBlock(pos, TelescopingPistonBlock.telescopingFor(target.sticky()).defaultBlockState()
                    .setValue(TelescopingPistonBlock.FACING, target.facing()), Block.UPDATE_ALL);
            if (!(level.getBlockEntity(pos) instanceof TelescopingPistonBlockEntity placed)) {
                return InteractionResult.FAIL;
            }
            entity = placed;
        }
        entity.setParts(longer);
        stack.consume(1, player);
        tell(level, player, installedMessage(longer.size(), maxExpanders()));
        level.playSound(null, pos, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.4F, 1.6F);
        return InteractionResult.SUCCESS;
    }

    /**
     * D3: takes the last part off a folded telescoping piston and gives it back (in survival).
     * With none left it is the game's piston again. Null if the block isn't a telescoping piston.
     */
    public static InteractionResult removeLast(Level level, BlockPos pos, Player player) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof TelescopingPistonBlock block) || !(level.getBlockEntity(pos) instanceof TelescopingPistonBlockEntity entity)) {
            return null;
        }
        if (!entity.isFolded()) {
            tell(level, player, notFoldedMessage());
            return InteractionResult.FAIL;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        List<ExpanderPath.Part> parts = entity.parts();
        tell(level, player, takenOffMessage(Math.max(0, parts.size() - 1)));
        level.playSound(null, pos, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.4F, 1.2F);
        if (!parts.isEmpty()) {
            ExpanderPath.Part last = parts.get(parts.size() - 1);
            List<ExpanderPath.Part> shorter = parts.subList(0, parts.size() - 1);
            if (shorter.isEmpty()) {
                level.setBlock(pos, block.plain().defaultBlockState().setValue(PistonBaseBlock.FACING, state.getValue(TelescopingPistonBlock.FACING)), Block.UPDATE_ALL);
            } else {
                entity.setParts(shorter);
            }
            if (!player.hasInfiniteMaterials()) {
                ItemStack back = itemFor(last);
                if (!player.addItem(back) && !back.isEmpty()) {
                    Block.popResource(level, pos.relative(state.getValue(TelescopingPistonBlock.FACING)), back);
                }
            }
        } else {
            level.setBlock(pos, block.plain().defaultBlockState().setValue(PistonBaseBlock.FACING, state.getValue(TelescopingPistonBlock.FACING)), Block.UPDATE_ALL);
        }
        return InteractionResult.SUCCESS;
    }

    /** Tells this player alone, on the action bar rather than in chat. Only the server tells, so it is said once. */
    static void tell(Level level, Player player, Component what) {
        if (!level.isClientSide()) {
            player.sendOverlayMessage(what);
        }
    }

    /** D7. */
    public static Component notFoldedMessage() {
        return Component.translatable("message.pistonbreaking.not_folded");
    }

    /** D1: "Expander 3 of 32 added; sneak-use to take it off". */
    public static Component installedMessage(int count, int max) {
        return Component.translatable("message.pistonbreaking.installed", count, max);
    }

    /** D3: "Expander taken off (2 left)". */
    public static Component takenOffMessage(int left) {
        return Component.translatable("message.pistonbreaking.taken_off", left);
    }

    /**
     * D1, D7, D22: why an expander used on this block, which wasn't a folded piston, does
     * nothing, or null if it should be placed there as a loose block. On any part of a piston
     * that is out or moving, D7's "fold it first"; sneaking on a folded piston of the game's,
     * that it has none to take off.
     */
    public static Component refusedUseMessage(BlockState state, boolean sneaking) {
        if (state != null) {
            boolean pushedOutBase = (state.is(Blocks.PISTON) || state.is(Blocks.STICKY_PISTON)) && state.getValue(PistonBaseBlock.EXTENDED);
            if (pushedOutBase || state.is(Blocks.PISTON_HEAD) || state.is(Blocks.MOVING_PISTON) || state.getBlock() instanceof ExpanderPartBlock
                    || state.getBlock() instanceof TelescopingPistonBlock && state.getValue(TelescopingPistonBlock.EXTENDED)) {
                return notFoldedMessage();
            }
            if (sneaking && (state.is(Blocks.PISTON) || state.is(Blocks.STICKY_PISTON))) {
                return Component.translatable("message.pistonbreaking.none_to_take_off");
            }
        }
        return null;
    }

    /** D1, D22: what an expander says when it is used and nothing took it: why, if {@link #refusedUseMessage} says, or else where an expander goes. */
    public static Component missedUseMessage(BlockState state, boolean sneaking) {
        Component refused = refusedUseMessage(state, sneaking);
        return refused != null ? refused : Component.translatable("message.pistonbreaking.hint");
    }

    /** A line naming one part, for tooltips: "Straight" or "Bend up". */
    public static Component describe(ExpanderPath.Part part) {
        if (part.type() == ExpanderPath.PartType.STRAIGHT) {
            return Component.translatable("tooltip.pistonbreaking.straight");
        }
        return Component.translatable("tooltip.pistonbreaking.bend", Component.translatable("tooltip.pistonbreaking.direction." + part.bend().id()));
    }
}
